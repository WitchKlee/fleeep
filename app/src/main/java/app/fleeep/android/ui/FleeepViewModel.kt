package app.fleeep.android.ui

import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.fleeep.android.RootTab
import app.fleeep.android.ScreenRoute
import app.fleeep.android.data.FleeepRepository
import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.model.NoteEditorDraft
import app.fleeep.android.model.SortOrder
import app.fleeep.android.ui.theme.ThemeMode
import app.fleeep.android.util.ColorUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class LibraryLoad { LOADING, READY, FAILED }

internal data class SearchReceipt(
    val source: List<IdeaItem>,
    val query: String,
    val type: ItemType?,
    val color: String?,
    val matches: List<IdeaItem>
) {
    fun isCurrent(source: List<IdeaItem>, query: String, type: ItemType?, color: String?): Boolean =
        this.source === source && this.query == query && this.type == type && this.color == color
}

class FleeepViewModel(application: Application) : AndroidViewModel(application) {

    val repository = FleeepRepository(application.applicationContext)
    internal var rootTab by mutableStateOf(RootTab.HOME)
    internal var route by mutableStateOf<ScreenRoute>(ScreenRoute.Tabs)
    internal var pendingImageBoardId by mutableStateOf<String?>(null)
    internal var pendingImageOrigin by mutableStateOf<ScreenRoute?>(null)
    private var editingText by mutableStateOf<Pair<String, NoteEditorDraft>?>(null)

    internal fun activeNoteDraft(itemId: String): NoteEditorDraft? =
        editingText?.takeIf { it.first == itemId }?.second

    internal fun updateNoteDraft(itemId: String, draft: NoteEditorDraft) {
        if ((route as? ScreenRoute.Editor)?.item?.id == itemId) editingText = itemId to draft
    }

    internal fun clearNoteDraft(itemId: String) {
        if (editingText?.first == itemId) editingText = null
    }

    private val _libraryLoad = MutableStateFlow(LibraryLoad.LOADING)
    internal val libraryLoad = _libraryLoad.asStateFlow()
    private var libraryJob: Job? = null
    private val editorWrites = Mutex()
    private val _editorWriting = MutableStateFlow<ScreenRoute.Editor?>(null)
    internal val editorWriting = _editorWriting.asStateFlow()
    private val backupJob = Mutex()

    private val uiPrefs = application.getSharedPreferences("fleeep_ui_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromName(uiPrefs.getString("theme_mode", ThemeMode.SYSTEM.name))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        uiPrefs.edit().putString("theme_mode", mode.name).apply()
    }

    val items: StateFlow<List<IdeaItem>> = repository.items
    val boards: StateFlow<List<Board>> = repository.boards
    val placements: StateFlow<Map<Pair<String, String>, CanvasPlacement>> = repository.placements

    private val _sortOrder = MutableStateFlow(SortOrder.entries.firstOrNull { it.name == uiPrefs.getString("sort_order", null) } ?: SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _isTwoColumn = MutableStateFlow(uiPrefs.getBoolean("two_column", true))
    val isTwoColumn: StateFlow<Boolean> = _isTwoColumn.asStateFlow()

    private val _memoryDismissed = MutableStateFlow(false)
    val memoryDismissed: StateFlow<Boolean> = _memoryDismissed.asStateFlow()

    private val _memorySeed = MutableStateFlow(0)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchTypeFilter = MutableStateFlow<ItemType?>(null)
    val searchTypeFilter: StateFlow<ItemType?> = _searchTypeFilter.asStateFlow()

    private val _searchColorHex = MutableStateFlow<String?>(null)
    val searchColorHex: StateFlow<String?> = _searchColorHex.asStateFlow()

    private val _playingItemId = MutableStateFlow<String?>(null)
    val playingItemId: StateFlow<String?> = _playingItemId.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null

    val sortedItems: StateFlow<List<IdeaItem>> = combine(items, sortOrder) { list, sort ->
        withContext(Dispatchers.Default) {
            when (sort) {
                SortOrder.NEWEST -> list.sortedByDescending { it.updatedAt }
                SortOrder.OLDEST -> list.sortedBy { it.createdAt }
                SortOrder.PINNED_FIRST -> list.sortedWith(
                    compareByDescending<IdeaItem> { it.pinned }.thenByDescending { it.updatedAt }
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryItem: StateFlow<IdeaItem?> = combine(items, _memoryDismissed, _memorySeed) { list, dismissed, seed ->
        if (dismissed || list.isEmpty()) null
        else withContext(Dispatchers.Default) {
            if (seed == 0) list.minByOrNull { it.createdAt }
            else list.sortedBy { it.createdAt }[Math.floorMod(seed, list.size)]
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val searchInput = combine(
        combine(items, searchQuery, searchTypeFilter, searchColorHex) { list, query, type, color ->
            SearchReceipt(list, query, type, color, emptyList())
        },
        snapshotFlow { route is ScreenRoute.Search }
    ) { filters, visible -> filters.takeIf { visible } }
    private val _searchReceipt = MutableStateFlow<SearchReceipt?>(null)
    internal val searchReceipt = _searchReceipt.asStateFlow()

    init {
        loadLibrary()
        viewModelScope.launch {
            searchInput.collectLatest { input ->
                if (input == null) {
                    _searchReceipt.value = null
                    return@collectLatest
                }
                val found = withContext(Dispatchers.Default) {
                    val coroutine = currentCoroutineContext()
                    val query = input.query.trim().lowercase()
                    input.source.filter { item ->
                        coroutine.ensureActive()
                        if (input.type != null && item.type != input.type) return@filter false
                        val matchesText = query.isEmpty() ||
                            item.title.contains(query, ignoreCase = true) ||
                            item.content.contains(query, ignoreCase = true) ||
                            when (item.type) {
                                ItemType.LINK -> item.linkUrl().contains(query, ignoreCase = true)
                                ItemType.QUOTE -> item.quoteAuthor().contains(query, ignoreCase = true)
                                ItemType.PALETTE -> item.paletteColors().any { it.contains(query, ignoreCase = true) }
                                ItemType.LIST -> item.checklistEntries().any { it.text.contains(query, ignoreCase = true) }
                                else -> false
                            }
                        if (!matchesText) return@filter false
                        val color = input.color ?: return@filter true
                        item.dominantColors.any { ColorUtils.matchesFilterColor(it, color) } ||
                            when (item.type) {
                                ItemType.PALETTE -> item.paletteColors().any { ColorUtils.matchesFilterColor(it, color) }
                                ItemType.QUOTE -> ColorUtils.matchesFilterColor(item.quoteBgHex(), color)
                                else -> false
                            }
                    }
                }
                _searchReceipt.value = input.copy(matches = found)
            }
        }
    }

    internal fun loadLibrary() {
        if (libraryJob?.isActive == true) return
        _libraryLoad.value = LibraryLoad.LOADING
        libraryJob = viewModelScope.launch {
            try {
                repository.initialize()
                _libraryLoad.value = LibraryLoad.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _libraryLoad.value = LibraryLoad.FAILED
            }
        }
    }

    private suspend fun libraryReady(): Boolean {
        if (libraryLoad.first { it != LibraryLoad.LOADING } == LibraryLoad.READY) return true
        showMessage("本地笔记库暂不可用，请先重试")
        return false
    }

    internal fun saveSearchAsBoard(expected: SearchReceipt?, name: String, onCreated: (Board) -> Unit) {
        if (expected == null || !expected.isCurrent(items.value, searchQuery.value, searchTypeFilter.value, searchColorHex.value)
            || expected.matches.isEmpty() || libraryLoad.value != LibraryLoad.READY) return
        val ids = expected.matches.map { it.id }
        createBoard(name, itemIds = ids, onCreated = onCreated)
    }

    /** A composition can stop awaiting (e.g. rotation) without cancelling a write already handed to this VM. */
    internal suspend fun saveEditorItem(origin: ScreenRoute.Editor, item: IdeaItem): Boolean {
        if (route !== origin || origin.item.id != item.id || _editorWriting.value != null) return false
        _editorWriting.value = origin
        return viewModelScope.async {
            try {
                editorWrites.withLock {
                    if (route !== origin || !libraryReady() || route !== origin) return@withLock false
                    val stored = items.value.firstOrNull { it.id == item.id }
                    if (stored != null && stored == item.copy(updatedAt = stored.updatedAt)) return@withLock true
                    saveToRepository(item)
                }
            } finally {
                if (_editorWriting.value === origin) _editorWriting.value = null
            }
        }.await()
    }

    private suspend fun saveToRepository(item: IdeaItem): Boolean = try {
        repository.saveItem(item)
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        showMessage("未能确认保存，编辑内容仍在原处，请重试")
        false
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun toggleLayout() {
        _isTwoColumn.value = !_isTwoColumn.value
        uiPrefs.edit().putBoolean("two_column", _isTwoColumn.value).apply()
    }

    fun cycleSortOrder() {
        val next = when (_sortOrder.value) {
            SortOrder.NEWEST -> SortOrder.PINNED_FIRST
            SortOrder.PINNED_FIRST -> SortOrder.OLDEST
            SortOrder.OLDEST -> SortOrder.NEWEST
        }
        _sortOrder.value = next
        uiPrefs.edit().putString("sort_order", next.name).apply()
        showMessage("排序方式：${next.label}")
    }

    fun shuffleMemory() {
        _memorySeed.value += 1
    }

    fun dismissMemory() {
        _memoryDismissed.value = true
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setSearchTypeFilter(type: ItemType?) {
        _searchTypeFilter.value = type
    }

    fun setSearchColorHex(hex: String?) {
        _searchColorHex.value = if (_searchColorHex.value == hex) null else hex
    }

    fun resetSearch() {
        _searchQuery.value = ""
        _searchTypeFilter.value = null
        _searchColorHex.value = null
    }

    fun saveItem(item: IdeaItem, onSaved: ((IdeaItem) -> Unit)? = null) {
        viewModelScope.launch {
            if (libraryReady() && saveToRepository(item)) onSaved?.invoke(item)
        }
    }

    fun togglePin(itemId: String) {
        viewModelScope.launch { repository.togglePin(itemId) }
    }

    fun toggleChecklist(itemId: String, entryId: String) {
        viewModelScope.launch { repository.toggleChecklistEntry(itemId, entryId) }
    }

    fun deleteItem(itemId: String, onDeleted: (() -> Unit)? = null) {
        if (_playingItemId.value == itemId) stopAudio()
        viewModelScope.launch {
            editorWrites.withLock {
                if (!libraryReady()) return@withLock
                try {
                    repository.deleteItem(itemId)
                    clearNoteDraft(itemId)
                    showMessage("已删除")
                    onDeleted?.invoke()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    showMessage("删除未完成，请重试")
                }
            }
        }
    }

    fun importImageItem(uri: Uri, boardId: String?, onCreated: (IdeaItem) -> Unit) {
        viewModelScope.launch {
            if (uri.scheme != "content" || !libraryReady()) return@launch
            val res = withContext(Dispatchers.IO) { repository.media.importImageFromUri(uri) }
            if (res == null) {
                showMessage("读取图片失败")
                return@launch
            }
            val (relPath, colors) = res
            val item = IdeaItem(
                type = ItemType.IMAGE,
                title = "",
                extraJson = IdeaItem.encodeMedia(relPath),
                dominantColors = colors,
                boardIds = if (boardId != null) listOf(boardId) else emptyList()
            )
            if (saveToRepository(item)) onCreated(item)
        }
    }

    fun extractPaletteFromImage(item: IdeaItem, onCreated: (IdeaItem) -> Unit) {
        viewModelScope.launch {
            val palette = repository.extractPaletteCardFromImage(item)
            if (palette != null) {
                showMessage("已提取色卡")
                onCreated(palette)
            } else {
                showMessage("无法从该图片提取颜色")
            }
        }
    }

    fun createBoard(name: String, description: String = "", itemIds: List<String> = emptyList(), onCreated: ((Board) -> Unit)? = null) {
        viewModelScope.launch {
            if (!libraryReady()) return@launch
            try {
                val b = repository.createBoard(name, description, itemIds)
                showMessage("已创建看板「${b.name}」")
                onCreated?.invoke(b)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showMessage("看板未能创建，请重试")
            }
        }
    }

    fun updateBoard(board: Board) {
        viewModelScope.launch { repository.updateBoard(board) }
    }

    fun toggleBoardViewMode(board: Board) {
        val next = if (board.viewMode == BoardViewMode.GRID) BoardViewMode.CANVAS else BoardViewMode.GRID
        viewModelScope.launch { repository.updateBoard(board.copy(viewMode = next)) }
    }

    fun deleteBoard(boardId: String) {
        viewModelScope.launch {
            repository.deleteBoard(boardId)
            showMessage("已删除看板")
        }
    }

    fun addItemToBoard(boardId: String, itemId: String) {
        viewModelScope.launch { repository.addItemToBoard(boardId, itemId) }
    }

    fun removeItemFromBoard(boardId: String, itemId: String) {
        viewModelScope.launch { repository.removeItemFromBoard(boardId, itemId) }
    }

    fun saveCanvasPlacement(placement: CanvasPlacement) {
        viewModelScope.launch { repository.savePlacement(placement) }
    }

    fun exportPaletteImage(title: String, colors: List<String>, share: Boolean) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val bmp = repository.media.exportPaletteBitmap(title, colors)
                try {
                    if (share) {
                        repository.media.shareBitmap(bmp, "palette")
                        true
                    } else {
                        repository.media.saveBitmapToGallery(bmp, title.ifBlank { "Fleeep色卡" })
                    }
                } finally {
                    bmp.recycle()
                }
            }
            if (!share) {
                showMessage(if (ok) "色卡已保存到系统相册" else "保存失败")
            }
        }
    }

    fun exportMoodboard(board: Board, share: Boolean) {
        viewModelScope.launch {
            val boardItems = items.value.filter { board.id in it.boardIds }
            val boardPlacements = placements.value
                .filterKeys { it.first == board.id }
                .mapKeys { it.key.second }
            val ok = withContext(Dispatchers.IO) {
                val bmp = repository.media.exportMoodboardBitmap(board, boardItems, boardPlacements)
                try {
                    if (share) {
                        repository.media.shareBitmap(bmp, "moodboard")
                        true
                    } else {
                        repository.media.saveBitmapToGallery(bmp, board.name)
                    }
                } finally {
                    bmp.recycle()
                }
            }
            if (!share) {
                showMessage(if (ok) "情绪板已保存到系统相册" else "导出失败")
            }
        }
    }

    private fun handleBackupDocument(uri: Uri, action: suspend () -> Unit) {
        if (uri.scheme != "content") {
            showMessage("请选择系统文件管理器中的备份文件")
            return
        }
        viewModelScope.launch {
            if (!backupJob.tryLock()) {
                showMessage("已有备份操作正在进行")
                return@launch
            }
            try {
                if (libraryReady()) action()
            } finally {
                backupJob.unlock()
            }
        }
    }

    fun exportBackup(uri: Uri) = handleBackupDocument(uri) {
        val ok = repository.exportBackupJson(uri)
        showMessage(if (ok) "资料备份已导出（不含附件文件）" else "备份导出失败，请修改位置后重试")
    }

    fun importBackup(uri: Uri) = handleBackupDocument(uri) {
        val result = repository.importBackupDetailed(uri)
        if (result == null) {
            showMessage("未能读取或验证备份，没有覆盖本机记录")
        } else {
            val message = buildString {
                append("新增 ").append(result.importedItems).append(" 条，本机记录已保留")
                if (result.conflictsPreserved > 0) append("；冲突版本已保留")
                if (result.missingAttachments > 0) append("；").append(result.missingAttachments).append(" 条缺少附件")
                if (result.refreshPending) append("；请重试加载以刷新列表")
            }
            showMessage(message)
            if (result.refreshPending) _libraryLoad.value = LibraryLoad.FAILED
        }
    }

    fun handleSharedText(text: String) {
        if (text.length > 256_000) {
            showMessage("分享的文字太长，请分段导入")
            return
        }
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val urlRegex = Regex("https?://\\S+")
        val matchedUrl = urlRegex.find(trimmed)?.value
        val item = if (matchedUrl != null) {
            val titlePart = trimmed.replace(matchedUrl, "").trim()
            IdeaItem(
                type = ItemType.LINK,
                title = titlePart.ifBlank { matchedUrl.removePrefix("https://").removePrefix("http://").substringBefore("/") },
                content = trimmed,
                extraJson = IdeaItem.encodeLink(matchedUrl)
            )
        } else {
            IdeaItem(
                type = ItemType.NOTE,
                title = trimmed.lines().firstOrNull()?.take(28) ?: "分享的笔记",
                content = trimmed
            )
        }
        saveItem(item) {
            showMessage("已保存到 Fleeep")
        }
    }

    fun handleSharedImage(uri: Uri) {
        importImageItem(uri, null) {
            showMessage("已将分享的图片保存到 Fleeep")
        }
    }

    fun toggleAudioPlayback(item: IdeaItem) {
        if (_playingItemId.value == item.id) {
            stopAudio()
            return
        }
        stopAudio()
        val file = repository.media.resolveMediaFile(item.mediaPath())
        if (file == null) {
            showMessage("示例卡片无录音文件，可新建真实语音备忘")
            return
        }
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    _playingItemId.value = null
                    stopAudio()
                }
                start()
            }
            _playingItemId.value = item.id
        } catch (_: Exception) {
            showMessage("音频播放失败")
            stopAudio()
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        _playingItemId.value = null
    }

    override fun onCleared() {
        super.onCleared()
        stopAudio()
    }
}
