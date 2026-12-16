package app.fleeep.android.data

import android.content.Context
import android.net.Uri
import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.ChecklistEntry
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.util.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

class FleeepRepository(private val context: Context) {

    private val db = FleeepDatabase(context)
    val media = MediaHelper(context)

    private val prefs = context.getSharedPreferences("fleeep_prefs", Context.MODE_PRIVATE)

    private val _items = MutableStateFlow<List<IdeaItem>>(emptyList())
    val items: StateFlow<List<IdeaItem>> = _items.asStateFlow()

    private val _boards = MutableStateFlow<List<Board>>(emptyList())
    val boards: StateFlow<List<Board>> = _boards.asStateFlow()

    private val _placements = MutableStateFlow<Map<Pair<String, String>, CanvasPlacement>>(emptyMap())
    val placements: StateFlow<Map<Pair<String, String>, CanvasPlacement>> = _placements.asStateFlow()

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (!prefs.getBoolean("seeded_v1", false)) {
            seedStarterLibrary()
            prefs.edit().putBoolean("seeded_v1", true).apply()
        }
        reload()
    }

    suspend fun reload() = withContext(Dispatchers.IO) {
        _items.value = db.getAllItems()
        _boards.value = db.getAllBoards()
        _placements.value = db.getAllPlacements().associateBy { it.boardId to it.itemId }
    }

    suspend fun saveItem(item: IdeaItem) = withContext(Dispatchers.IO) {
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
        reload()
    }

    suspend fun togglePin(itemId: String) = withContext(Dispatchers.IO) {
        val current = _items.value.firstOrNull { it.id == itemId } ?: return@withContext
        db.upsertItem(current.copy(pinned = !current.pinned, updatedAt = System.currentTimeMillis()))
        reload()
    }

    suspend fun toggleChecklistEntry(itemId: String, entryId: String) = withContext(Dispatchers.IO) {
        val current = _items.value.firstOrNull { it.id == itemId } ?: return@withContext
        val updated = current.checklistEntries().map { e ->
            if (e.id == entryId) e.copy(checked = !e.checked) else e
        }
        db.upsertItem(
            current.copy(
                extraJson = IdeaItem.encodeChecklist(updated),
                updatedAt = System.currentTimeMillis()
            )
        )
        reload()
    }

    suspend fun deleteItem(itemId: String) = withContext(Dispatchers.IO) {
        db.deleteItem(itemId)
        reload()
    }

    suspend fun createBoard(name: String, description: String = "", itemIds: List<String> = emptyList()): Board =
        withContext(Dispatchers.IO) {
            val board = Board(name = name.trim().ifBlank { "未命名看板" }, description = description.trim())
            db.upsertBoard(board)
            itemIds.forEach { db.addItemToBoard(board.id, it) }
            reload()
            board
        }

    suspend fun updateBoard(board: Board) = withContext(Dispatchers.IO) {
        db.upsertBoard(board.copy(updatedAt = System.currentTimeMillis()))
        reload()
    }

    suspend fun deleteBoard(boardId: String) = withContext(Dispatchers.IO) {
        db.deleteBoard(boardId)
        reload()
    }

    suspend fun addItemToBoard(boardId: String, itemId: String) = withContext(Dispatchers.IO) {
        db.addItemToBoard(boardId, itemId)
        reload()
    }

    suspend fun removeItemFromBoard(boardId: String, itemId: String) = withContext(Dispatchers.IO) {
        db.removeItemFromBoard(boardId, itemId)
        reload()
    }

    suspend fun savePlacement(placement: CanvasPlacement) = withContext(Dispatchers.IO) {
        db.saveCanvasPlacement(placement)
        val current = _placements.value.toMutableMap()
        current[placement.boardId to placement.itemId] = placement
        _placements.value = current
    }

    suspend fun extractPaletteCardFromImage(imageItem: IdeaItem): IdeaItem? = withContext(Dispatchers.IO) {
        val colors = imageItem.dominantColors.ifEmpty {
            val file = media.resolveMediaFile(imageItem.mediaPath()) ?: return@withContext null
            val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext null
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
        reload()
        paletteItem
    }

    suspend fun exportBackupJson(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = db.exportAllAsJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importBackupJson(uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val json = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext -1
            val count = db.importFromJson(json)
            reload()
            count
        } catch (_: Exception) {
            -1
        }
    }

    /**
     * Populates a tasteful starter library modeled after Fleeep's showcase so first launch feels alive.
     */
    private fun seedStarterLibrary() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L

        val boardId = UUID.randomUUID().toString()
        db.upsertBoard(
            Board(
                id = boardId,
                name = "春季画册灵感",
                description = "雾灰氛围、排版参考与配色方案",
                viewMode = BoardViewMode.GRID,
                createdAt = now - 5 * day,
                updatedAt = now - 3600_000L
            )
        )

        val (fogPath, fogColors) = media.createStarterSampleImage(0)
        val (studioPath, studioColors) = media.createStarterSampleImage(1)

        val quoteItem = IdeaItem(
            type = ItemType.QUOTE,
            content = "先把第一版做出来，哪怕它不完美，第二版才会诚实。",
            extraJson = IdeaItem.encodeQuote("工作室墙面摘录", "#F3EAEB"),
            dominantColors = listOf("#F3EAEB"),
            createdAt = now - 6 * day,
            updatedAt = now - 2 * day
        )

        val fogPaletteColors = listOf("#ECEAE4", "#CDCFC6", "#A3AB9C", "#66705F", "#2F3530")
        val paletteItem = IdeaItem(
            type = ItemType.PALETTE,
            title = "晨雾 Fog",
            extraJson = IdeaItem.encodePalette(fogPaletteColors),
            dominantColors = fogPaletteColors,
            boardIds = listOf(boardId),
            createdAt = now - 5 * day,
            updatedAt = now - 1 * day
        )

        val fogImageItem = IdeaItem(
            type = ItemType.IMAGE,
            title = "清晨薄雾 · 桥面光影",
            content = "低饱和度的雾灰色调，非常适合做画册封面底图。",
            extraJson = IdeaItem.encodeMedia(fogPath),
            dominantColors = fogColors,
            boardIds = listOf(boardId),
            createdAt = now - 6 * day,
            updatedAt = now - 5 * 3600_000L
        )

        val studioImageItem = IdeaItem(
            type = ItemType.IMAGE,
            title = "静物构图参考",
            content = "蓝灰背景搭配暖米色前景，层次很克制。",
            extraJson = IdeaItem.encodeMedia(studioPath),
            dominantColors = studioColors,
            boardIds = listOf(boardId),
            createdAt = now - 4 * day,
            updatedAt = now - 4 * 3600_000L
        )

        val noteItem = IdeaItem(
            type = ItemType.NOTE,
            title = "春季特刊企划简报",
            content = "主题围绕「天气与光线」。共十二页，以大图视觉为主。\n封面希望保持柔和的雾灰调，留白充足，让字体自己说话。",
            boardIds = listOf(boardId),
            pinned = true,
            createdAt = now - 3 * day,
            updatedAt = now - 2 * 3600_000L
        )

        val voiceItem = IdeaItem(
            type = ItemType.VOICE,
            title = "品牌短片开场镜头想法",
            content = "镜头先落在窗边，不要急着拍人脸。清晨光线慢慢铺过桌面，前五秒不加配乐，只保留房间里的环境声。",
            extraJson = IdeaItem.encodeMedia(
                mediaPath = "",
                durationMs = 42_000L,
                waveform = listOf(
                    0.22f, 0.54f, 0.36f, 0.85f, 0.62f, 0.30f, 0.74f, 0.92f,
                    0.48f, 0.34f, 0.68f, 0.50f, 0.82f, 0.44f, 0.26f, 0.60f,
                    0.78f, 0.38f, 0.56f, 0.28f
                )
            ),
            createdAt = now - 2 * day,
            updatedAt = now - 3 * 3600_000L
        )

        val linkItem = IdeaItem(
            type = ItemType.LINK,
            title = "让好点子安静落脚的地方",
            content = "为什么最顺手的笔记工具，从不逼你在落笔前先建文件夹。",
            extraJson = IdeaItem.encodeLink("https://fleeep.app", "fleeep.app"),
            createdAt = now - 1 * day,
            updatedAt = now - 1800_000L
        )

        val checklistItem = IdeaItem(
            type = ItemType.LIST,
            title = "拍摄日清单",
            extraJson = IdeaItem.encodeChecklist(
                listOf(
                    ChecklistEntry(text = "确认自然光时段", checked = true),
                    ChecklistEntry(text = "打印分镜表", checked = false),
                    ChecklistEntry(text = "带亚麻布背景和色卡", checked = false)
                )
            ),
            createdAt = now - 12 * 3600_000L,
            updatedAt = now - 900_000L
        )

        listOf(
            quoteItem, paletteItem, fogImageItem, studioImageItem,
            noteItem, voiceItem, linkItem, checklistItem
        ).forEach { db.upsertItem(it) }

        // Nice starter positions on the freeform moodboard canvas
        db.saveCanvasPlacement(CanvasPlacement(boardId, fogImageItem.id, 18f, 18f, 185f, 1))
        db.saveCanvasPlacement(CanvasPlacement(boardId, paletteItem.id, 198f, 52f, 158f, 2))
        db.saveCanvasPlacement(CanvasPlacement(boardId, studioImageItem.id, 20f, 224f, 162f, 3))
        db.saveCanvasPlacement(CanvasPlacement(boardId, noteItem.id, 188f, 290f, 172f, 4))
    }
}
