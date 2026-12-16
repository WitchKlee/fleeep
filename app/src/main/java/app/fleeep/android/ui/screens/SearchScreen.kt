package app.fleeep.android.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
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
    onToggleAudio: (IdeaItem) -> Unit,
    isLoading: Boolean = false,
    resultsAreCurrent: Boolean = true,
    loadFailed: Boolean = false,
    onRetryLoad: (() -> Unit)? = null
) {
    val c = SoftTheme.colors
    val criteria = SearchCriteria(query, selectedType, selectedColorHex)
    val visibility = searchVisibility(isLoading, resultsAreCurrent, loadFailed, criteria.isFiltered, results.size)
    val waiting = visibility.phase == SearchPhase.WAITING
    val showResults = visibility.phase == SearchPhase.READY
    val allowSave = visibility.canSave
    val selectedSwatch = FleeepColors.FilterSwatches.firstOrNull { it.second.equals(selectedColorHex, ignoreCase = true) }
    var showColors by rememberSaveable { mutableStateOf(false) }
    var boardCriteria by remember { mutableStateOf<SearchCriteria?>(null) }
    var boardName by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(criteria, allowSave) {
        if (boardCriteria != criteria || !allowSave) boardCriteria = null
    }

    Column(Modifier.fillMaxSize().background(c.bgPrimary).statusBarsPadding().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                onClick = onBack,
                size = 48.dp,
                elevation = if (c.isDark) 0.dp else 1.dp
            )
            Surface(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(999.dp),
                color = c.bgSurface,
                border = BorderStroke(1.dp, c.borderStrong),
                shadowElevation = if (c.isDark) 0.dp else 1.5.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = if (query.isNotEmpty()) 0.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
                    BasicTextField(
                        value = query, onValueChange = onQueryChange, singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = "搜索笔记与素材" },
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (query.isEmpty()) {
                                    Text("关键词、域名或 #色值", color = c.textSecondary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                inner()
                            }
                        }
                    )
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "清除关键词", tint = c.textSecondary,
                                modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().selectableGroup()
        ) {
            item(key = "all") { CollectionPill("全部", selected = selectedType == null) { onSelectType(null) } }
            items(ItemType.entries, key = { it.name }) { type ->
                CollectionPill(type.label, selected = selectedType == type) {
                    onSelectType(if (selectedType == type) null else type)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val colorLabel = selectedSwatch?.first?.let { "颜色：${it}色" }
                ?: selectedColorHex?.let { "颜色：$it" } ?: "按颜色筛选"
            LibraryAction(
                text = colorLabel,
                onClick = { keyboard?.hide(); showColors = !showColors },
                modifier = Modifier.semantics { stateDescription = if (showColors) "颜色筛选已展开" else "颜色筛选已收起" }
            )
            if (criteria.isFiltered) {
                TextButton(onClick = onReset, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("重置筛选", color = c.textSecondary)
                }
            }
        }
        if (showColors) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(FleeepColors.FilterSwatches, key = { it.second }) { (name, hex) ->
                    val active = hex.equals(selectedColorHex, ignoreCase = true)
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape)
                            .selectable(selected = active, role = Role.RadioButton, onClick = { onSelectColor(hex) })
                            .semantics { contentDescription = "${name}色" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(36.dp)
                            .border(if (active) 2.dp else 1.dp, if (active) c.ink else c.borderStrong, CircleShape)
                            .padding(if (active) 4.dp else 2.dp)
                            .clip(CircleShape).background(ColorUtils.parseComposeColor(hex)))
                    }
                }
            }
        }

        if (showResults) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("共 ${results.size} 条结果", style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary, modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
                if (allowSave) TextButton(
                    onClick = {
                        keyboard?.hide()
                        boardName = query.trim().ifBlank { selectedType?.label ?: "配色合集" }
                        boardCriteria = criteria
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("存为看板", color = c.accentText) }
            }
        }

        when {
            waiting -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LibraryStatus("正在查找…", loading = true)
            }
            loadFailed -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LibraryStatus("暂时无法搜索", "笔记还没读取成功。", action = "重试", onAction = onRetryLoad)
            }
            results.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LibraryStatus(
                    if (criteria.isFiltered) "没有匹配的内容" else "还没有可搜索的内容",
                    if (criteria.isFiltered) "试试更短的关键词，或去掉颜色和类型筛选。" else "记下第一篇笔记之后，就可以在这里找到了。"
                )
            }
            else -> key(criteria) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(if (LocalDensity.current.fontScale > 1.3f) 260.dp else 160.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(results, key = { it.id }, contentType = { it.type }) { item ->
                        IdeaCard(
                            item = item, isPlaying = playingItemId == item.id, onClick = { onOpenItem(item) },
                            onToggleCheck = { entryId -> onToggleCheck(item.id, entryId) },
                            onToggleAudio = { onToggleAudio(item) }, showLibraryMetadata = true
                        )
                    }
                }
            }
        }
    }

    if (allowSave && boardCriteria == criteria) {
        AlertDialog(
            onDismissRequest = { boardCriteria = null },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("将筛选结果存为看板", color = c.textPrimary) },
            text = {
                OutlinedTextField(
                    value = boardName, onValueChange = { boardName = it },
                    label = { Text("看板名称") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (allowSave && boardCriteria == criteria) onSaveAsBoard(boardName.trim().ifBlank { "筛选合集" })
                    boardCriteria = null
                }) { Text("创建", color = c.accentText) }
            },
            dismissButton = { TextButton(onClick = { boardCriteria = null }) { Text("取消", color = c.textSecondary) } }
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
