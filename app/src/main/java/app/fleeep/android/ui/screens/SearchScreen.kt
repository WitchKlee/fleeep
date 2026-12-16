package app.fleeep.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.components.IdeaCard
import app.fleeep.android.ui.components.SoftCircleButton
import app.fleeep.android.ui.components.SoftMotion
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.FleeepColors
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.util.ColorUtils

@Composable
fun SearchScreen(
    query: String,
    selectedType: ItemType?,
    selectedColorHex: String?,
    results: List<IdeaItem>,
    playingItemId: String?,
    onQueryChange: (String) -> Unit,
    onSelectType: (ItemType?) -> Unit,
    onSelectColor: (String) -> Unit,
    onReset: () -> Unit,
    onSaveAsBoard: (String) -> Unit,
    onBack: () -> Unit,
    onOpenItem: (IdeaItem) -> Unit,
    onToggleCheck: (String, String) -> Unit,
    onToggleAudio: (IdeaItem) -> Unit
) {
    val c = SoftTheme.colors
    val reduced = SoftTheme.reducedMotion
    var showSaveBoardDialog by remember { mutableStateOf(false) }
    var newBoardName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgPrimary)
            .statusBarsPadding()
    ) {
        // Top search bar (Soft Agent UI matte floating surfaces)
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
            Spacer(Modifier.width(10.dp))
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(999.dp),
                color = c.bgSurface,
                border = BorderStroke(1.dp, c.borderStrong),
                shadowElevation = if (c.isDark) 0.dp else 1.5.dp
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
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "搜索关键词、域名或 #色值…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = c.textTertiary
                                )
                            }
                            inner()
                        }
                    )
                    AnimatedVisibility(
                        visible = query.isNotEmpty(),
                        enter = fadeIn(tween(if (reduced) 0 else SoftMotion.FastMs)),
                        exit = fadeOut(tween(if (reduced) 0 else SoftMotion.FastMs))
                    ) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "清除",
                                tint = c.iconMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Type filter pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterPill(
                    label = "全部",
                    selected = selectedType == null,
                    onClick = { onSelectType(null) }
                )
            }
            items(ItemType.entries) { type ->
                FilterPill(
                    label = type.label,
                    selected = selectedType == type,
                    onClick = { onSelectType(if (selectedType == type) null else type) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 11-color filter swatches row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(FleeepColors.FilterSwatches) { (name, hex) ->
                val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                val col = ColorUtils.parseComposeColor(hex)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .softClickable(pressedScale = 0.90f, shape = CircleShape) { onSelectColor(hex) }
                        .then(
                            if (isSelected) Modifier.border(2.2.dp, c.ink, CircleShape)
                            else Modifier.border(0.75.dp, c.border, CircleShape)
                        )
                        .padding(if (isSelected) 3.dp else 0.dp)
                        .clip(CircleShape)
                        .background(col)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Result count + Save as board + Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "共 ${results.size} 条结果",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textTertiary,
                modifier = Modifier.weight(1f)
            )
            if (results.isNotEmpty() && (query.isNotBlank() || selectedType != null || selectedColorHex != null)) {
                Text(
                    text = "存为看板",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = c.accentText,
                    modifier = Modifier
                        .softClickable(pressedScale = 0.95f, shape = RoundedCornerShape(10.dp)) {
                            newBoardName = query.ifBlank {
                                selectedType?.label ?: "配色合集"
                            }
                            showSaveBoardDialog = true
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            if (query.isNotBlank() || selectedType != null || selectedColorHex != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "重置",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = c.textPrimary,
                    modifier = Modifier
                        .softClickable(pressedScale = 0.95f, shape = RoundedCornerShape(10.dp), onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (results.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "没有找到匹配的灵感素材",
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.textTertiary
                )
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                items(results, key = { it.id }) { item ->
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

    if (showSaveBoardDialog) {
        AlertDialog(
            onDismissRequest = { showSaveBoardDialog = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("将筛选结果存为看板", color = c.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newBoardName,
                    onValueChange = { newBoardName = it },
                    label = { Text("看板名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveAsBoard(newBoardName.ifBlank { "筛选合集" })
                    showSaveBoardDialog = false
                }) { Text("创建", color = c.accentText) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveBoardDialog = false }) { Text("取消", color = c.textSecondary) }
            }
        )
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    count: Int? = null,
    onClick: () -> Unit
) {
    val c = SoftTheme.colors
    val reduced = SoftTheme.reducedMotion
    val dur = if (reduced) 0 else SoftMotion.NormalMs

    val bg by animateColorAsState(
        targetValue = if (selected) c.ink else c.bgSurface,
        animationSpec = tween(dur, easing = SoftStandardEasing),
        label = "pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.onInk else c.textPrimary,
        animationSpec = tween(dur, easing = SoftStandardEasing),
        label = "pill_fg"
    )

    Surface(
        modifier = Modifier.softClickable(
            pressedScale = 0.95f,
            shape = RoundedCornerShape(999.dp),
            onClick = onClick
        ),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, c.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                color = fg
            )
            if (count != null) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) c.onInk.copy(alpha = 0.72f) else c.textTertiary
                )
            }
        }
    }
}
