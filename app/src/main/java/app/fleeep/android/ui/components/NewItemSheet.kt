package app.fleeep.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.fleeep.android.model.Board
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.theme.SoftTheme

private data class NewTypeTile(
    val type: ItemType,
    val label: String,
    val icon: ImageVector,
    val emphasized: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewItemSheet(
    boards: List<Board>,
    initialBoardId: String?,
    onDismiss: () -> Unit,
    onSelectType: (ItemType, String?) -> Unit
) {
    val c = SoftTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBoardId by remember(initialBoardId) { mutableStateOf(initialBoardId) }
    var boardMenuExpanded by remember { mutableStateOf(false) }

    val selectedBoardName = boards.firstOrNull { it.id == selectedBoardId }?.name ?: "不选看板"

    val row1 = listOf(
        NewTypeTile(ItemType.NOTE, "笔记", Icons.Rounded.Description),
        NewTypeTile(ItemType.LIST, "清单", Icons.Rounded.Checklist),
        NewTypeTile(ItemType.IMAGE, "图片", Icons.Rounded.Image),
        NewTypeTile(ItemType.LINK, "链接", Icons.Rounded.Link)
    )
    val row2 = listOf(
        NewTypeTile(ItemType.PALETTE, "色卡", Icons.Rounded.Palette),
        NewTypeTile(ItemType.QUOTE, "摘录", Icons.Rounded.FormatQuote),
        NewTypeTile(ItemType.VOICE, "语音", Icons.Rounded.Mic, emphasized = true),
        NewTypeTile(ItemType.SKETCH, "手绘", Icons.Rounded.Brush)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.bgSurface,
        contentColor = c.textPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = c.borderStrong) },
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "新建",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary
                )
                Box {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = c.bgSecondary,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.softClickable(
                            pressedScale = 0.96f,
                            shape = RoundedCornerShape(999.dp),
                            onClick = { boardMenuExpanded = true }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = c.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = selectedBoardName,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.textPrimary
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = c.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = boardMenuExpanded,
                        onDismissRequest = { boardMenuExpanded = false },
                        containerColor = c.bgSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("不选看板", color = c.textPrimary) },
                            onClick = {
                                selectedBoardId = null
                                boardMenuExpanded = false
                            }
                        )
                        boards.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.name, color = c.textPrimary) },
                                onClick = {
                                    selectedBoardId = b.id
                                    boardMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            TileRow(row1) { onSelectType(it, selectedBoardId) }
            Spacer(Modifier.height(18.dp))
            TileRow(row2) { onSelectType(it, selectedBoardId) }
        }
    }
}

@Composable
private fun TileRow(
    tiles: List<NewTypeTile>,
    onPick: (ItemType) -> Unit
) {
    val c = SoftTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        tiles.forEach { tile ->
            val bg: Color = if (tile.emphasized) c.tileVoiceBg else c.tileSurface
            val tint: Color = if (tile.emphasized) c.tileVoiceIcon else c.textPrimary
            val border = if (tile.emphasized) null else BorderStroke(1.dp, c.border)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .softClickable(
                        pressedScale = 0.94f,
                        shape = RoundedCornerShape(22.dp),
                        role = Role.Button
                    ) { onPick(tile.type) }
                    .padding(4.dp)
            ) {
                Surface(
                    modifier = Modifier.size(62.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = bg,
                    border = border,
                    shadowElevation = if (tile.emphasized) 2.dp else 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.label,
                            tint = tint,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tile.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary
                )
            }
        }
    }
}
