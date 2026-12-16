package app.fleeep.android.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.fleeep.android.data.MediaHelper
import app.fleeep.android.model.Board
import app.fleeep.android.model.ChecklistEntry
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.model.SketchPoint
import app.fleeep.android.model.SketchStroke
import app.fleeep.android.ui.components.SoftCircleButton
import app.fleeep.android.ui.components.WaveformBars
import app.fleeep.android.ui.components.rememberLocalBitmap
import app.fleeep.android.ui.components.resolveSoftQuoteSurface
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.FleeepColors
import app.fleeep.android.ui.theme.SoftTheme
import app.fleeep.android.util.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemEditorScreen(
    initialItem: IdeaItem,
    isExisting: Boolean,
    boards: List<Board>,
    mediaHelper: MediaHelper,
    playingItemId: String?,
    onBack: () -> Unit,
    onSave: (IdeaItem) -> Unit,
    onDelete: (String) -> Unit,
    onExtractPalette: (IdeaItem) -> Unit,
    onExportPalette: (String, List<String>, Boolean) -> Unit,
    onToggleAudio: (IdeaItem) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = SoftTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(initialItem.id) { mutableStateOf(initialItem.title) }
    var content by remember(initialItem.id) { mutableStateOf(initialItem.content) }
    var pinned by remember(initialItem.id) { mutableStateOf(initialItem.pinned) }
    val selectedBoardIds = remember(initialItem.id) {
        mutableStateListOf<String>().apply { addAll(initialItem.boardIds) }
    }

    val checklist = remember(initialItem.id) {
        mutableStateListOf<ChecklistEntry>().apply {
            val loaded = initialItem.checklistEntries()
            if (loaded.isEmpty() && initialItem.type == ItemType.LIST) {
                add(ChecklistEntry(text = ""))
            } else {
                addAll(loaded)
            }
        }
    }
    var linkUrl by remember(initialItem.id) { mutableStateOf(initialItem.linkUrl()) }
    var quoteAuthor by remember(initialItem.id) { mutableStateOf(initialItem.quoteAuthor()) }
    var quoteBgHex by remember(initialItem.id) { mutableStateOf(initialItem.quoteBgHex()) }

    val paletteColors = remember(initialItem.id) {
        mutableStateListOf<String>().apply {
            val loaded = initialItem.paletteColors()
            if (loaded.isEmpty() && initialItem.type == ItemType.PALETTE) {
                addAll(listOf("#ECEAE4", "#CDCFC6", "#A3AB9C", "#66705F", "#2F3530"))
            } else {
                addAll(loaded)
            }
        }
    }

    var mediaPath by remember(initialItem.id) { mutableStateOf(initialItem.mediaPath()) }
    var dominantColors by remember(initialItem.id) { mutableStateOf(initialItem.dominantColors) }

    var audioDurationMs by remember(initialItem.id) { mutableLongStateOf(initialItem.audioDurationMs()) }
    val waveform = remember(initialItem.id) {
        mutableStateListOf<Float>().apply { addAll(initialItem.audioWaveform()) }
    }
    var isRecording by remember { mutableStateOf(false) }
    var recorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingStartMs by remember { mutableLongStateOf(0L) }
    var pendingAudioRelPath by remember { mutableStateOf("") }

    val sketchStrokes = remember(initialItem.id) {
        mutableStateListOf<SketchStroke>().apply { addAll(initialItem.sketchStrokes()) }
    }
    val redoStack = remember(initialItem.id) { mutableStateListOf<SketchStroke>() }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            try { recorderRef?.stop() } catch (_: Exception) {}
            try { recorderRef?.release() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            audioDurationMs = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
            val amp = try {
                val maxAmp = recorderRef?.maxAmplitude ?: 0
                (maxAmp / 18000f).coerceIn(0.12f, 1f)
            } catch (_: Exception) {
                0.2f
            }
            waveform.add(amp)
            if (waveform.size > 40) waveform.removeAt(0)
            delay(140L)
        }
    }

    fun startRecording() {
        try {
            val (relPath, file) = mediaHelper.newAudioFile()
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorderRef = rec
            pendingAudioRelPath = relPath
            recordingStartMs = System.currentTimeMillis()
            waveform.clear()
            audioDurationMs = 0L
            isRecording = true
        } catch (_: Exception) {
            onShowMessage("启动录音失败，请检查麦克风权限")
        }
    }

    fun stopRecording() {
        try { recorderRef?.stop() } catch (_: Exception) {}
        try { recorderRef?.release() } catch (_: Exception) {}
        recorderRef = null
        isRecording = false
        if (pendingAudioRelPath.isNotBlank()) {
            mediaPath = pendingAudioRelPath
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording() else onShowMessage("需要麦克风权限才能录制语音")
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = withContext(Dispatchers.IO) { mediaHelper.importImageFromUri(uri) }
            if (res == null) {
                onShowMessage("无法读取所选图片")
                return@launch
            }
            if (initialItem.type == ItemType.PALETTE) {
                paletteColors.clear()
                paletteColors.addAll(res.second)
                onShowMessage("已从图片提取 ${res.second.size} 个主色")
            } else {
                mediaPath = res.first
                dominantColors = res.second
            }
        }
    }

    fun buildItemAndSave() {
        if (isRecording) stopRecording()
        scope.launch {
            var finalMediaPath = mediaPath
            var finalColors = dominantColors

            if (initialItem.type == ItemType.SKETCH && sketchStrokes.isNotEmpty()) {
                val rendered = withContext(Dispatchers.IO) {
                    mediaHelper.renderAndSaveSketch(sketchStrokes.toList())
                }
                finalMediaPath = rendered.first
                finalColors = rendered.second
            }

            val extra = when (initialItem.type) {
                ItemType.NOTE -> "{}"
                ItemType.LIST -> IdeaItem.encodeChecklist(checklist.filter { it.text.isNotBlank() })
                ItemType.IMAGE -> IdeaItem.encodeMedia(finalMediaPath)
                ItemType.LINK -> IdeaItem.encodeLink(linkUrl, mediaPath = finalMediaPath)
                ItemType.PALETTE -> IdeaItem.encodePalette(paletteColors.toList())
                ItemType.QUOTE -> IdeaItem.encodeQuote(quoteAuthor, quoteBgHex)
                ItemType.VOICE -> IdeaItem.encodeMedia(
                    mediaPath = finalMediaPath,
                    durationMs = audioDurationMs,
                    waveform = waveform.toList()
                )
                ItemType.SKETCH -> IdeaItem.encodeSketch(finalMediaPath, sketchStrokes.toList())
            }

            val item = initialItem.copy(
                title = title.trim(),
                content = content.trim(),
                extraJson = extra,
                dominantColors = when (initialItem.type) {
                    ItemType.PALETTE -> paletteColors.toList()
                    ItemType.QUOTE -> listOf(quoteBgHex)
                    else -> finalColors
                },
                pinned = pinned,
                boardIds = selectedBoardIds.toList(),
                updatedAt = System.currentTimeMillis()
            )
            onSave(item)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Soft Agent UI top bar: floating circular buttons + subtle save pill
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
                size = 44.dp,
                elevation = if (c.isDark) 0.dp else 1.dp
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = initialItem.type.label,
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { pinned = !pinned }) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "置顶",
                    tint = if (pinned) c.accent else c.iconMuted
                )
            }
            if (isExisting) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除",
                        tint = c.iconMuted
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Surface(
                modifier = Modifier.softClickable(
                    pressedScale = 0.95f,
                    shape = RoundedCornerShape(999.dp)
                ) { buildItemAndSave() },
                shape = RoundedCornerShape(999.dp),
                color = c.ink
            ) {
                Text(
                    text = "保存",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = c.onInk,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 32.dp)
        ) {
            when (initialItem.type) {
                ItemType.NOTE -> {
                    TitleField(title, { title = it }, "标题")
                    Spacer(Modifier.height(10.dp))
                    BodyField(content, { content = it }, "随时记下你的灵感、草稿或想法…", minLines = 10)
                }

                ItemType.LIST -> {
                    TitleField(title, { title = it }, "清单标题")
                    Spacer(Modifier.height(12.dp))
                    checklist.forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { checklist[idx] = entry.copy(checked = !entry.checked) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (entry.checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (entry.checked) "已完成" else "未完成",
                                    tint = if (entry.checked) c.ink else c.iconMuted
                                )
                            }
                            BasicTextField(
                                value = entry.text,
                                onValueChange = { checklist[idx] = entry.copy(text = it) },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (entry.checked) c.textTertiary else c.textPrimary,
                                    textDecoration = if (entry.checked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                cursorBrush = SolidColor(c.accent),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (entry.text.isEmpty()) {
                                        Text("待办事项…", color = c.textTertiary)
                                    }
                                    inner()
                                }
                            )
                            IconButton(
                                onClick = { if (checklist.size > 1) checklist.removeAt(idx) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, "移除", tint = c.iconMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.softClickable(
                            pressedScale = 0.96f,
                            shape = RoundedCornerShape(999.dp)
                        ) { checklist.add(ChecklistEntry(text = "")) },
                        shape = RoundedCornerShape(999.dp),
                        color = c.bgSurface,
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = c.textPrimary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("添加一项", style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
                        }
                    }
                }

                ItemType.IMAGE -> {
                    val bmp = rememberLocalBitmap(mediaPath, maxDim = 1200)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.dp, c.border, RoundedCornerShape(22.dp))
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .softClickable(pressedScale = 0.98f, shape = RoundedCornerShape(22.dp)) {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            shape = RoundedCornerShape(22.dp),
                            color = c.bgSurface,
                            border = BorderStroke(1.dp, c.border)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Image, null, tint = c.iconMuted, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("点击从相册选择图片", color = c.textSecondary)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.softClickable(
                                pressedScale = 0.96f,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = c.bgSurface,
                            border = BorderStroke(1.dp, c.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Image, null, tint = c.textPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (bmp == null) "选择图片" else "更换图片",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textPrimary
                                )
                            }
                        }

                        if (mediaPath.isNotBlank()) {
                            Surface(
                                modifier = Modifier.softClickable(
                                    pressedScale = 0.96f,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    val currentSnapshot = initialItem.copy(
                                        title = title,
                                        extraJson = IdeaItem.encodeMedia(mediaPath),
                                        dominantColors = dominantColors,
                                        boardIds = selectedBoardIds.toList()
                                    )
                                    onExtractPalette(currentSnapshot)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = c.accentSoftBg,
                                border = BorderStroke(1.dp, c.accent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = c.accentText, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("提取为色卡", style = MaterialTheme.typography.labelMedium, color = c.accentText)
                                }
                            }
                        }
                    }

                    if (dominantColors.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            dominantColors.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .softClickable(pressedScale = 0.9f, shape = CircleShape) {
                                            copyToClipboard(context, hex, onShowMessage)
                                        }
                                        .background(ColorUtils.parseComposeColor(hex))
                                        .border(1.dp, c.border, CircleShape)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    TitleField(title, { title = it }, "图片标题")
                    Spacer(Modifier.height(8.dp))
                    BodyField(content, { content = it }, "添加备注或灵感说明…", minLines = 3)
                }

                ItemType.LINK -> {
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = { linkUrl = it },
                        label = { Text("网页链接 URL") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (linkUrl.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.softClickable(
                                pressedScale = 0.96f,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                val formatted = if (linkUrl.startsWith("http")) linkUrl else "https://$linkUrl"
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(formatted)))
                                } catch (_: Exception) {
                                    onShowMessage("无法打开此链接")
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = c.accentSoftBg,
                            border = BorderStroke(1.dp, c.accent.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = c.accentText, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("在浏览器中打开", style = MaterialTheme.typography.labelMedium, color = c.accentText)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    TitleField(title, { title = it }, "文章或网页标题")
                    Spacer(Modifier.height(8.dp))
                    BodyField(content, { content = it }, "摘录或稍后阅读笔记…", minLines = 6)
                }

                ItemType.QUOTE -> {
                    val (bgCol, fgCol) = resolveSoftQuoteSurface(quoteBgHex)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = bgCol,
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = content.ifBlank { "在这里输入打动你的句子…" },
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontSize = 19.sp,
                                lineHeight = 28.sp,
                                color = fgCol
                            )
                            if (quoteAuthor.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "— $quoteAuthor",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = fgCol.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FleeepColors.QuotePresets.forEach { preset ->
                            val selected = preset.equals(quoteBgHex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .softClickable(pressedScale = 0.90f, shape = CircleShape) { quoteBgHex = preset }
                                    .then(
                                        if (selected) Modifier.border(2.dp, c.ink, CircleShape)
                                        else Modifier.border(1.dp, c.border, CircleShape)
                                    )
                                    .padding(if (selected) 3.dp else 0.dp)
                                    .clip(CircleShape)
                                    .background(ColorUtils.parseComposeColor(preset))
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    BodyField(content, { content = it }, "摘录正文…", minLines = 4)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = quoteAuthor,
                        onValueChange = { quoteAuthor = it },
                        label = { Text("出处 / 作者") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                ItemType.PALETTE -> {
                    PaletteEditorBody(
                        title = title,
                        onTitleChange = { title = it },
                        colors = paletteColors,
                        onPickImageForPalette = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onExport = { share -> onExportPalette(title, paletteColors.toList(), share) },
                        onCopyHex = { hex -> copyToClipboard(context, hex, onShowMessage) }
                    )
                }

                ItemType.VOICE -> {
                    val isPlaying = playingItemId == initialItem.id
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = c.bgSurface,
                        border = BorderStroke(1.dp, c.border),
                        shadowElevation = if (c.isDark) 0.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .softClickable(pressedScale = 0.93f, shape = CircleShape) {
                                        if (isRecording) {
                                            stopRecording()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) startRecording()
                                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                    .background(if (isRecording) c.danger else c.ink),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = if (isRecording) "停止录音" else "开始录音",
                                    tint = if (isRecording) Color.White else c.onInk,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            if (!isRecording && mediaPath.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                SoftCircleButton(
                                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "播放录音",
                                    onClick = {
                                        onToggleAudio(
                                            initialItem.copy(
                                                extraJson = IdeaItem.encodeMedia(
                                                    mediaPath, audioDurationMs, waveform.toList()
                                                )
                                            )
                                        )
                                    },
                                    size = 42.dp,
                                    iconSize = 20.dp,
                                    containerColor = c.bgSecondary,
                                    elevation = 0.dp
                                )
                            }

                            Spacer(Modifier.width(12.dp))
                            WaveformBars(
                                samples = waveform.ifEmpty {
                                    listOf(0.2f, 0.45f, 0.3f, 0.7f, 0.55f, 0.4f, 0.8f, 0.5f, 0.65f, 0.3f)
                                },
                                activeColor = when {
                                    isRecording -> c.danger
                                    isPlaying -> c.accent
                                    else -> c.iconMuted
                                },
                                animate = isRecording || isPlaying,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = ColorUtils.formatDuration(audioDurationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                                color = if (isRecording) c.danger else c.textTertiary
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    TitleField(title, { title = it }, "语音标题")
                    Spacer(Modifier.height(10.dp))
                    BodyField(content, { content = it }, "记录语音要点或口述文字整理…", minLines = 6)
                }

                ItemType.SKETCH -> {
                    TitleField(title, { title = it }, "草图标题")
                    Spacer(Modifier.height(12.dp))
                    SketchPad(
                        strokes = sketchStrokes,
                        redoStack = redoStack
                    )
                    Spacer(Modifier.height(14.dp))
                    BodyField(content, { content = it }, "补充文字说明…", minLines = 3)
                }
            }

            if (boards.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "所属看板",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textTertiary
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    boards.forEach { board ->
                        val assigned = board.id in selectedBoardIds
                        FilterPill(
                            label = board.name,
                            selected = assigned,
                            onClick = {
                                if (assigned) selectedBoardIds.remove(board.id)
                                else selectedBoardIds.add(board.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("删除这条灵感？", color = c.textPrimary) },
            text = { Text("删除后将无法恢复。", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(initialItem.id)
                }) { Text("删除", color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun PaletteEditorBody(
    title: String,
    onTitleChange: (String) -> Unit,
    colors: MutableList<String>,
    onPickImageForPalette: () -> Unit,
    onExport: (Boolean) -> Unit,
    onCopyHex: (String) -> Unit
) {
    val c = SoftTheme.colors
    var showColorPicker by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var exportMenuOpen by remember { mutableStateOf(false) }

    var textIdx by remember(colors.size) { mutableIntStateOf((colors.size - 1).coerceAtLeast(0)) }
    var bgIdx by remember(colors.size) { mutableIntStateOf(0) }

    TitleField(title, onTitleChange, "色卡名称（例如：晨雾 Fog）")
    Spacer(Modifier.height(14.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, c.border, RoundedCornerShape(22.dp))
    ) {
        colors.forEach { hex ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(ColorUtils.parseComposeColor(hex))
            )
        }
    }

    Spacer(Modifier.height(16.dp))

    colors.forEachIndexed { idx, hex ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .softClickable(pressedScale = 0.92f, shape = RoundedCornerShape(14.dp)) {
                        editingIndex = idx
                        showColorPicker = true
                    }
                    .background(ColorUtils.parseComposeColor(hex))
                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(10.dp))
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = c.bgSurface,
                border = BorderStroke(1.dp, c.border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = hex,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().take(7)
                            colors[idx] = if (clean.startsWith("#")) clean else "#$clean"
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            color = c.textPrimary
                        ),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            IconButton(onClick = { onCopyHex(hex) }, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.ContentCopy, "复制色值", tint = c.iconMuted, modifier = Modifier.size(18.dp))
            }
            if (colors.size > 2) {
                IconButton(
                    onClick = {
                        colors.removeAt(idx)
                        textIdx = textIdx.coerceIn(0, colors.lastIndex)
                        bgIdx = bgIdx.coerceIn(0, colors.lastIndex)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Close, "移除颜色", tint = c.iconMuted, modifier = Modifier.size(17.dp))
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.softClickable(
                pressedScale = 0.95f,
                shape = RoundedCornerShape(999.dp)
            ) {
                if (colors.size < 7) {
                    editingIndex = -1
                    showColorPicker = true
                }
            },
            shape = RoundedCornerShape(999.dp),
            color = c.ink
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, null, tint = c.onInk, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加颜色", style = MaterialTheme.typography.labelMedium, color = c.onInk)
            }
        }

        Surface(
            modifier = Modifier.softClickable(
                pressedScale = 0.95f,
                shape = RoundedCornerShape(999.dp),
                onClick = onPickImageForPalette
            ),
            shape = RoundedCornerShape(999.dp),
            color = c.bgSurface,
            border = BorderStroke(1.dp, c.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Image, null, tint = c.textPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("图片取色", style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
            }
        }

        Box {
            Surface(
                modifier = Modifier.softClickable(
                    pressedScale = 0.95f,
                    shape = RoundedCornerShape(999.dp)
                ) { exportMenuOpen = true },
                shape = RoundedCornerShape(999.dp),
                color = c.bgSurface,
                border = BorderStroke(1.dp, c.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.IosShare, null, tint = c.textPrimary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("导出", style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
                }
            }
            DropdownMenu(
                expanded = exportMenuOpen,
                onDismissRequest = { exportMenuOpen = false },
                containerColor = c.bgSurface
            ) {
                DropdownMenuItem(
                    text = { Text("保存色卡图片到相册", color = c.textPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.SaveAlt, null, tint = c.textPrimary) },
                    onClick = {
                        exportMenuOpen = false
                        onExport(false)
                    }
                )
                DropdownMenuItem(
                    text = { Text("分享色卡图片", color = c.textPrimary) },
                    leadingIcon = { Icon(Icons.Rounded.IosShare, null, tint = c.textPrimary) },
                    onClick = {
                        exportMenuOpen = false
                        onExport(true)
                    }
                )
            }
        }
    }

    if (colors.size >= 2) {
        val safeTextHex = colors.getOrElse(textIdx) { colors.last() }
        val safeBgHex = colors.getOrElse(bgIdx) { colors.first() }
        val ratio = ColorUtils.contrastRatio(safeTextHex, safeBgHex)
        val passAA = ratio >= 4.5
        val passAAA = ratio >= 7.0
        val passLarge = ratio >= 3.0

        Spacer(Modifier.height(22.dp))
        Text(
            text = "对比度检查 Contrast",
            style = MaterialTheme.typography.labelMedium,
            color = c.textTertiary
        )
        Spacer(Modifier.height(8.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = c.bgSurface,
            border = BorderStroke(1.dp, c.border)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ColorUtils.parseComposeColor(safeBgHex))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Aa",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorUtils.parseComposeColor(safeTextHex)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "设计克制而温暖 · The quick brown fox",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ColorUtils.parseComposeColor(safeTextHex)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f:1", ratio),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = c.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ContrastBadge("AA", passAA)
                        ContrastBadge("AAA", passAAA)
                        ContrastBadge("大字", passLarge)
                    }
                }

                Spacer(Modifier.height(12.dp))
                ContrastDotRow("文字", colors, textIdx) { textIdx = it }
                Spacer(Modifier.height(8.dp))
                ContrastDotRow("背景", colors, bgIdx) { bgIdx = it }
            }
        }
    }

    if (showColorPicker) {
        val initialHex = if (editingIndex in colors.indices) colors[editingIndex] else "#66705F"
        ColorPickerDialog(
            initialHex = initialHex,
            onDismiss = { showColorPicker = false },
            onConfirm = { newHex ->
                if (editingIndex in colors.indices) {
                    colors[editingIndex] = newHex
                } else {
                    colors.add(newHex)
                }
                showColorPicker = false
            }
        )
    }
}

@Composable
private fun ContrastBadge(label: String, passed: Boolean) {
    val c = SoftTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (passed) c.successBg else c.dangerBg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (passed) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                tint = if (passed) c.success else c.danger,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                color = if (passed) c.success else c.danger
            )
        }
    }
}

@Composable
private fun ContrastDotRow(
    label: String,
    colors: List<String>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit
) {
    val c = SoftTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.textTertiary,
            modifier = Modifier.width(38.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEachIndexed { idx, hex ->
                val selected = idx == selectedIdx
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .softClickable(pressedScale = 0.90f, shape = CircleShape) { onSelect(idx) }
                        .then(if (selected) Modifier.border(2.dp, c.ink, CircleShape) else Modifier)
                        .padding(if (selected) 3.dp else 0.dp)
                        .clip(CircleShape)
                        .background(ColorUtils.parseComposeColor(hex))
                        .border(0.75.dp, c.borderStrong, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val c = SoftTheme.colors
    val startArgb = ColorUtils.parseHexOrNull(initialHex) ?: AndroidColor.rgb(102, 112, 95)
    var r by remember { mutableFloatStateOf(AndroidColor.red(startArgb).toFloat()) }
    var g by remember { mutableFloatStateOf(AndroidColor.green(startArgb).toFloat()) }
    var b by remember { mutableFloatStateOf(AndroidColor.blue(startArgb).toFloat()) }
    val currentHex = ColorUtils.intToHex(AndroidColor.rgb(r.toInt(), g.toInt(), b.toInt()))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bgSurface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("调色器", color = c.textPrimary) },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ColorUtils.parseComposeColor(currentHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentHex,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = ColorUtils.idealTextColorOn(currentHex)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("R: ${r.toInt()}", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Slider(
                    value = r,
                    onValueChange = { r = it },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFD4553B), activeTrackColor = Color(0xFFD4553B))
                )
                Text("G: ${g.toInt()}", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Slider(
                    value = g,
                    onValueChange = { g = it },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF5B9558), activeTrackColor = Color(0xFF5B9558))
                )
                Text("B: ${b.toInt()}", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Slider(
                    value = b,
                    onValueChange = { b = it },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF4389DF), activeTrackColor = Color(0xFF4389DF))
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentHex) }) { Text("确定", color = c.accentText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = c.textSecondary) }
        }
    )
}

@Composable
private fun SketchPad(
    strokes: MutableList<SketchStroke>,
    redoStack: MutableList<SketchStroke>
) {
    val c = SoftTheme.colors
    val inkColors = listOf("#141414", "#D4553B", "#4389DF", "#237A45", "#E28E42", "#7B5CA6")
    var selectedColor by remember { mutableStateOf("#141414") }
    var strokeWidth by remember { mutableFloatStateOf(5.5f) }
    var activePoints by remember { mutableStateOf<List<SketchPoint>>(emptyList()) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, c.borderStrong)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedColor, strokeWidth) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            redoStack.clear()
                            val pt = SketchPoint(
                                (offset.x / size.width).coerceIn(0f, 1f),
                                (offset.y / size.height).coerceIn(0f, 1f)
                            )
                            activePoints = listOf(pt)
                        },
                        onDragEnd = {
                            if (activePoints.isNotEmpty()) {
                                strokes.add(SketchStroke(selectedColor, strokeWidth, activePoints))
                                activePoints = emptyList()
                            }
                        },
                        onDragCancel = { activePoints = emptyList() }
                    ) { change, _ ->
                        change.consume()
                        val pt = SketchPoint(
                            (change.position.x / size.width).coerceIn(0f, 1f),
                            (change.position.y / size.height).coerceIn(0f, 1f)
                        )
                        activePoints = activePoints + pt
                    }
                }
        ) {
            fun drawStrokeItem(colorHex: String, width: Float, pts: List<SketchPoint>) {
                if (pts.isEmpty()) return
                val col = ColorUtils.parseComposeColor(colorHex, Color.Black)
                if (pts.size == 1) {
                    drawCircle(col, width / 2f, Offset(pts[0].x * size.width, pts[0].y * size.height))
                    return
                }
                val path = Path().apply {
                    moveTo(pts[0].x * size.width, pts[0].y * size.height)
                    for (i in 1 until pts.size) {
                        val p0 = pts[i - 1]
                        val p1 = pts[i]
                        quadraticTo(
                            p0.x * size.width,
                            p0.y * size.height,
                            ((p0.x + p1.x) / 2f) * size.width,
                            ((p0.y + p1.y) / 2f) * size.height
                        )
                    }
                    lineTo(pts.last().x * size.width, pts.last().y * size.height)
                }
                drawPath(
                    path = path,
                    color = col,
                    style = Stroke(width = width * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            strokes.forEach { drawStrokeItem(it.colorHex, it.width, it.points) }
            if (activePoints.isNotEmpty()) drawStrokeItem(selectedColor, strokeWidth, activePoints)
        }
    }

    Spacer(Modifier.height(10.dp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = c.bgSurface,
        border = BorderStroke(1.dp, c.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                inkColors.forEach { hex ->
                    val isSel = selectedColor == hex
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .softClickable(pressedScale = 0.9f, shape = CircleShape) { selectedColor = hex }
                            .then(if (isSel) Modifier.border(2.dp, c.ink, CircleShape) else Modifier)
                            .padding(if (isSel) 2.5.dp else 0.dp)
                            .clip(CircleShape)
                            .background(ColorUtils.parseComposeColor(hex))
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.softClickable(pressedScale = 0.9f, shape = CircleShape) {
                        strokeWidth = when {
                            strokeWidth < 4f -> 5.5f
                            strokeWidth < 8f -> 10f
                            else -> 3f
                        }
                    },
                    shape = CircleShape,
                    color = c.bgSecondary,
                    border = BorderStroke(1.dp, c.border)
                ) {
                    Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size((strokeWidth + 3f).dp)
                                .clip(CircleShape)
                                .background(ColorUtils.parseComposeColor(selectedColor))
                        )
                    }
                }
                IconButton(
                    onClick = { if (strokes.isNotEmpty()) redoStack.add(strokes.removeAt(strokes.lastIndex)) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, "撤销", tint = c.textPrimary, modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = { if (redoStack.isNotEmpty()) strokes.add(redoStack.removeAt(redoStack.lastIndex)) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, "重做", tint = c.textPrimary, modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = {
                        strokes.clear()
                        redoStack.clear()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, "清空画布", tint = c.textPrimary, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun TitleField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    val c = SoftTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary
        ),
        cursorBrush = SolidColor(c.accent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = c.textTertiary.copy(alpha = 0.55f)
                )
            }
            inner()
        }
    )
}

@Composable
private fun BodyField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 5
) {
    val c = SoftTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        minLines = minLines,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.textPrimary),
        cursorBrush = SolidColor(c.accent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.textTertiary.copy(alpha = 0.65f)
                )
            }
            inner()
        }
    )
}

private fun copyToClipboard(context: Context, text: String, onShowMessage: (String) -> Unit) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Fleeep Color", text.uppercase()))
    onShowMessage("已复制 ${text.uppercase()}")
}
