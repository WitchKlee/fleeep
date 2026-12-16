package app.fleeep.android.model

/** In-memory editor text for the current session. Never put note bodies in SavedState or Intents. */
data class NoteEditorDraft(val title: String, val content: String)
