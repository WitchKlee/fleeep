package app.fleeep.android.ui

import android.app.Application
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.fleeep.android.data.FleeepRepository
import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.model.SortOrder
import app.fleeep.android.ui.theme.ThemeMode
import app.fleeep.android.util.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FleeepViewModel(application: Application) : AndroidViewModel(application) {

    val repository = FleeepRepository(application.applicationContext)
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

    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _isTwoColumn = MutableStateFlow(true)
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
        when (sort) {
            SortOrder.NEWEST -> list.sortedByDescending { it.updatedAt }
            SortOrder.OLDEST -> list.sortedBy { it.createdAt }
            SortOrder.PINNED_FIRST -> list.sortedWith(
                compareByDescending<IdeaItem> { it.pinned }.thenByDescending { it.updatedAt }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryItem: StateFlow<IdeaItem?> = combine(items, _memoryDismissed, _memorySeed) { list, dismissed, seed ->
        if (dismissed || list.isEmpty()) null
        else {
            val candidates = list.sortedBy { it.createdAt }
            candidates[seed % candidates.size]
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val searchResults: StateFlow<List<IdeaItem>> = combine(
        items, searchQuery, searchTypeFilter, searchColorHex
    ) { list, query, typeFilter, colorHex ->
        val q = query.trim().lowercase()
        list.filter { item ->
            val typeOk = typeFilter == null || item.type == typeFilter
            val queryOk = if (q.isEmpty()) true else {
                item.title.lowercase().contains(q) ||
                    item.content.lowercase().contains(q) ||
                    item.linkUrl().lowercase().contains(q) ||
                    item.quoteAuthor().lowercase().contains(q) ||
                    item.paletteColors().any { it.lowercase().contains(q) } ||
                    item.checklistEntries().any { it.text.lowercase().contains(q) }
            }
            val colorOk = if (colorHex == null) true else {
                val allItemColors = buildList {
                    addAll(item.dominantColors)
                    if (item.type == ItemType.PALETTE) addAll(item.paletteColors())
                    if (item.type == ItemType.QUOTE) add(item.quoteBgHex())
                }
                allItemColors.any { ColorUtils.matchesFilterColor(it, colorHex) }
            }
            typeOk && queryOk && colorOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.initialize()
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun toggleLayout() {
        _isTwoColumn.value = !_isTwoColumn.value
    }

    fun cycleSortOrder() {
        val next = when (_sortOrder.value) {
            SortOrder.NEWEST -> SortOrder.PINNED_FIRST
            SortOrder.PINNED_FIRST -> SortOrder.OLDEST
            SortOrder.OLDEST -> SortOrder.NEWEST
        }
        _sortOrder.value = next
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
            repository.saveItem(item)
            onSaved?.invoke(item)
        }
    }

    fun togglePin(itemId: String) {
        viewModelScope.launch { repository.togglePin(itemId) }
    }

    fun toggleChecklist(itemId: String, entryId: String) {
        viewModelScope.launch { repository.toggleChecklistEntry(itemId, entryId) }
    }

    fun deleteItem(itemId: String) {
        if (_playingItemId.value == itemId) stopAudio()
        viewModelScope.launch {
            repository.deleteItem(itemId)
            showMessage("已删除")
        }
    }

    fun importImageItem(uri: Uri, boardId: String?, onCreated: (IdeaItem) -> Unit) {
        viewModelScope.launch {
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
            repository.saveItem(item)
            onCreated(item)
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
            val b = repository.createBoard(name, description, itemIds)
            showMessage("已创建看板「${b.name}」")
            onCreated?.invoke(b)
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

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = repository.exportBackupJson(uri)
            showMessage(if (ok) "备份已导出" else "备份导出失败")
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val count = repository.importBackupJson(uri)
            showMessage(if (count >= 0) "已恢复 $count 条灵感记录" else "备份文件解析失败")
        }
    }

    fun handleSharedText(text: String) {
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
