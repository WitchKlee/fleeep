package app.fleeep.android.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.util.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun rememberLocalBitmap(relativePath: String, maxDim: Int = 720): Bitmap? {
    val context = LocalContext.current
    // A stable lazy item may acquire a different media path. Do not paint its previous thumbnail.
    return key(context, relativePath, maxDim) {
        val bitmap by produceState<Bitmap?>(initialValue = null) {
            value = withContext(Dispatchers.IO) {
                if (relativePath.isBlank()) return@withContext null
                val file = File(context.filesDir, relativePath)
                if (!file.exists()) return@withContext null
                try {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                } catch (_: Exception) {
                    null
                }
            }
        }
        bitmap
    }
}

/**
 * Softens quote background tints in Dark mode while preserving gentle warmth in Light mode,
 * keeping Soft Agent UI contrast and serenity consistent across both themes.
 */
@Composable
fun resolveSoftQuoteSurface(bgHex: String): Pair<Color, Color> {
    val c = SoftTheme.colors
    val raw = ColorUtils.parseComposeColor(bgHex, Color(0xFFF3EAEB))
    return if (c.isDark) {
        val mutedDark = lerp(c.bgSurface, raw, 0.14f)
        mutedDark to c.textPrimary
    } else {
        val softenedLight = lerp(c.bgSurface, raw, 0.52f)
        softenedLight to c.textPrimary
    }
}

@Composable
fun IdeaCard(
    item: IdeaItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleCheck: (String) -> Unit,
    onToggleAudio: () -> Unit,
    modifier: Modifier = Modifier,
    showLibraryMetadata: Boolean = false
) {
    val c = SoftTheme.colors
    val cardShape = RoundedCornerShape(22.dp)
    val quoteColors = if (item.type == ItemType.QUOTE) {
        val bgHex = remember(item.extraJson) { item.quoteBgHex() }
        resolveSoftQuoteSurface(bgHex)
    } else null
    val bgColor = quoteColors?.first ?: c.bgSurface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .softClickable(pressedScale = 0.98f, shape = cardShape, role = Role.Button, onClick = onClick),
        shape = cardShape,
        color = bgColor,
        border = BorderStroke(1.dp, c.border),
        shadowElevation = if (c.isDark) 0.dp else 1.5.dp
    ) {
        Column {
            if (showLibraryMetadata) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.type.label, style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    if (item.pinned) Icon(Icons.Rounded.PushPin, contentDescription = "已置顶",
                        tint = c.accentText, modifier = Modifier.size(16.dp))
                }
            }
            when (item.type) {
                ItemType.NOTE -> NoteCardBody(item, showLibraryMetadata)
                ItemType.LIST -> ListCardBody(item, onToggleCheck, showLibraryMetadata)
                ItemType.IMAGE -> ImageCardBody(item)
                ItemType.LINK -> LinkCardBody(item)
                ItemType.PALETTE -> PaletteCardBody(item)
                ItemType.QUOTE -> QuoteCardBody(item, quoteColors!!.second)
                ItemType.VOICE -> VoiceCardBody(item, isPlaying, onToggleAudio)
                ItemType.SKETCH -> SketchCardBody(item)
            }
        }
    }
}

@Composable
private fun NoteCardBody(item: IdeaItem, libraryPreview: Boolean) {
    val c = SoftTheme.colors
    val displayTitle = item.title.ifBlank { if (libraryPreview && item.content.isBlank()) "未命名笔记" else "" }
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (libraryPreview) 6.dp else 16.dp, bottom = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (displayTitle.isNotBlank()) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (item.pinned && !libraryPreview) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "已置顶",
                    tint = c.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        if (item.content.isNotBlank()) {
            if (item.title.isNotBlank()) Spacer(Modifier.height(6.dp))
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ListCardBody(item: IdeaItem, onToggleCheck: (String) -> Unit, libraryPreview: Boolean) {
    val c = SoftTheme.colors
    val entries = remember(item.id, item.extraJson) { item.checklistEntries() }
    val checked = remember(entries) { entries.count { it.checked } }
    val reduced = SoftTheme.reducedMotion
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (libraryPreview) 6.dp else 16.dp, bottom = 16.dp)) {
        if (item.title.isNotBlank()) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
        }
        if (libraryPreview) {
            Text(
                text = if (entries.isEmpty()) "暂无清单项目" else "$checked / ${entries.size} 项完成",
                style = MaterialTheme.typography.labelMedium,
                color = c.textSecondary
            )
            if (entries.isNotEmpty()) Spacer(Modifier.height(4.dp))
        }
        entries.take(5).forEach { entry ->
            val iconTint by animateColorAsState(
                targetValue = if (entry.checked) c.ink else c.iconMuted,
                animationSpec = tween(if (reduced) 0 else SoftMotion.FastMs, easing = SoftStandardEasing),
                label = "check_tint"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (libraryPreview) Modifier.heightIn(min = 48.dp) else Modifier)
                    .softClickable(pressedScale = 0.98f, shape = RoundedCornerShape(10.dp), role = Role.Button) {
                        onToggleCheck(entry.id)
                    }
                    .padding(vertical = 3.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (entry.checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (entry.checked) "已完成" else "未完成",
                    tint = iconTint,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (entry.checked) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (entry.checked) c.textTertiary else c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (entries.size > 5) {
            Text(
                text = "+ 还有 ${entries.size - 5} 项",
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ImageCardBody(item: IdeaItem) {
    val c = SoftTheme.colors
    val mediaPath = remember(item.extraJson) { item.mediaPath() }
    val bitmap = rememberLocalBitmap(mediaPath, maxDim = 680)
    Column {
        if (bitmap != null) {
            val ratio = (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.65f, 1.55f)
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(c.bgSecondary),
                contentAlignment = Alignment.Center
            ) {
                Text("图片", style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
            }
        }
        if (item.title.isNotBlank() || item.dominantColors.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.title.ifBlank { "图片素材" },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.dominantColors.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp)) {
                        item.dominantColors.take(3).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(ColorUtils.parseComposeColor(hex))
                                    .border(0.5.dp, c.border, CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkCardBody(item: IdeaItem) {
    val c = SoftTheme.colors
    val (domain, url, mediaPath) = remember(item.extraJson) { Triple(item.linkDomain(), item.linkUrl(), item.mediaPath()) }
    val cover = rememberLocalBitmap(mediaPath, maxDim = 600)
    Column {
        if (cover != null) {
            Image(
                bitmap = cover.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
            )
        }
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = item.title.ifBlank { domain.ifBlank { url } },
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.content.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.bgSelected)
                        .border(0.75.dp, c.border, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (domain.isNotBlank()) {
                        Text(
                            text = domain.first().lowercase(),
                            color = c.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = c.textPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = domain.ifBlank { "网页链接" },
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
private fun PaletteCardBody(item: IdeaItem) {
    val c = SoftTheme.colors
    val colors = remember(item.extraJson) { item.paletteColors().ifEmpty { listOf("#ECEAE4", "#CDCFC6", "#66705F") } }
    Column {
        colors.forEach { hex ->
            val bg = ColorUtils.parseComposeColor(hex)
            val fg = ColorUtils.idealTextColorOn(hex)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(bg)
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = hex.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = fg
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.bgSurface)
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Text(
                text = item.title.ifBlank { "色卡" },
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuoteCardBody(item: IdeaItem, fg: Color) {
    Column(modifier = Modifier.padding(18.dp)) {
        Text(
            text = item.content.ifBlank { item.title },
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontSize = 15.5.sp,
            lineHeight = 23.sp,
            color = fg,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
        val author = remember(item.extraJson) { item.quoteAuthor() }
        if (author.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = author,
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VoiceCardBody(
    item: IdeaItem,
    isPlaying: Boolean,
    onToggleAudio: () -> Unit
) {
    val c = SoftTheme.colors
    val (samples, duration) = remember(item.extraJson) {
        val raw = item.audioWaveform().ifEmpty {
            listOf(0.25f, 0.55f, 0.4f, 0.85f, 0.65f, 0.35f, 0.75f, 0.5f, 0.9f, 0.45f, 0.6f, 0.3f)
        }
        val preview = if (raw.size <= 72) raw else List(72) { i -> raw[(i.toLong() * (raw.size - 1) / 71).toInt()] }
        preview to ColorUtils.formatDuration(item.audioDurationMs())
    }
    Column(modifier = Modifier.padding(16.dp)) {
        if (item.title.isNotBlank()) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .softClickable(pressedScale = 0.92f, shape = CircleShape, role = Role.Button, onClick = onToggleAudio)
                    .background(c.ink),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                    tint = c.onInk,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            WaveformBars(
                samples = samples,
                activeColor = if (isPlaying) c.accent else c.iconMuted.copy(alpha = 0.65f),
                animate = isPlaying,
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = duration,
                style = MaterialTheme.typography.labelSmall,
                color = c.textTertiary
            )
        }
        if (item.content.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SketchCardBody(item: IdeaItem) {
    val c = SoftTheme.colors
    val mediaPath = remember(item.extraJson) { item.mediaPath() }
    val bitmap = rememberLocalBitmap(mediaPath, maxDim = 640)
    Column {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(Color.White)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(c.bgSecondary),
                contentAlignment = Alignment.Center
            ) {
                Text("手绘草图", style = MaterialTheme.typography.labelMedium, color = c.textTertiary)
            }
        }
        if (item.title.isNotBlank()) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
fun WaveformBars(
    samples: List<Float>,
    activeColor: Color,
    modifier: Modifier = Modifier,
    animate: Boolean = false
) {
    val reduced = SoftTheme.reducedMotion
    val phase = if (animate && !reduced) {
        val transition = rememberInfiniteTransition(label = "wave_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        if (samples.isEmpty()) return@Canvas
        val count = samples.size
        val slotW = size.width / count
        val barW = (slotW * 0.46f).coerceAtLeast(2.2f)
        samples.forEachIndexed { idx, amp ->
            val mod = if (animate && !reduced) {
                0.76f + 0.24f * sin(phase + idx * 0.65f)
            } else {
                1f
            }
            val h = (size.height * (amp * mod).coerceIn(0.14f, 1f)).coerceAtLeast(4f)
            val x = idx * slotW + (slotW - barW) / 2f
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
