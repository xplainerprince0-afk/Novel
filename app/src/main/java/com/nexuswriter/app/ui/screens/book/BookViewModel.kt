package com.nexuswriter.app.ui.screens.book

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexuswriter.app.data.local.entities.Book
import com.nexuswriter.app.data.local.entities.Chapter
import com.nexuswriter.app.data.repository.MainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class BookViewModel @Inject constructor(
    private val repository: MainRepository,
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val bookId: Int = savedStateHandle["bookId"] ?: -1

    private val _book = MutableStateFlow<Book?>(null)
    val book: StateFlow<Book?> = _book.asStateFlow()

    val chapters = repository.getChaptersForBook(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _book.value = repository.getBookById(bookId)
        }
    }

    fun createChapter() {
        viewModelScope.launch {
            // Smart Name: "Chapter X"
            val currentCount = chapters.value.size
            val newTitle = "Chapter ${currentCount + 1}"
            repository.createChapter(bookId, newTitle)
        }
    }

    fun reorderChapter(chapter: Chapter, direction: Int) { // direction: -1 for up, 1 for down
        viewModelScope.launch {
            val currentList = chapters.value
            val currentIndex = currentList.indexOfFirst { it.id == chapter.id }
            if (currentIndex == -1) return@launch

            val targetIndex = currentIndex + direction
            if (targetIndex in currentList.indices) {
                val targetChapter = currentList[targetIndex]
                // Swap orders in DB
                repository.reorderChapter(
                    chapter.id, chapter.orderIndex,
                    targetChapter.id, targetChapter.orderIndex
                )
            }
        }
    }

    fun updateChapterStatus(chapter: Chapter, newStatus: String) {
        viewModelScope.launch {
             repository.updateChapterStatus(chapter.id, newStatus)
        }
    }

    fun exportBook(onShare: (Intent) -> Unit) {
        viewModelScope.launch {
            val currentBook = _book.value ?: return@launch
            val currentChapters = chapters.value

            val contentBuilder = StringBuilder()
            contentBuilder.append("# ${currentBook.title}\n")
            contentBuilder.append("## ${currentBook.synopsis}\n\n")

            currentChapters.forEach { chapter ->
                contentBuilder.append("\n\n### ${chapter.title}\n\n")
                contentBuilder.append(chapter.content)
            }

            val fileName = "${currentBook.title.replace(" ", "_")}.txt"
            val file = File(context.cacheDir, fileName)

            withContext(Dispatchers.IO) {
                file.writeText(contentBuilder.toString())
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            onShare(Intent.createChooser(intent, "Export Book"))
        }
    }
}
