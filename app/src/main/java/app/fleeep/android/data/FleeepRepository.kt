package app.fleeep.android.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import app.fleeep.android.model.Board
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.util.ColorUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class FleeepRepository(private val context: Context) {

    private val db = FleeepDatabase(context)
    val media = MediaHelper(context)

    private val storeMutex = Mutex()

    private suspend fun <T> inStore(operation: () -> T): T =
        withContext(Dispatchers.IO) { storeMutex.withLock { operation() } }

    private val _items = MutableStateFlow<List<IdeaItem>>(emptyList())
    val items: StateFlow<List<IdeaItem>> = _items.asStateFlow()

    private val _boards = MutableStateFlow<List<Board>>(emptyList())
    val boards: StateFlow<List<Board>> = _boards.asStateFlow()

    private val _placements = MutableStateFlow<Map<Pair<String, String>, CanvasPlacement>>(emptyMap())
    val placements: StateFlow<Map<Pair<String, String>, CanvasPlacement>> = _placements.asStateFlow()

    // A newly installed empty library is valid. Keep existing sample/real items untouched.
    suspend fun initialize() = reload()

    suspend fun reload() = inStore { reloadLocked() }

    private fun reloadLocked() {
        val items = db.getAllItems()
        val boards = db.getAllBoards()
        val placements = db.getAllPlacements().associateBy { it.boardId to it.itemId }
        _items.value = items
        _boards.value = boards
        _placements.value = placements
    }

    suspend fun saveItem(item: IdeaItem) = inStore {
        val normalizedColors = when (item.type) {
            ItemType.PALETTE -> item.paletteColors()
            ItemType.QUOTE -> listOf(item.quoteBgHex())
            else -> item.dominantColors
        }
        val toSave = item.copy(
            dominantColors = normalizedColors,
            updatedAt = System.currentTimeMillis()
        )
        db.upsertItem(toSave)
        reloadLocked()
    }

    suspend fun togglePin(itemId: String) = inStore {
        val current = _items.value.firstOrNull { it.id == itemId } ?: return@inStore
        db.upsertItem(current.copy(pinned = !current.pinned, updatedAt = System.currentTimeMillis()))
        reloadLocked()
    }

    suspend fun toggleChecklistEntry(itemId: String, entryId: String) = inStore {
        val current = _items.value.firstOrNull { it.id == itemId } ?: return@inStore
        val updated = current.checklistEntries().map { e ->
            if (e.id == entryId) e.copy(checked = !e.checked) else e
        }
        db.upsertItem(
            current.copy(
                extraJson = IdeaItem.encodeChecklist(updated),
                updatedAt = System.currentTimeMillis()
            )
        )
        reloadLocked()
    }

    suspend fun deleteItem(itemId: String) = inStore {
        db.deleteItem(itemId)
        reloadLocked()
    }

    suspend fun createBoard(name: String, description: String = "", itemIds: List<String> = emptyList()): Board =
        inStore {
            val board = Board(name = name.trim().ifBlank { "未命名看板" }, description = description.trim())
            db.createBoardWithItems(board, itemIds)
            reloadLocked()
            board
        }

    suspend fun updateBoard(board: Board) = inStore {
        db.upsertBoard(board.copy(updatedAt = System.currentTimeMillis()))
        reloadLocked()
    }

    suspend fun deleteBoard(boardId: String) = inStore {
        db.deleteBoard(boardId)
        reloadLocked()
    }

    suspend fun addItemToBoard(boardId: String, itemId: String) = inStore {
        db.addItemToBoard(boardId, itemId)
        reloadLocked()
    }

    suspend fun removeItemFromBoard(boardId: String, itemId: String) = inStore {
        db.removeItemFromBoard(boardId, itemId)
        reloadLocked()
    }

    suspend fun savePlacement(placement: CanvasPlacement) = inStore {
        db.saveCanvasPlacement(placement)
        val current = _placements.value.toMutableMap()
        current[placement.boardId to placement.itemId] = placement
        _placements.value = current
    }

    suspend fun extractPaletteCardFromImage(imageItem: IdeaItem): IdeaItem? = inStore {
        val colors = imageItem.dominantColors.ifEmpty {
            val file = media.resolveMediaFile(imageItem.mediaPath()) ?: return@inStore null
            val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return@inStore null
            val extracted = ColorUtils.extractPaletteFromBitmap(bmp, 5)
            bmp.recycle()
            extracted
        }
        val paletteItem = IdeaItem(
            type = ItemType.PALETTE,
            title = if (imageItem.title.isNotBlank()) "${imageItem.title} · 色卡" else "图片取色",
            extraJson = IdeaItem.encodePalette(colors),
            dominantColors = colors,
            boardIds = imageItem.boardIds
        )
        db.upsertItem(paletteItem)
        reloadLocked()
        paletteItem
    }

    suspend fun exportBackupJson(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext false
        try {
            val json = inStore { db.exportAllAsJson() }
            val encoded = json.toByteArray(Charsets.UTF_8)
            require(encoded.size <= BackupCodec.MAX_BYTES)
            // Validate the full recoverable snapshot before opening (and possibly truncating) the provider document.
            BackupCodec.parse(json)
            val stream = context.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            stream.use { it.write(encoded) }
            true
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importBackupJson(uri: Uri): Int = importBackupDetailed(uri)?.importedItems ?: -1

    suspend fun importBackupDetailed(uri: Uri): BackupImportResult? = withContext(Dispatchers.IO) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext null
        val rows = try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            BackupCodec.parse(stream.use(BackupCodec::read))
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            return@withContext null
        }
        inStore {
            val result = try {
                val missing = rows.items.count { item ->
                    val path = item.mediaPath()
                    path.isNotEmpty() && media.resolveMediaFile(path) == null
                }
                db.mergeBackup(rows).copy(missingAttachments = missing)
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                return@inStore null
            }
            // A committed import must not be reported as rolled back solely because refreshing a snapshot failed.
            try {
                reloadLocked()
                result
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                result.copy(refreshPending = true)
            }
        }
    }
}
