package app.fleeep.android.ui

import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType
import app.fleeep.android.ui.screens.EditorExitDecision
import app.fleeep.android.ui.screens.EditorWriteState
import app.fleeep.android.ui.screens.HomeCollection
import app.fleeep.android.ui.screens.SearchPhase
import app.fleeep.android.ui.screens.canAutoSaveNote
import app.fleeep.android.ui.screens.editorBrowserUrl
import app.fleeep.android.ui.screens.editorExit
import app.fleeep.android.ui.screens.filterHomeItems
import app.fleeep.android.ui.screens.searchVisibility
import org.junit.Test

class NotesPresentationTest {
    @Test fun onlyCommitTheSubmittedSnapshotAfterSuccess() {
        val committed = EditorWriteState(committed = "first")
        val pending = committed.begin("second")
        val stillEditing = "third"
        val complete = pending.complete(success = true)
        check(complete.committed == "second" && complete.committed != stillEditing && complete.pending == null)
        val failure = pending.complete(success = false)
        check(failure.committed == "first" && failure.failed == "second")
    }

    @Test fun pendingWritesAndUnsavedEditsCannotSilentlyExit() {
        check(editorExit(true, false) == EditorExitDecision.WAIT)
        check(editorExit(true, true) == EditorExitDecision.WAIT)
        check(editorExit(false, true) == EditorExitDecision.CONFIRM)
        check(editorExit(false, false) == EditorExitDecision.LEAVE)
    }

    @Test fun autosaveSkipsImeCompositionAndUnusedNewNotes() {
        check(!canAutoSaveNote(true, false, false, false, false, false))
        check(!canAutoSaveNote(true, true, true, true, false, false))
        check(!canAutoSaveNote(true, true, true, false, true, false))
        check(!canAutoSaveNote(true, true, true, false, false, true))
        check(canAutoSaveNote(true, true, false, false, false, false))
        check(canAutoSaveNote(true, false, true, false, false, false))
    }

    @Test fun homeCollectionsNeverReorderTheIncomingList() {
        val list = IdeaItem(id = "tasks", type = ItemType.LIST)
        val newer = IdeaItem(id = "new", type = ItemType.NOTE)
        val pinned = IdeaItem(id = "pinned", type = ItemType.NOTE, pinned = true)
        val items = listOf(list, newer, pinned)
        check(filterHomeItems(items, HomeCollection.ALL) === items)
        check(filterHomeItems(items, HomeCollection.NOTES) == listOf(newer, pinned))
        check(filterHomeItems(items, HomeCollection.CHECKLISTS) == listOf(list))
        check(filterHomeItems(items, HomeCollection.PINNED) == listOf(pinned))
    }

    @Test fun onlyAnExactCurrentNonemptyFilteredSearchCanCreateABoard() {
        check(searchVisibility(false, true, false, true, 1).canSave)
        check(searchVisibility(false, false, false, true, 1).phase == SearchPhase.WAITING)
        check(!searchVisibility(false, false, false, true, 1).canSave)
        check(!searchVisibility(false, true, true, true, 1).canSave)
        check(!searchVisibility(false, true, false, false, 1).canSave)
        check(!searchVisibility(false, true, false, true, 0).canSave)
    }

    @Test fun externalLinksAreLimitedToHttpOrHttps() {
        check(editorBrowserUrl("example.org/note") == "https://example.org/note")
        check(editorBrowserUrl("https://example.org/notes") == "https://example.org/notes")
        check(editorBrowserUrl("ftp://example.org/notes") == null)
        check(editorBrowserUrl("https:///notes") == null)
    }
}
