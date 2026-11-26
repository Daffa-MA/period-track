package com.athaura.app.data.education

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Saved articles for the signed-in account. Article text ships with the app; only the ids
 * the user saved are stored, and [Persistence] keeps them per account.
 */
object EducationStore {
    private val _bookmarks = MutableStateFlow<Set<String>>(emptySet())
    val bookmarks: StateFlow<Set<String>> = _bookmarks.asStateFlow()

    fun toggle(articleId: String) {
        _bookmarks.update { current ->
            if (articleId in current) current - articleId else current + articleId
        }
    }

    fun replace(ids: Set<String>) {
        _bookmarks.value = ids
    }

    fun clear() {
        _bookmarks.value = emptySet()
    }
}
