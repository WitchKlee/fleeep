package app.fleeep.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fleeep.android.model.Board
import app.fleeep.android.model.BoardViewMode
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.components.rememberLocalBitmap
import app.fleeep.android.ui.components.resolveSoftQuoteSurface
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.util.ColorUtils

@Composable
fun BoardsScreen(
    boards: List<Board>,
    allItems: List<IdeaItem>,
    onOpenBoard: (Board) -> Unit,
    onCreateBoard: (String, String) -> Unit
) {
    val c = SoftTheme.colors
    var showCreateDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgPrimary)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "看板",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary
                )
                Text(
                    text = "${boards.size} 个灵感合集",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textTertiary
                )
            }
            Surface(
                modifier = Modifier.softClickable(
                    pressedScale = 0.95f,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    nameInput = ""
                    descInput = ""
                    showCreateDialog = true
                },
                shape = RoundedCornerShape(999.dp),
                color = c.ink,
                shadowElevation = if (c.isDark) 0.dp else 1.5.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = c.onInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "新建看板",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                        color = c.onInk
                    )
                }
            }
        }

        if (boards.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = c.iconMuted,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "还没有看板",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "把零散的素材整理成网格或自由情绪板",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textTertiary
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(boards, key = { it.id }) { board ->
                    val boardItems = allItems.filter { board.id in it.boardIds }
                    BoardPreviewCard(
                        board = board,
                        items = boardItems,
                        onClick = { onOpenBoard(board) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("新建看板", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("看板名称") },
                        placeholder = { Text("例如：秋季海报参考") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it },
                        label = { Text("简介（可选）") },
                        maxLines = 2,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nameInput.isNotBlank()) {
                        onCreateBoard(nameInput.trim(), descInput.trim())
                        showCreateDialog = false
                    }
                }) { Text("创建", color = c.accentText) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("取消", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun BoardPreviewCard(
    board: Board,
    items: List<IdeaItem>,
    onClick: () -> Unit
) {
    val c = SoftTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .softClickable(pressedScale = 0.975f, shape = shape, onClick = onClick),
        shape = shape,
        color = c.bgSurface,
        border = BorderStroke(1.dp, c.border),
        shadowElevation = if (c.isDark) 0.dp else 1.5.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .background(c.bgSecondary)
                    .padding(6.dp)
            ) {
                if (items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "空看板",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textTertiary
                        )
                    }
                } else {
                    val slots = items.take(4)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            CollageTile(slots.getOrNull(0), Modifier.weight(1f).fillMaxHeight())
                            CollageTile(slots.getOrNull(1), Modifier.weight(1f).fillMaxHeight())
                        }
                        if (slots.size > 2) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                CollageTile(slots.getOrNull(2), Modifier.weight(1f).fillMaxHeight())
                                CollageTile(slots.getOrNull(3), Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = board.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${items.size} 条素材 · ${if (board.viewMode == BoardViewMode.CANVAS) "自由画布" else "网格"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CollageTile(item: IdeaItem?, modifier: Modifier) {
    val c = SoftTheme.colors
    val shape = RoundedCornerShape(12.dp)
    if (item == null) {
        Box(modifier = modifier.clip(shape).background(c.bgSelected))
        return
    }
    when (item.type) {
        ItemType.IMAGE, ItemType.SKETCH -> {
            val bmp = rememberLocalBitmap(item.mediaPath(), maxDim = 260)
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier.clip(shape)
                )
            } else {
                Box(modifier = modifier.clip(shape).background(c.bgSelected))
            }
        }
        ItemType.PALETTE -> {
            val cols = item.paletteColors().take(4).ifEmpty { listOf("#CDCFC6") }
            Column(modifier = modifier.clip(shape)) {
                cols.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(ColorUtils.parseComposeColor(hex))
                    )
                }
            }
        }
        ItemType.QUOTE -> {
            val (qBg, qFg) = resolveSoftQuoteSurface(item.quoteBgHex())
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(qBg)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.content.take(18),
                    style = MaterialTheme.typography.labelSmall,
                    color = qFg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        else -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(c.bgSurface)
                    .padding(7.dp),
                contentAlignment = Alignment.TopStart
            ) {
                Text(
                    text = item.title.ifBlank { item.content.ifBlank { item.type.label } },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
