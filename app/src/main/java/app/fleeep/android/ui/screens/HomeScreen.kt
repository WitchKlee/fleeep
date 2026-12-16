package app.fleeep.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
    onToggleAudio: (IdeaItem) -> Unit
) {
    val c = SoftTheme.colors
    val reduced = SoftTheme.reducedMotion
    val animMs = if (reduced) 0 else SoftMotion.NormalMs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgPrimary)
            .statusBarsPadding()
    ) {
        // Top pill search bar + matte circular settings button (layout preserved, Soft Agent UI restyled)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .softClickable(
                        pressedScale = 0.99f,
                        shape = RoundedCornerShape(999.dp),
                        onClick = onOpenSearch
                    ),
                shape = RoundedCornerShape(999.dp),
                color = c.bgSurface,
                border = BorderStroke(1.dp, c.border),
                shadowElevation = if (c.isDark) 0.dp else 1.5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "搜索",
                        tint = c.iconMuted,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "搜索",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.textTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleLayout, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (isTwoColumn) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewModule,
                            contentDescription = "切换布局",
                            tint = c.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onCycleSort, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "排序",
                            tint = c.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            SoftCircleButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "设置与备份",
                onClick = onOpenSettings,
                size = 48.dp,
                iconSize = 21.dp,
                containerColor = c.bgSurface,
                iconTint = c.textPrimary,
                borderColor = c.border,
                elevation = if (c.isDark) 0.dp else 1.5.dp
            )
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "每一个灵感，都触手可及",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "点击右下角 + 按钮，随时记下笔记、图片或色卡",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textTertiary
                    )
                }
            }
        } else {
            AnimatedContent(
                targetState = isTwoColumn,
                transitionSpec = {
                    fadeIn(tween(animMs, easing = SoftStandardEasing)) togetherWith
                        fadeOut(tween(animMs / 2, easing = SoftStandardEasing))
                },
                label = "home_layout_switch",
                modifier = Modifier.fillMaxSize()
            ) { twoCol ->
                if (twoCol) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(span = StaggeredGridItemSpan.FullLine, key = "memory_banner_slot") {
                            AnimatedVisibility(
                                visible = memoryItem != null,
                                enter = fadeIn(tween(animMs)) + expandVertically(tween(animMs)),
                                exit = fadeOut(tween(animMs)) + shrinkVertically(tween(animMs))
                            ) {
                                memoryItem?.let { mem ->
                                    MemoryBanner(
                                        item = mem,
                                        onClick = { onOpenItem(mem) },
                                        onShuffle = onShuffleMemory,
                                        onDismiss = onDismissMemory
                                    )
                                }
                            }
                        }
                        items(items, key = { it.id }) { item ->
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
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "memory_banner_slot") {
                            AnimatedVisibility(
                                visible = memoryItem != null,
                                enter = fadeIn(tween(animMs)) + expandVertically(tween(animMs)),
                                exit = fadeOut(tween(animMs)) + shrinkVertically(tween(animMs))
                            ) {
                                memoryItem?.let { mem ->
                                    MemoryBanner(
                                        item = mem,
                                        onClick = { onOpenItem(mem) },
                                        onShuffle = onShuffleMemory,
                                        onDismiss = onDismissMemory
                                    )
                                }
                            }
                        }
                        items(items, key = { it.id }) { item ->
                            IdeaCard(
                                item = item,
                                isPlaying = playingItemId == item.id,
                                onClick = { onOpenItem(item) },
                                onToggleCheck = { entryId -> onToggleCheck(item.id, entryId) },
                                onToggleAudio = { onToggleAudio(item) }
                            )
                        }
                    }
                }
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
            IconButton(onClick = onShuffle, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "换一条回忆",
                    tint = c.iconMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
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
