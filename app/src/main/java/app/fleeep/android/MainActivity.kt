package app.fleeep.android

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.BadParcelableException
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.FleeepViewModel
import app.fleeep.android.ui.LibraryLoad
import app.fleeep.android.ui.components.NewItemSheet
import app.fleeep.android.ui.components.SoftCircleButton
import app.fleeep.android.ui.components.SoftMotion
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.screens.BoardDetailScreen
import app.fleeep.android.ui.screens.BoardsScreen
import app.fleeep.android.ui.screens.HomeScreen
import app.fleeep.android.ui.screens.ItemEditorScreen
import app.fleeep.android.ui.screens.SearchScreen
import app.fleeep.android.ui.screens.SettingsSheet
import app.fleeep.android.ui.theme.FleeepTheme
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme

internal enum class RootTab { HOME, BOARDS }

internal sealed interface ScreenRoute {
    data object Tabs : ScreenRoute
    class Search : ScreenRoute
    data class BoardDetail(val boardId: String) : ScreenRoute
    data class Editor(
        val item: IdeaItem,
        val isExisting: Boolean,
        val returnBoardId: String? = null,
        val returnSearch: Search? = null
    ) : ScreenRoute {
        fun returnRoute(): ScreenRoute = when {
            returnBoardId != null -> BoardDetail(returnBoardId)
            returnSearch != null -> returnSearch
            else -> Tabs
        }
    }
}

class MainActivity : ComponentActivity() {

    private val viewModel: FleeepViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIncomingIntent(intent)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            FleeepTheme(themeMode = themeMode) {
                SyncSystemBars()
                FleeepAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val mime = intent.type ?: return
        try {
            when {
                mime.startsWith("text/") -> {
                    intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.let(viewModel::handleSharedText)
                }
                mime.startsWith("image/") -> {
                    val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                    }
                    if (uri?.scheme == "content") viewModel.handleSharedImage(uri)
                }
            }
        } catch (_: BadParcelableException) {
            viewModel.showMessage("无法读取分享内容")
        } catch (_: ClassCastException) {
            viewModel.showMessage("无法读取分享内容")
        }
    }
}

@Composable
private fun SyncSystemBars() {
    val isDark = SoftTheme.colors.isDark
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }
}

@Composable
private fun FleeepAppRoot(viewModel: FleeepViewModel) {
    val c = SoftTheme.colors
    val reduced = SoftTheme.reducedMotion
    val navMs = if (reduced) 0 else SoftMotion.NormalMs

    val items by viewModel.sortedItems.collectAsState()
    val allItems by viewModel.items.collectAsState()
    val boards by viewModel.boards.collectAsState()
    val placements by viewModel.placements.collectAsState()
    val isTwoColumn by viewModel.isTwoColumn.collectAsState()
    val memoryItem by viewModel.memoryItem.collectAsState()
    val playingItemId by viewModel.playingItemId.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchType by viewModel.searchTypeFilter.collectAsState()
    val searchColor by viewModel.searchColorHex.collectAsState()
    val libraryLoad by viewModel.libraryLoad.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val searchReceipt by viewModel.searchReceipt.collectAsState()
    val editorWriting by viewModel.editorWriting.collectAsState()
    val searchIsCurrent = searchReceipt?.isCurrent(allItems, searchQuery, searchType, searchColor) == true
    val searchResults = if (searchIsCurrent) searchReceipt?.matches.orEmpty() else emptyList()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    var activeTab by viewModel::rootTab
    var route by viewModel::route
    var showNewSheet by remember { mutableStateOf(false) }
    var newSheetBoardId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    val quickImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetBoard = viewModel.pendingImageBoardId
        val origin = viewModel.pendingImageOrigin
        viewModel.pendingImageBoardId = null
        viewModel.pendingImageOrigin = null
        if (uri != null && origin != null && route === origin) {
            viewModel.importImageItem(uri, targetBoard) { created ->
                if (route === origin) {
                    route = ScreenRoute.Editor(created, isExisting = true,
                        returnBoardId = (origin as? ScreenRoute.BoardDetail)?.boardId)
                }
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    // The active editor owns both hardware and toolbar Back, including unsaved edits.
    BackHandler(enabled = route is ScreenRoute.BoardDetail || route is ScreenRoute.Search) {
        route = ScreenRoute.Tabs
    }

    Scaffold(
        containerColor = c.bgPrimary,
        // The destination pages own their edge-to-edge top/bottom padding; do not add a second system inset.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding().imePadding()) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = c.ink,
                    contentColor = c.onInk
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    val enteringSub = initialState == ScreenRoute.Tabs && targetState != ScreenRoute.Tabs
                    val leavingSub = initialState != ScreenRoute.Tabs && targetState == ScreenRoute.Tabs
                    when {
                        reduced -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        enteringSub -> {
                            (fadeIn(tween(navMs, easing = SoftStandardEasing)) +
                                slideInHorizontally(tween(navMs, easing = SoftStandardEasing)) { it / 14 }) togetherWith
                                fadeOut(tween(navMs / 2, easing = SoftStandardEasing))
                        }
                        leavingSub -> {
                            fadeIn(tween(navMs, easing = SoftStandardEasing)) togetherWith
                                (fadeOut(tween(navMs, easing = SoftStandardEasing)) +
                                    slideOutHorizontally(tween(navMs, easing = SoftStandardEasing)) { it / 14 })
                        }
                        else -> {
                            fadeIn(tween(navMs, easing = SoftStandardEasing)) togetherWith
                                fadeOut(tween(navMs / 2, easing = SoftStandardEasing))
                        }
                    }
                },
                label = "route_transition"
            ) { current ->
                when (current) {
                    ScreenRoute.Tabs -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = {
                                    fadeIn(tween(navMs, easing = SoftStandardEasing)) togetherWith
                                        fadeOut(tween(navMs / 2, easing = SoftStandardEasing))
                                },
                                label = "tab_transition"
                            ) { tab ->
                                when (tab) {
                                    RootTab.HOME -> HomeScreen(
                                        items = items,
                                        memoryItem = memoryItem,
                                        isTwoColumn = isTwoColumn,
                                        playingItemId = playingItemId,
                                        onOpenSearch = {
                                            if (route == ScreenRoute.Tabs) route = ScreenRoute.Search()
                                        },
                                        onToggleLayout = viewModel::toggleLayout,
                                        onCycleSort = viewModel::cycleSortOrder,
                                        onOpenSettings = { showSettings = true },
                                        onShuffleMemory = viewModel::shuffleMemory,
                                        onDismissMemory = viewModel::dismissMemory,
                                        onOpenItem = { item ->
                                            if (route == ScreenRoute.Tabs) route = ScreenRoute.Editor(item, isExisting = true)
                                        },
                                        onToggleCheck = viewModel::toggleChecklist,
                                        onToggleAudio = viewModel::toggleAudioPlayback,
                                        onNewNote = if (libraryLoad == LibraryLoad.READY) {
                                            {
                                                if (route == ScreenRoute.Tabs) {
                                                    route = ScreenRoute.Editor(IdeaItem(type = ItemType.NOTE), isExisting = false)
                                                }
                                            }
                                        } else null,
                                        sortLabel = sortOrder.label,
                                        isLoading = libraryLoad == LibraryLoad.LOADING ||
                                            (libraryLoad == LibraryLoad.READY && allItems.isNotEmpty() && items.isEmpty()),
                                        loadFailed = libraryLoad == LibraryLoad.FAILED,
                                        onRetryLoad = viewModel::loadLibrary
                                    )
                                    RootTab.BOARDS -> BoardsScreen(
                                        boards = boards,
                                        allItems = allItems,
                                        onOpenBoard = { b -> route = ScreenRoute.BoardDetail(b.id) },
                                        onCreateBoard = { name, desc -> viewModel.createBoard(name, desc) }
                                    )
                                }
                            }

                            FloatingBottomBar(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it },
                                onOpenNew = {
                                    if (libraryLoad == LibraryLoad.READY) {
                                        newSheetBoardId = null
                                        showNewSheet = true
                                    } else {
                                        viewModel.showMessage("本地笔记库尚未就绪")
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 18.dp)
                            )
                        }
                    }

                    is ScreenRoute.Search -> SearchScreen(
                        query = searchQuery,
                        selectedType = searchType,
                        selectedColorHex = searchColor,
                        results = searchResults,
                        playingItemId = playingItemId,
                        onQueryChange = viewModel::setSearchQuery,
                        onSelectType = viewModel::setSearchTypeFilter,
                        onSelectColor = viewModel::setSearchColorHex,
                        onReset = viewModel::resetSearch,
                        onSaveAsBoard = { boardName ->
                            if (route === current) {
                                viewModel.saveSearchAsBoard(searchReceipt, boardName) { created ->
                                    if (route === current) route = ScreenRoute.BoardDetail(created.id)
                                }
                            }
                        },
                        onBack = { if (route === current) route = ScreenRoute.Tabs },
                        onOpenItem = { item ->
                            if (route === current) {
                                route = ScreenRoute.Editor(item, isExisting = true, returnSearch = current)
                            }
                        },
                        onToggleCheck = viewModel::toggleChecklist,
                        onToggleAudio = viewModel::toggleAudioPlayback,
                        isLoading = libraryLoad == LibraryLoad.LOADING,
                        resultsAreCurrent = searchIsCurrent,
                        loadFailed = libraryLoad == LibraryLoad.FAILED,
                        onRetryLoad = viewModel::loadLibrary
                    )

                    is ScreenRoute.BoardDetail -> {
                        val board = boards.firstOrNull { it.id == current.boardId }
                        if (board == null) {
                            LaunchedEffect(current, libraryLoad) {
                                if (libraryLoad != LibraryLoad.LOADING && route === current) route = ScreenRoute.Tabs
                            }
                        } else {
                            BoardDetailScreen(
                                board = board,
                                allItems = allItems,
                                placements = placements,
                                playingItemId = playingItemId,
                                onBack = { route = ScreenRoute.Tabs },
                                onToggleViewMode = { viewModel.toggleBoardViewMode(board) },
                                onRenameBoard = { newName -> viewModel.updateBoard(board.copy(name = newName)) },
                                onDeleteBoard = {
                                    viewModel.deleteBoard(board.id)
                                    route = ScreenRoute.Tabs
                                },
                                onExportMoodboard = { share -> viewModel.exportMoodboard(board, share) },
                                onAddExistingItem = { itemId -> viewModel.addItemToBoard(board.id, itemId) },
                                onRemoveItemFromBoard = { itemId -> viewModel.removeItemFromBoard(board.id, itemId) },
                                onSavePlacement = viewModel::saveCanvasPlacement,
                                onOpenNewForBoard = {
                                    newSheetBoardId = board.id
                                    showNewSheet = true
                                },
                                onOpenItem = { item ->
                                    route = ScreenRoute.Editor(item, isExisting = true, returnBoardId = board.id)
                                },
                                onToggleCheck = viewModel::toggleChecklist,
                                onToggleAudio = viewModel::toggleAudioPlayback
                            )
                        }
                    }

                    is ScreenRoute.Editor -> {
                        val stored = allItems.firstOrNull { it.id == current.item.id }
                        val isActive = route === current
                        ItemEditorScreen(
                            initialItem = current.item,
                            isExisting = current.isExisting || stored != null,
                            boards = boards,
                            mediaHelper = viewModel.repository.media,
                            playingItemId = playingItemId,
                            onBack = {
                                if (route === current) {
                                    viewModel.clearNoteDraft(current.item.id)
                                    route = current.returnRoute()
                                }
                            },
                            onSave = { saved ->
                                if (route === current && saved.id == current.item.id) viewModel.saveEditorItem(current, saved)
                                else false
                            },
                            onDelete = { id ->
                                if (route === current && id == current.item.id) viewModel.deleteItem(id) {
                                    if (route === current) route = current.returnRoute()
                                }
                            },
                            onExtractPalette = { imageItem ->
                                // Color extraction creates its own card. A late receipt must not replace
                                // image editing, since the user could have typed more while it worked.
                                if (route === current) viewModel.extractPaletteFromImage(imageItem) {}
                            },
                            onExportPalette = viewModel::exportPaletteImage,
                            onToggleAudio = viewModel::toggleAudioPlayback,
                            onShowMessage = viewModel::showMessage,
                            isActive = isActive,
                            noteDraft = viewModel.activeNoteDraft(current.item.id),
                            onNoteDraftChange = { draft ->
                                if (route === current) viewModel.updateNoteDraft(current.item.id, draft)
                            },
                            persistedItem = stored,
                            persistentWriteInFlight = editorWriting === current
                        )
                    }
                }
            }
        }
    }

    if (showNewSheet) {
        NewItemSheet(
            boards = boards,
            initialBoardId = newSheetBoardId,
            onDismiss = { showNewSheet = false },
            onSelectType = { type, chosenBoardId ->
                showNewSheet = false
                if (type == ItemType.IMAGE) {
                    viewModel.pendingImageBoardId = chosenBoardId
                    viewModel.pendingImageOrigin = route
                    quickImagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    val fresh = IdeaItem(
                        type = type,
                        boardIds = if (chosenBoardId != null) listOf(chosenBoardId) else emptyList()
                    )
                    route = ScreenRoute.Editor(
                        item = fresh,
                        isExisting = false,
                        returnBoardId = newSheetBoardId
                    )
                }
            }
        )
    }

    if (showSettings) {
        SettingsSheet(
            itemCount = allItems.size,
            boardCount = boards.size,
            themeMode = themeMode,
            onSelectThemeMode = viewModel::setThemeMode,
            onDismiss = { showSettings = false },
            onExportBackup = {
                showSettings = false
                exportBackupLauncher.launch("fleeep-backup.json")
            },
            onImportBackup = {
                showSettings = false
                importBackupLauncher.launch(arrayOf("application/json", "*/*"))
            }
        )
    }
}

@Composable
private fun FloatingBottomBar(
    activeTab: RootTab,
    onSelectTab: (RootTab) -> Unit,
    onOpenNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SoftTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = c.floatingBg,
            border = BorderStroke(1.dp, c.border),
            shadowElevation = if (c.isDark) 0.dp else 4.dp
        ) {
            Row(
                modifier = Modifier.padding(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NavPillItem(
                    label = "首页",
                    icon = Icons.Rounded.Home,
                    selected = activeTab == RootTab.HOME,
                    onClick = { onSelectTab(RootTab.HOME) }
                )
                NavPillItem(
                    label = "看板",
                    icon = Icons.Rounded.GridView,
                    selected = activeTab == RootTab.BOARDS,
                    onClick = { onSelectTab(RootTab.BOARDS) }
                )
            }
        }

        SoftCircleButton(
            icon = Icons.Rounded.Add,
            contentDescription = "新建灵感",
            onClick = onOpenNew,
            size = 56.dp,
            iconSize = 26.dp,
            containerColor = c.ink,
            iconTint = c.onInk,
            borderColor = null,
            elevation = if (c.isDark) 1.dp else 5.dp
        )
    }
}

@Composable
private fun NavPillItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = SoftTheme.colors
    val reduced = SoftTheme.reducedMotion
    val dur = if (reduced) 0 else SoftMotion.NormalMs

    val bg by animateColorAsState(
        targetValue = if (selected) c.bgSelected else Color.Transparent,
        animationSpec = tween(dur, easing = SoftStandardEasing),
        label = "nav_pill_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) c.textPrimary else c.iconMuted,
        animationSpec = tween(dur, easing = SoftStandardEasing),
        label = "nav_icon_tint"
    )

    Row(
        modifier = Modifier
            .softClickable(pressedScale = 0.95f, shape = RoundedCornerShape(999.dp), onClick = onClick)
            .background(bg)
            .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(dur, easing = SoftStandardEasing)) +
                expandHorizontally(tween(dur, easing = SoftStandardEasing)),
            exit = fadeOut(tween(dur / 2, easing = SoftStandardEasing)) +
                shrinkHorizontally(tween(dur, easing = SoftStandardEasing))
        ) {
            Row {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = c.textPrimary
                )
            }
        }
    }
}
