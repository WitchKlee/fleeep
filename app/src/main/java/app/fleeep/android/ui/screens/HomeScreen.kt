package app.fleeep.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.components.IdeaCard
import app.fleeep.android.ui.components.SoftCircleButton
import app.fleeep.android.ui.components.SoftMotion
import app.fleeep.android.ui.components.rememberLocalBitmap
import app.fleeep.android.ui.components.resolveSoftQuoteSurface
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.util.ColorUtils

@Composable
fun HomeScreen(
    items: List<IdeaItem>,
    memoryItem: IdeaItem?,
    isTwoColumn: Boolean,
    playingItemId: String?,
    onOpenSearch: () -> Unit,
    onToggleLayout: () -> Unit,
    onCycleSort: () -> Unit,
    onOpenSettings: () -> Unit,
    onShuffleMemory: () -> Unit,
    onDismissMemory: () -> Unit,
    onOpenItem: (IdeaItem) -> Unit,
    onToggleCheck: (String, String) -> Unit,
    onToggleAudio: (IdeaItem) -> Unit,
    onNewNote: (() -> Unit)? = null,
    sortLabel: String? = null,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    onRetryLoad: (() -> Unit)? = null
) {
    val c = SoftTheme.colors
    val animMs = if (SoftTheme.reducedMotion) 0 else SoftMotion.NormalMs
    var sectionName by rememberSaveable { mutableStateOf(HomeCollection.ALL.name) }
    val section = HomeCollection.entries.firstOrNull { it.name == sectionName } ?: HomeCollection.ALL
    val shown = remember(items, section) { filterHomeItems(items, section) }
    val memory = memoryItem.takeIf { section == HomeCollection.ALL }

    Column(
        modifier = Modifier.fillMaxSize().background(c.bgPrimary).statusBarsPadding()
    ) {
        HomeToolbar(isTwoColumn, sortLabel, onOpenSearch, onToggleLayout, onCycleSort, onOpenSettings)

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("笔记库", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary,
                    modifier = Modifier.semantics { heading() })
                val subtitle = when {
                    isLoading -> "正在读取"
                    loadFailed -> "读取失败"
                    section == HomeCollection.ALL -> "${items.size} 项"
                    else -> "${shown.size} 项 · ${section.label}"
                }
                val visibleSort = sortLabel?.takeIf { !isLoading && !loadFailed && it.isNotBlank() }
                Text(if (visibleSort == null) subtitle else "$subtitle · $visibleSort",
                    style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
            }
            if (onNewNote != null) LibraryAction(
                "新建笔记", onNewNote, prominent = true, enabled = !isLoading && !loadFailed
            )
        }

        if (!loadFailed && !isLoading && items.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().selectableGroup()
            ) {
                items(HomeCollection.entries, key = { it.name }) { filter ->
                    CollectionPill(filter.label, selected = section == filter) { sectionName = filter.name }
                }
            }
        }

        when {
            isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LibraryStatus("正在读取笔记…", loading = true)
            }
            loadFailed -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LibraryStatus("笔记暂时无法读取", "请重试。现有记录不会被清空。",
                    action = "重试", onAction = onRetryLoad)
            }
            shown.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    items.isEmpty() -> LibraryStatus("从第一篇笔记开始", "也可以用底部的加号随时添加其他素材。")
                    else -> LibraryStatus("暂无${section.label}", "换个筛选继续浏览。",
                        action = "查看全部", onAction = { sectionName = HomeCollection.ALL.name })
                }
            }
            else -> key(section) {
                val listState = rememberLazyListState()
                val gridState = rememberLazyStaggeredGridState()
                val padding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp)
                val card: @Composable (IdeaItem) -> Unit = { item ->
                    IdeaCard(
                        item = item, isPlaying = playingItemId == item.id,
                        onClick = { onOpenItem(item) }, onToggleCheck = { entryId -> onToggleCheck(item.id, entryId) },
                        onToggleAudio = { onToggleAudio(item) }, showLibraryMetadata = true
                    )
                }
                val banner: @Composable (IdeaItem) -> Unit = { item ->
                    MemoryBanner(item, onClick = { onOpenItem(item) }, onShuffle = onShuffleMemory, onDismiss = onDismissMemory)
                }
                AnimatedContent(
                    targetState = isTwoColumn,
                    transitionSpec = {
                        fadeIn(tween(animMs, easing = SoftStandardEasing)) togetherWith
                            fadeOut(tween(animMs / 2, easing = SoftStandardEasing))
                    },
                    label = "home_layout_switch",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { twoCol ->
                    if (twoCol) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            state = gridState,
                            contentPadding = padding,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalItemSpacing = 12.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (memory != null) item(span = StaggeredGridItemSpan.FullLine, key = "library:memory") { banner(memory) }
                            items(shown, key = { "library:item:" + it.id }, contentType = { it.type }) { card(it) }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = padding,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (memory != null) item(key = "library:memory") { banner(memory) }
                            items(shown, key = { "library:item:" + it.id }, contentType = { it.type }) { card(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeToolbar(
    twoColumn: Boolean,
    sortLabel: String?,
    onOpenSearch: () -> Unit,
    onToggleLayout: () -> Unit,
    onCycleSort: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = SoftTheme.colors
    val shadow = if (c.isDark) 0.dp else 1.dp
    val search: @Composable (Modifier) -> Unit = { modifier ->
        val pill = RoundedCornerShape(999.dp)
        Surface(
            modifier = modifier.heightIn(min = 48.dp)
                .softClickable(pressedScale = 0.99f, shape = pill, role = Role.Button, onClick = onOpenSearch),
            shape = pill, color = c.bgSurface, border = BorderStroke(1.dp, c.border), shadowElevation = shadow
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp), tint = c.textSecondary)
                Text("搜索笔记", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val actions: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SoftCircleButton(
                icon = if (twoColumn) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewModule,
                contentDescription = if (twoColumn) "切换为列表" else "切换为双列",
                size = 48.dp, iconSize = 20.dp, onClick = onToggleLayout, elevation = shadow
            )
            SoftCircleButton(
                icon = Icons.Rounded.SwapVert,
                contentDescription = if (sortLabel.isNullOrBlank()) "切换排序" else "当前：$sortLabel，点击切换排序",
                size = 48.dp, iconSize = 20.dp, onClick = onCycleSort, elevation = shadow
            )
            SoftCircleButton(
                icon = Icons.Rounded.Tune, contentDescription = "设置与备份",
                size = 48.dp, iconSize = 20.dp, onClick = onOpenSettings, elevation = shadow
            )
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (maxWidth < 315.dp || LocalDensity.current.fontScale >= 1.4f) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                search(Modifier.fillMaxWidth())
                actions()
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                search(Modifier.weight(1f))
                actions()
            }
        }
    }
}

@Composable
private fun MemoryBanner(
    item: IdeaItem,
    onClick: () -> Unit,
    onShuffle: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = SoftTheme.colors
    val thumb = rememberLocalBitmap(item.mediaPath(), maxDim = 200)
    val quoteTint = if (item.type == ItemType.QUOTE) resolveSoftQuoteSurface(item.quoteBgHex()).first else null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .softClickable(pressedScale = 0.985f, shape = RoundedCornerShape(22.dp), onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = c.bgSurface,
        border = BorderStroke(1.dp, c.border),
        shadowElevation = if (c.isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when (item.type) {
                            ItemType.PALETTE -> ColorUtils.parseComposeColor(
                                item.paletteColors().firstOrNull() ?: "#CDCFC6"
                            )
                            ItemType.QUOTE -> quoteTint ?: c.bgSecondary
                            else -> c.bgSecondary
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = item.type.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textPrimary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = c.iconMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "回忆 · ${ColorUtils.formatRelativeTime(item.createdAt)}收藏",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textTertiary
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.title.ifBlank { item.content.ifBlank { item.type.label } },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onShuffle, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "换一条回忆",
                    tint = c.iconMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭回忆",
                    tint = c.iconMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
