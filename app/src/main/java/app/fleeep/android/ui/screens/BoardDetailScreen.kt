package app.fleeep.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.CanvasPlacement
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.components.IdeaCard
import app.fleeep.android.ui.components.SoftCircleButton
import app.fleeep.android.ui.components.SoftMotion
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.util.ColorUtils
import kotlin.math.roundToInt

@Composable
fun BoardDetailScreen(
    board: Board,
    allItems: List<IdeaItem>,
    placements: Map<Pair<String, String>, CanvasPlacement>,
    playingItemId: String?,
    onBack: () -> Unit,
    onToggleViewMode: () -> Unit,
    onRenameBoard: (String) -> Unit,
    onDeleteBoard: () -> Unit,
    onExportMoodboard: (Boolean) -> Unit,
    onAddExistingItem: (String) -> Unit,
    onRemoveItemFromBoard: (String) -> Unit,
    onSavePlacement: (CanvasPlacement) -> Unit,
    onOpenNewForBoard: () -> Unit,
    onOpenItem: (IdeaItem) -> Unit,
    onToggleCheck: (String, String) -> Unit,
    onToggleAudio: (IdeaItem) -> Unit
) {
    val c = SoftTheme.colors
    val reduced = SoftTheme.reducedMotion
    val animMs = if (reduced) 0 else SoftMotion.NormalMs

    val boardItems = remember(allItems, board.id) {
        allItems.filter { board.id in it.boardIds }
    }
    var selectedType by remember { mutableStateOf<ItemType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showPickExistingDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var renameText by remember(board.name) { mutableStateOf(board.name) }

    val filteredItems = remember(boardItems, selectedType, searchQuery) {
        val q = searchQuery.trim().lowercase()
        boardItems.filter { item ->
            val typeOk = selectedType == null || item.type == selectedType
            val qOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.content.lowercase().contains(q) ||
                item.paletteColors().any { it.lowercase().contains(q) }
            typeOk && qOk
        }
    }

    val typeCounts = remember(boardItems) {
        ItemType.entries.mapNotNull { t ->
            val count = boardItems.count { it.type == t }
            if (count > 0) t to count else null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgPrimary)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: independent floating circular buttons left & right + centered title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoftCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    onClick = onBack,
                    size = 46.dp,
                    elevation = if (c.isDark) 0.dp else 1.dp
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = board.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.5.sp),
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${boardItems.size} 条素材 · ${ColorUtils.formatRelativeTime(board.updatedAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textTertiary
                    )
                }

                Box {
                    SoftCircleButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "更多选项",
                        onClick = { menuExpanded = true },
                        size = 46.dp,
                        elevation = if (c.isDark) 0.dp else 1.dp
                    )

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = c.bgSurface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (board.viewMode == BoardViewMode.GRID) "切换到自由情绪板画布"
                                    else "切换到整齐网格视图",
                                    color = c.textPrimary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleViewMode()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("从灵感库添加已有素材", color = c.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                showPickExistingDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("导出情绪板到相册", color = c.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                onExportMoodboard(false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("分享情绪板图片", color = c.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                onExportMoodboard(true)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("重命名看板", color = c.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                renameText = board.name
                                showRenameDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("删除看板", color = c.danger) },
                            onClick = {
                                menuExpanded = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }

            // Type count pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterPill(
                        label = "全部",
                        count = boardItems.size,
                        selected = selectedType == null,
                        onClick = { selectedType = null }
                    )
                }
                items(typeCounts) { (type, count) ->
                    FilterPill(
                        label = type.label,
                        count = count,
                        selected = selectedType == type,
                        onClick = { selectedType = if (selectedType == type) null else type }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main content: GRID vs FREEFORM CANVAS with smooth crossfade
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (filteredItems.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "看板里还没有素材",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "点右下角 + 新建，或右上角菜单从灵感库加入",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textTertiary
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = board.viewMode,
                        transitionSpec = {
                            fadeIn(tween(animMs, easing = SoftStandardEasing)) togetherWith
                                fadeOut(tween(animMs / 2, easing = SoftStandardEasing))
                        },
                        label = "board_mode_transition"
                    ) { mode ->
                        if (mode == BoardViewMode.GRID) {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = 12.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredItems, key = { it.id }) { item ->
                                    IdeaCard(
                                        item = item,
                                        isPlaying = playingItemId == item.id,
                                        onClick = { onOpenItem(item) },
                                        onToggleCheck = { entryId -> onToggleCheck(item.id, entryId) },
                                        onToggleAudio = { onToggleAudio(item) }
                                    )
                                }
                            }
                        } else {
                            MoodboardCanvasView(
                                boardId = board.id,
                                items = filteredItems,
                                placements = placements,
                                playingItemId = playingItemId,
                                onSavePlacement = onSavePlacement,
                                onOpenItem = onOpenItem,
                                onToggleCheck = onToggleCheck,
                                onToggleAudio = onToggleAudio
                            )
                        }
                    }
                }
            }
        }

        // Bottom floating capsule search + mode toggle + add FAB (Soft Agent UI floating surfaces)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(999.dp),
                color = c.floatingBg,
                border = BorderStroke(1.dp, c.border),
                shadowElevation = if (c.isDark) 0.dp else 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = c.iconMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.textPrimary),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "在看板中搜索",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textTertiary
                                )
                            }
                            inner()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清除",
                            tint = c.iconMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .softClickable(pressedScale = 0.9f, shape = CircleShape) { searchQuery = "" }
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            SoftCircleButton(
                icon = if (board.viewMode == BoardViewMode.GRID)
                    Icons.Rounded.DashboardCustomize else Icons.Rounded.GridView,
                contentDescription = "切换画布/网格",
                onClick = onToggleViewMode,
                size = 50.dp,
                iconSize = 21.dp,
                containerColor = c.floatingBg,
                iconTint = c.textPrimary,
                borderColor = c.border,
                elevation = if (c.isDark) 0.dp else 3.dp
            )

            Spacer(Modifier.width(8.dp))

            SoftCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "向看板添加新内容",
                onClick = onOpenNewForBoard,
                size = 50.dp,
                iconSize = 24.dp,
                containerColor = c.ink,
                iconTint = c.onInk,
                borderColor = null,
                elevation = if (c.isDark) 1.dp else 4.dp
            )
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("重命名看板", color = c.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("看板名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) {
                        onRenameBoard(renameText.trim())
                        showRenameDialog = false
                    }
                }) { Text("保存", color = c.accentText) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("取消", color = c.textSecondary) }
            }
        )
    }

    if (showPickExistingDialog) {
        AlertDialog(
            onDismissRequest = { showPickExistingDialog = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("选择看板素材", color = c.textPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allItems, key = { it.id }) { item ->
                        val inBoard = board.id in item.boardIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .softClickable(pressedScale = 0.98f, shape = RoundedCornerShape(14.dp)) {
                                    if (inBoard) onRemoveItemFromBoard(item.id)
                                    else onAddExistingItem(item.id)
                                }
                                .background(if (inBoard) c.bgSelected else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title.ifBlank { item.content.take(24).ifBlank { item.type.label } },
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.type.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textTertiary
                                )
                            }
                            if (inBoard) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "已加入",
                                    tint = c.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickExistingDialog = false }) { Text("完成", color = c.accentText) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("删除看板？", color = c.textPrimary) },
            text = { Text("仅删除看板本身，里面的灵感素材仍保留在首页。", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteBoard()
                }) { Text("删除", color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun MoodboardCanvasView(
    boardId: String,
    items: List<IdeaItem>,
    placements: Map<Pair<String, String>, CanvasPlacement>,
    playingItemId: String?,
    onSavePlacement: (CanvasPlacement) -> Unit,
    onOpenItem: (IdeaItem) -> Unit,
    onToggleCheck: (String, String) -> Unit,
    onToggleAudio: (IdeaItem) -> Unit
) {
    val c = SoftTheme.colors
    val density = LocalDensity.current
    var zoom by remember { mutableFloatStateOf(0.85f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var maxZ by remember {
        mutableIntStateOf(placements.values.maxOfOrNull { it.zIndex } ?: 10)
    }

    val liveMap = remember(boardId, items.map { it.id }) {
        mutableStateMapOf<String, CanvasPlacement>().apply {
            items.forEachIndexed { idx, item ->
                val p = placements[boardId to item.id] ?: CanvasPlacement(
                    boardId = boardId,
                    itemId = item.id,
                    x = 18f + (idx % 2) * 186f,
                    y = 18f + (idx / 2) * 220f,
                    widthDp = 170f,
                    zIndex = idx + 1
                )
                put(item.id, p)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    panX += dragAmount.x
                    panY += dragAmount.y
                }
            }
    ) {
        // Subtle theme-aware dot-grid background
        val dotColor = c.canvasDot
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = with(density) { (22.dp * zoom).toPx().coerceAtLeast(10f) }
            val startX = ((panX % stepPx) + stepPx) % stepPx
            val startY = ((panY % stepPx) + stepPx) % stepPx
            var x = startX
            while (x < size.width) {
                var y = startY
                while (y < size.height) {
                    drawCircle(
                        color = dotColor,
                        radius = 2f,
                        center = Offset(x, y)
                    )
                    y += stepPx
                }
                x += stepPx
            }
        }

        // Transformed freeform board layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            items.forEach { item ->
                val p = liveMap[item.id] ?: return@forEach
                val xPx = with(density) { p.x.dp.toPx() }
                val yPx = with(density) { p.y.dp.toPx() }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                        .width(p.widthDp.dp)
                        .zIndex(p.zIndex.toFloat())
                        .pointerInput(item.id, zoom) {
                            detectDragGestures(
                                onDragStart = {
                                    maxZ += 1
                                    val cur = liveMap[item.id] ?: p
                                    liveMap[item.id] = cur.copy(zIndex = maxZ)
                                },
                                onDragEnd = { liveMap[item.id]?.let(onSavePlacement) },
                                onDragCancel = { liveMap[item.id]?.let(onSavePlacement) }
                            ) { change, dragAmount ->
                                change.consume()
                                val cur = liveMap[item.id] ?: p
                                val dxDp = with(density) { (dragAmount.x / zoom).toDp().value }
                                val dyDp = with(density) { (dragAmount.y / zoom).toDp().value }
                                liveMap[item.id] = cur.copy(
                                    x = (cur.x + dxDp).coerceIn(-200f, 1400f),
                                    y = (cur.y + dyDp).coerceIn(-100f, 1800f)
                                )
                            }
                        }
                ) {
                    IdeaCard(
                        item = item,
                        isPlaying = playingItemId == item.id,
                        onClick = { onOpenItem(item) },
                        onToggleCheck = { entryId -> onToggleCheck(item.id, entryId) },
                        onToggleAudio = { onToggleAudio(item) }
                    )

                    // Subtle bottom-right resize handle
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .size(22.dp)
                            .pointerInput(item.id, zoom) {
                                detectDragGestures(
                                    onDragEnd = { liveMap[item.id]?.let(onSavePlacement) },
                                    onDragCancel = { liveMap[item.id]?.let(onSavePlacement) }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val cur = liveMap[item.id] ?: p
                                    val dwDp = with(density) { (dragAmount.x / zoom).toDp().value }
                                    liveMap[item.id] = cur.copy(
                                        widthDp = (cur.widthDp + dwDp).coerceIn(120f, 320f)
                                    )
                                }
                            },
                        shape = CircleShape,
                        color = c.floatingBg,
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "缩放卡片",
                                tint = c.iconMuted,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Floating Zoom Pill (translucent Soft Agent UI surface)
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 16.dp),
            shape = RoundedCornerShape(999.dp),
            color = c.floatingBg,
            border = BorderStroke(1.dp, c.border),
            shadowElevation = if (c.isDark) 0.dp else 2.5.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.45f) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Remove, "缩小", tint = c.textPrimary, modifier = Modifier.size(17.dp))
                }
                Text(
                    text = "${(zoom * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.6f) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Add, "放大", tint = c.textPrimary, modifier = Modifier.size(17.dp))
                }
                IconButton(
                    onClick = {
                        zoom = 0.85f
                        panX = 0f
                        panY = 0f
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.CenterFocusWeak, "复位视图", tint = c.textPrimary, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
