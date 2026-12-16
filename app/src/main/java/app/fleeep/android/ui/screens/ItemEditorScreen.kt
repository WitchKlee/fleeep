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
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.fleeep.android.data.MediaHelper
import app.fleeep.android.model.Board
import app.fleeep.android.model.ChecklistEntry
import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.model.NoteEditorDraft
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
import kotlinx.coroutines.CancellationException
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
    onSave: suspend (IdeaItem) -> Boolean,
    onDelete: (String) -> Unit,
    onExtractPalette: (IdeaItem) -> Unit,
    onExportPalette: (String, List<String>, Boolean) -> Unit,
    onToggleAudio: (IdeaItem) -> Unit,
    onShowMessage: (String) -> Unit,
    isActive: Boolean = true,
    noteDraft: NoteEditorDraft? = null,
    onNoteDraftChange: (NoteEditorDraft) -> Unit = {},
    persistedItem: IdeaItem? = null,
    persistentWriteInFlight: Boolean = false
) {
    val c = SoftTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val active by rememberUpdatedState(isActive)
    val sharedWritePending by rememberUpdatedState(persistentWriteInFlight)
    val latestSave by rememberUpdatedState(onSave)
    val latestBack by rememberUpdatedState(onBack)
    val isNote = initialItem.type == ItemType.NOTE
    // The route may still describe the pre-autosave note after an Activity recreation.
    val initialPersisted = remember(initialItem.id) {
        persistedItem?.takeIf { isNote && it.id == initialItem.id && it.type == ItemType.NOTE }
    }
    val seed = initialPersisted ?: initialItem
    val wasPersisted = isExisting || initialPersisted != null
    var title by remember(initialItem.id) {
        mutableStateOf(if (isNote) noteDraft?.title ?: seed.title else seed.title)
    }
    var content by remember(initialItem.id) {
        mutableStateOf(if (isNote) noteDraft?.content ?: seed.content else seed.content)
    }
    var noteTitle by remember(initialItem.id) { mutableStateOf(TextFieldValue(title)) }
    var noteBody by remember(initialItem.id) { mutableStateOf(TextFieldValue(content)) }
    val bodyFocus = remember(initialItem.id) { FocusRequester() }
    val composing = isNote && (noteTitle.composition != null || noteBody.composition != null)
    var pinned by remember(initialItem.id) { mutableStateOf(seed.pinned) }
    val selectedBoardIds = remember(initialItem.id) {
        mutableStateListOf<String>().apply { addAll(seed.boardIds) }
    }

    fun publishNoteTextWhenCommitted() {
        if (noteTitle.composition == null && noteBody.composition == null &&
            (title != noteTitle.text || content != noteBody.text)
        ) {
            title = noteTitle.text
            content = noteBody.text
            onNoteDraftChange(NoteEditorDraft(title, content))
        }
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

    var showDeleteConfirm by remember(initialItem.id) { mutableStateOf(false) }
    var showLeaveConfirm by remember(initialItem.id) { mutableStateOf(false) }
    var imageImporting by remember(initialItem.id) { mutableStateOf(false) }

    fun fieldsNow() = EditorFields(
        title, content, pinned, selectedBoardIds.toList(),
        if (initialItem.type == ItemType.LIST) checklist.filter { it.text.isNotBlank() } else emptyList(),
        linkUrl, quoteAuthor, quoteBgHex, paletteColors.toList(), mediaPath,
        dominantColors, audioDurationMs, waveform.toList(), sketchStrokes.toList()
    )
    val baseline = remember(initialItem.id) {
        fieldsNow().copy(title = seed.title, content = seed.content)
    }
    var writes by remember(initialItem.id) {
        mutableStateOf(EditorWriteState(committed = baseline.takeIf { wasPersisted }))
    }
    fun isDirty() = fieldsNow() != (writes.committed ?: baseline) || isRecording ||
        (isNote && (noteTitle.composition != null || noteBody.composition != null))
    val busy = writes.pending != null || imageImporting || persistentWriteInFlight

    LaunchedEffect(initialItem.id, persistedItem, persistentWriteInFlight) {
        if (!isNote || !active || sharedWritePending || writes.pending != null) return@LaunchedEffect
        val stored = persistedItem?.takeIf { it.id == initialItem.id && it.type == ItemType.NOTE }
            ?: return@LaunchedEffect
        // An earlier composition may have gone away before its VM-owned write returned.
        // Use that persisted snapshot only as the comparison baseline, never as the live text.
        val ack = baseline.copy(title = stored.title, content = stored.content, pinned = stored.pinned,
            boardIds = stored.boardIds, dominantColors = stored.dominantColors)
        if (writes.committed != ack) {
            writes = writes.copy(committed = ack, failed = writes.failed?.takeUnless { it == ack })
        }
    }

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
        if (!active) return@rememberLauncherForActivityResult
        if (granted) startRecording() else onShowMessage("需要麦克风权限才能录制语音")
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null || !active || sharedWritePending || imageImporting || writes.pending != null) return@rememberLauncherForActivityResult
        imageImporting = true
        scope.launch {
            try {
                val res = withContext(Dispatchers.IO) { mediaHelper.importImageFromUri(uri) }
                if (!active) return@launch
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
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (active) onShowMessage("无法读取所选图片")
            } finally {
                imageImporting = false
            }
        }
    }

    fun buildItemAndSave(leaveAfter: Boolean) {
        if (!active || sharedWritePending || writes.pending != null || imageImporting) return
        if (isNote && (noteTitle.composition != null || noteBody.composition != null)) {
            if (leaveAfter) onShowMessage("请先完成输入法选词")
            return
        }
        if (isRecording) stopRecording()
        val written = fieldsNow()
        if (written == writes.committed) {
            if (leaveAfter) latestBack()
            return
        }
        if (isNote && writes.committed == null && written.title.isBlank() && written.content.isBlank()) {
            if (leaveAfter) onShowMessage("先写一点内容再保存")
            return
        }
        if (leaveAfter) focus.clearFocus()
        writes = writes.begin(written)
        scope.launch {
            val saved = try {
                var finalMediaPath = written.mediaPath
                var finalColors = written.dominantColors
                if (initialItem.type == ItemType.SKETCH && written.strokes != baseline.strokes) {
                    if (written.strokes.isEmpty()) {
                        finalMediaPath = ""
                        finalColors = emptyList()
                    } else {
                        val rendered = withContext(Dispatchers.IO) {
                            mediaHelper.renderAndSaveSketch(written.strokes)
                        }
                        finalMediaPath = rendered.first
                        finalColors = rendered.second
                    }
                }
                val extra = when (initialItem.type) {
                    ItemType.NOTE -> seed.extraJson
                    ItemType.LIST -> IdeaItem.encodeChecklist(written.checklist)
                    ItemType.IMAGE -> IdeaItem.encodeMedia(finalMediaPath)
                    ItemType.LINK -> IdeaItem.encodeLink(written.linkUrl, mediaPath = finalMediaPath)
                    ItemType.PALETTE -> IdeaItem.encodePalette(written.paletteColors)
                    ItemType.QUOTE -> IdeaItem.encodeQuote(written.quoteAuthor, written.quoteBgHex)
                    ItemType.VOICE -> IdeaItem.encodeMedia(finalMediaPath, written.audioDurationMs, written.waveform)
                    ItemType.SKETCH -> IdeaItem.encodeSketch(finalMediaPath, written.strokes)
                }
                latestSave(seed.copy(
                    title = written.title,
                    content = written.content,
                    extraJson = extra,
                    dominantColors = when (initialItem.type) {
                        ItemType.PALETTE -> written.paletteColors
                        ItemType.QUOTE -> listOf(written.quoteBgHex)
                        else -> finalColors
                    },
                    pinned = written.pinned,
                    boardIds = written.boardIds,
                    updatedAt = System.currentTimeMillis()
                ))
            } catch (e: CancellationException) {
                writes = writes.complete(success = false)
                throw e
            } catch (_: Exception) {
                false
            }
            writes = writes.complete(saved)
            // Editing can continue during IO. A receipt only covers the submitted snapshot.
            if (active && saved && leaveAfter && !isDirty()) latestBack()
        }
    }

    fun requestBack() {
        if (!active) return
        when (editorExit(sharedWritePending || writes.pending != null || imageImporting, isDirty())) {
            EditorExitDecision.WAIT -> Unit // Status line remains visible while IO drains.
            EditorExitDecision.CONFIRM -> showLeaveConfirm = true
            EditorExitDecision.LEAVE -> latestBack()
        }
    }

    BackHandler(enabled = isActive) { requestBack() }
    val current = fieldsNow()
    val committed = writes.committed
    val original = committed ?: baseline
    val textChanged = current.title != original.title || current.content != original.content
    val newNoteHasText = current.title.isNotBlank() || current.content.isNotBlank()
    val queuedAuto = isNote && canAutoSaveNote(
        textChanged = textChanged,
        hasStoredNote = committed != null,
        hasText = newNoteHasText,
        isComposing = composing,
        isBusyOrConfirming = !isActive || busy || showLeaveConfirm || showDeleteConfirm,
        sameSnapshotFailed = writes.failed == current
    )
    LaunchedEffect(initialItem.id, current, queuedAuto) {
        if (queuedAuto) {
            delay(NOTE_AUTOSAVE_DELAY_MS)
            // Recheck the snapshot before starting; the effect never owns an in-flight write.
            if (current == fieldsNow() && !showLeaveConfirm && !showDeleteConfirm) buildItemAndSave(leaveAfter = false)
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
                onClick = { requestBack() },
                size = 48.dp,
                elevation = if (c.isDark) 0.dp else 1.dp
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = initialItem.type.label,
                style = MaterialTheme.typography.labelMedium,
                color = c.textTertiary,
                modifier = Modifier.weight(1f)
            )
            IconButton(enabled = isActive && !busy, onClick = { pinned = !pinned }) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (pinned) "取消置顶" else "置顶",
                    tint = if (pinned) c.accent else c.iconMuted
                )
            }
            if (wasPersisted || committed != null) {
                IconButton(enabled = isActive && !busy, onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除",
                        tint = c.iconMuted
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .softClickable(
                        enabled = isActive && !busy,
                        pressedScale = 0.98f,
                        shape = RoundedCornerShape(999.dp),
                        role = Role.Button
                    ) { buildItemAndSave(leaveAfter = true) },
                shape = RoundedCornerShape(999.dp),
                color = if (busy) c.bgSecondary else c.ink
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = if (busy) c.textSecondary else c.onInk,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }

        val failedCurrent = writes.failed == current
        val editorStatus = when {
            imageImporting -> "正在导入图片…"
            sharedWritePending || writes.pending != null -> "正在保存…"
            composing -> "继续输入，选词完成后保存"
            failedCurrent -> "保存失败，内容仍在此处。点「完成」重试"
            queuedAuto -> "待自动保存"
            isDirty() -> if (isNote) "还有改动，点「完成」保存" else "尚未保存"
            isNote && committed != null -> "已保存在本机"
            isNote -> "输入文字后自动保存"
            else -> ""
        }
        if (isNote || editorStatus.isNotEmpty()) {
            Text(
                text = editorStatus,
                style = MaterialTheme.typography.labelMedium,
                color = if (failedCurrent) c.danger else c.textSecondary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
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
                    NoteTextField(
                        value = noteTitle,
                        onChange = { noteTitle = it; publishNoteTextWhenCommitted() },
                        label = "笔记标题",
                        placeholder = "标题",
                        titleField = true,
                        onNext = { bodyFocus.requestFocus() }
                    )
                    Spacer(Modifier.height(12.dp))
                    NoteTextField(
                        value = noteBody,
                        onChange = { noteBody = it; publishNoteTextWhenCommitted() },
                        label = "笔记正文",
                        placeholder = "随时记下你的灵感、草稿或想法…",
                        modifier = Modifier.focusRequester(bodyFocus)
                    )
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
                                    if (isDirty()) {
                                        onShowMessage("请先完成并保存图片，再打开图片提取色卡")
                                    } else if (active && writes.pending == null && !imageImporting) {
                                        onExtractPalette(currentSnapshot)
                                    }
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
                                val browserUrl = editorBrowserUrl(linkUrl)
                                if (browserUrl == null) {
                                    onShowMessage("请输入包含有效网址的 HTTP 或 HTTPS 链接")
                                } else {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(browserUrl)))
                                    } catch (_: Exception) {
                                        onShowMessage("无法打开此链接")
                                    }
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

    if (showLeaveConfirm && isActive) {
        val recording = isRecording
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("还有改动没保存", color = c.textPrimary) },
            text = {
                Text(
                    if (recording) "还在录音。可以保存并返回，或放弃这次未保存的改动。"
                    else "返回会丢掉尚未保存的改动，已保存的内容不受影响。",
                    color = c.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveConfirm = false
                    buildItemAndSave(leaveAfter = true)
                }) { Text("保存并返回", color = c.accentText) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showLeaveConfirm = false }) { Text("继续编辑", color = c.textSecondary) }
                    TextButton(onClick = {
                        showLeaveConfirm = false
                        if (recording) stopRecording()
                        if (active) latestBack()
                    }) { Text("放弃改动", color = c.danger) }
                }
            }
        )
    }

    if (showDeleteConfirm && isActive) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = c.bgSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("删除这条灵感？", color = c.textPrimary) },
            text = { Text("删除后将无法恢复。", color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    if (!active || sharedWritePending || writes.pending != null || imageImporting) return@TextButton
                    if (isRecording) stopRecording()
                    onDelete(initialItem.id)
                }) { Text("删除", color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消", color = c.textSecondary) }
            }
        )
    }
}

private data class EditorFields(
    val title: String,
    val content: String,
    val pinned: Boolean,
    val boardIds: List<String>,
    val checklist: List<ChecklistEntry>,
    val linkUrl: String,
    val quoteAuthor: String,
    val quoteBgHex: String,
    val paletteColors: List<String>,
    val mediaPath: String,
    val dominantColors: List<String>,
    val audioDurationMs: Long,
    val waveform: List<Float>,
    val strokes: List<SketchStroke>
)

@Composable
private fun NoteTextField(
    value: TextFieldValue,
    onChange: (TextFieldValue) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    titleField: Boolean = false,
    onNext: () -> Unit = {}
) {
    val c = SoftTheme.colors
    val typography = if (titleField) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
    else MaterialTheme.typography.bodyLarge
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = titleField && !value.text.contains('\n') && !value.text.contains('\r'),
        minLines = if (titleField) 1 else 10,
        textStyle = typography.copy(color = c.textPrimary),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(imeAction = if (titleField) ImeAction.Next else ImeAction.Default),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = label },
        decorationBox = { field ->
            Box {
                if (value.text.isEmpty()) Text(placeholder, style = typography, color = c.textSecondary)
                field()
            }
        }
    )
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
