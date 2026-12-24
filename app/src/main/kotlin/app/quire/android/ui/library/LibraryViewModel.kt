package app.quire.android.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.quire.android.data.BookRepository
import app.quire.android.data.LibraryBook
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryState(
    val books: List<LibraryBook> = emptyList(),
    val loading: Boolean = true,
) {
    val isEmpty: Boolean get() = !loading && books.isEmpty()

    /**
     * The book the Continue Reading card offers: the most recently opened one that
     * has actually been started and is not yet finished. A book at 0% belongs in the
     * grid, not in a card inviting the user to continue something they never began.
     */
    val continueReading: LibraryBook?
        get() = books.firstOrNull { it.lastOpenedAt != null && it.progress > 0.0 && it.progress < 1.0 }

    /**
     * The book the Library opens on: the one being read, or failing that the newest
     * one nobody has started. Null only when every book here is finished.
     *
     * The middle step is for readers upgrading. Until this version nothing ever wrote
     * `lastOpenedAt`, so a book they are halfway through has progress and no opening
     * time, and [continueReading] alone would tell them they are reading nothing.
     */
    val inHand: LibraryBook?
        get() = continueReading
            ?: books.firstOrNull { it.started && !it.finished }
            ?: books.firstOrNull { !it.started }

    /** Every other book. The one in hand is already the biggest thing on the screen. */
    val shelf: List<LibraryBook>
        get() = if (books.size == 1) books else books.filterNot { it.id == inHand?.id }

    /** Books on the shelf that have not been opened yet. */
    val unread: List<LibraryBook> get() = shelf.filterNot { it.started }
}

class LibraryViewModel(private val repository: BookRepository) : ViewModel() {

    val state: StateFlow<LibraryState> =
        repository.observeLibrary()
            .map { LibraryState(books = it, loading = false) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = LibraryState(),
            )

    fun delete(bookId: String) {
        viewModelScope.launch { repository.delete(bookId) }
    }

    fun markOpened(bookId: String) {
        viewModelScope.launch { repository.markOpened(bookId) }
    }
}
