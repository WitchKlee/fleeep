package app.fleeep.android.ui.screens

import app.fleeep.android.model.IdeaItem
import app.fleeep.android.model.ItemType

internal enum class HomeCollection(val label: String) {
    ALL("全部"),
    NOTES("笔记"),
    CHECKLISTS("清单"),
    PINNED("已置顶");

    fun includes(item: IdeaItem): Boolean = when (this) {
        ALL -> true
        NOTES -> item.type == ItemType.NOTE
        CHECKLISTS -> item.type == ItemType.LIST
        PINNED -> item.pinned
    }
}

// Keep the ViewModel's chosen order, and return its list untouched in the All section.
internal fun filterHomeItems(items: List<IdeaItem>, collection: HomeCollection): List<IdeaItem> =
    if (collection == HomeCollection.ALL) items else items.filter(collection::includes)

internal data class SearchCriteria(val query: String, val type: ItemType?, val color: String?) {
    val isFiltered: Boolean get() = query.isNotBlank() || type != null || color != null
}

internal enum class SearchPhase { WAITING, FAILED, READY }

internal data class SearchVisibility(val phase: SearchPhase, val canSave: Boolean)

internal fun searchVisibility(
    isLoading: Boolean,
    resultsAreCurrent: Boolean,
    loadFailed: Boolean,
    isFiltered: Boolean,
    resultCount: Int
): SearchVisibility {
    val phase = when {
        loadFailed -> SearchPhase.FAILED
        isLoading || !resultsAreCurrent -> SearchPhase.WAITING
        else -> SearchPhase.READY
    }
    return SearchVisibility(phase, phase == SearchPhase.READY && isFiltered && resultCount > 0)
}
