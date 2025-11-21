package com.nexuswriter.app.ui.screens.universe

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexuswriter.app.data.local.entities.Book
import com.nexuswriter.app.data.local.entities.Character
import com.nexuswriter.app.data.local.entities.Universe
import com.nexuswriter.app.data.repository.MainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UniverseUiState(
    val universe: Universe? = null,
    val books: List<BookWithWordCount> = emptyList(),
    val characters: List<Character> = emptyList()
)

data class BookWithWordCount(
    val book: Book,
    val totalWordCount: Int
)

@HiltViewModel
class UniverseViewModel @Inject constructor(
    private val repository: MainRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Navigation arguments are automatically parsed by SavedStateHandle if using standard NavType,
    // but since I used Custom Type Object (not simple Int) in route definition `Screen.UniverseHub(val universeId: Int)`,
    // I might need to parse it manually or rely on Hilt's integration.
    // However, standard practice with TypeSafe nav is to let the route object pass the args.
    // But ViewModels don't see the route object directly easily unless passed.
    // Actually, `SavedStateHandle` keys match the property names in the route data class.
    private val universeId: Int = savedStateHandle["universeId"] ?: -1

    private val _universe = MutableStateFlow<Universe?>(null)
    private val _books = repository.getBooksForUniverse(universeId)
    private val _characters = repository.getCharactersForUniverse(universeId)

    // Combine books with their live word counts
    // This is a bit tricky because each book needs a flow for its word count.
    // I'll use a simpler approach: Just mapping books and fetching count is N+1 queries if not careful.
    // But Room Flow returns new list on update.
    // I will do a transform.

    val uiState: StateFlow<UniverseUiState> = combine(
        _universe,
        _books,
        _characters
    ) { universe, books, characters ->
        UniverseUiState(universe, emptyList(), characters) // Placeholder for books
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UniverseUiState())

    // A separate flow for books with counts to avoid complex combine logic in the main state flow initially
    val booksWithCounts: Flow<List<BookWithWordCount>> = _books.flatMapLatest { books ->
        if (books.isEmpty()) flowOf(emptyList())
        else {
            val flows = books.map { book ->
                repository.getBookTotalWordCount(book.id).map { count ->
                    BookWithWordCount(book, count ?: 0)
                }
            }
            combine(flows) { it.toList() }
        }
    }

    init {
        viewModelScope.launch {
            _universe.value = repository.getUniverseById(universeId)
        }
    }

    fun createBook(title: String, synopsis: String, coverUri: Uri?, targetWordCount: Int) {
        viewModelScope.launch {
            repository.createBook(universeId, title, synopsis, coverUri, targetWordCount)
        }
    }

    fun createCharacter(name: String, role: String, bio: String, imageUri: Uri?) {
        viewModelScope.launch {
            repository.createCharacter(universeId, name, role, bio, imageUri)
        }
    }

    fun updateCharacter(character: Character, newImageUri: Uri?) {
        viewModelScope.launch {
            repository.updateCharacter(character, newImageUri)
        }
    }
}
