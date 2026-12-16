package app.fleeep.android.ui.screens

internal const val NOTE_AUTOSAVE_DELAY_MS = 650L

/** Save results acknowledge one immutable snapshot, never the editor's current buffer. */
internal data class EditorWriteState<T>(
    val committed: T?,
    val pending: T? = null,
    val failed: T? = null
) {
    fun begin(version: T): EditorWriteState<T> {
        check(pending == null)
        return copy(pending = version, failed = null)
    }

    fun complete(success: Boolean): EditorWriteState<T> {
        val version = checkNotNull(pending)
        return if (success) copy(committed = version, pending = null, failed = null)
        else copy(pending = null, failed = version)
    }
}

internal enum class EditorExitDecision { WAIT, CONFIRM, LEAVE }

internal fun editorExit(writeOrImportInProgress: Boolean, changed: Boolean): EditorExitDecision = when {
    writeOrImportInProgress -> EditorExitDecision.WAIT
    changed -> EditorExitDecision.CONFIRM
    else -> EditorExitDecision.LEAVE
}

internal fun canAutoSaveNote(
    textChanged: Boolean,
    hasStoredNote: Boolean,
    hasText: Boolean,
    isComposing: Boolean,
    isBusyOrConfirming: Boolean,
    sameSnapshotFailed: Boolean
): Boolean = textChanged && (hasStoredNote || hasText) && !isComposing &&
    !isBusyOrConfirming && !sameSnapshotFailed
