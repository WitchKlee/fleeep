package app.fleeep.android.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.fleeep.android.ui.components.SoftGroupedCard
import app.fleeep.android.ui.components.SoftHairlineDivider
import app.fleeep.android.ui.components.SoftMotion
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    itemCount: Int,
    boardCount: Int,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val c = SoftTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.bgPrimary,
        contentColor = c.textPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = c.borderStrong) },
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Fleeep 灵感库",
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "本机存储 · $itemCount 条记录 · $boardCount 个看板",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(20.dp))

            // Grouped Appearance Container (Soft Agent UI 28dp rounded group)
            Text(
                text = "外观",
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
            )
            SoftGroupedCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Contrast,
                            contentDescription = null,
                            tint = c.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "主题模式",
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.textPrimary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.bgSecondary)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = mode == themeMode
                            val bg by animateColorAsState(
                                targetValue = if (selected) c.bgSurface else Color.Transparent,
                                animationSpec = tween(SoftMotion.NormalMs, easing = SoftStandardEasing),
                                label = "theme_pill_bg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) c.textPrimary else c.textSecondary,
                                animationSpec = tween(SoftMotion.NormalMs, easing = SoftStandardEasing),
                                label = "theme_pill_fg"
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .softClickable(
                                        pressedScale = 0.96f,
                                        shape = RoundedCornerShape(999.dp)
                                    ) { onSelectThemeMode(mode) },
                                shape = RoundedCornerShape(999.dp),
                                color = bg,
                                border = if (selected) BorderStroke(0.75.dp, c.border) else null,
                                shadowElevation = if (selected && !c.isDark) 1.dp else 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Grouped Data & Backup Container with internal hairline divider
            Text(
                text = "数据与备份",
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
            )
            SoftGroupedCard {
                SoftSettingsRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "导出资料备份（JSON）",
                    subtitle = "包含笔记、清单、看板和画布排版，不含图片和录音文件",
                    onClick = onExportBackup
                )
                SoftHairlineDivider(modifier = Modifier.padding(start = 52.dp))
                SoftSettingsRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "合并 JSON 备份",
                    subtitle = "保留本机原有记录；附件若不在本机，不能从 JSON 找回",
                    onClick = onImportBackup
                )
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = c.bgSecondary,
                border = BorderStroke(0.75.dp, c.border)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudOff, null, tint = c.textSecondary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "无需注册。笔记保存在本机，导出的文件交给你选定的存储位置。",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.IosShare, null, tint = c.textSecondary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "支持从浏览器、微信、相册直接点「分享 → Fleeep」快速收藏。",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SoftSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = SoftTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softClickable(pressedScale = 0.99f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.textPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = c.iconMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
