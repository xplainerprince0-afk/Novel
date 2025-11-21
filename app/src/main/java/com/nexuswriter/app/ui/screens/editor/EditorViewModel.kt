package com.nexuswriter.app.ui.screens.editor

import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexuswriter.app.data.local.entities.Chapter
import com.nexuswriter.app.data.repository.MainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorUiState(
    val chapter: Chapter? = null,
    val title: String = "",
    val content: String = "",
    val wordCount: Int = 0,
    val fontSize: Float = 18f,
    val fontFamilyName: String = "Default", // "Default", "Serif", "Monospace"
    val isSaving: Boolean = false
)

@OptIn(FlowPreview::class)
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: MainRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chapterId: Int = savedStateHandle["chapterId"] ?: -1

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    // Separate flows for debounce handling
    private val _contentUpdates = MutableSharedFlow<Pair<String, String>>() // Title, Content

    init {
        // Load Initial Chapter
        viewModelScope.launch {
            val chapter = repository.getChapterById(chapterId)
            chapter?.let {
                _uiState.update { state ->
                    state.copy(
                        chapter = it,
                        title = it.title,
                        content = it.content,
                        wordCount = it.wordCount
                    )
                }
            }
        }

        // Autosave Logic: Debounce updates by 2 seconds
        viewModelScope.launch {
            _contentUpdates
                .debounce(2000)
                .collect { (title, content) ->
                    _uiState.update { it.copy(isSaving = true) }
                    repository.updateChapterContent(chapterId, title, content)
                    _uiState.update { it.copy(isSaving = false) }
                }
        }
    }

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle) }
        triggerAutosave(newTitle, _uiState.value.content)
    }

    fun onContentChange(newContent: String) {
        val wordCount = newContent.trim().split("\\s+".toRegex()).count { it.isNotEmpty() }
        _uiState.update { it.copy(content = newContent, wordCount = wordCount) }
        triggerAutosave(_uiState.value.title, newContent)
    }

    private fun triggerAutosave(title: String, content: String) {
        viewModelScope.launch {
            _contentUpdates.emit(title to content)
        }
    }

    // Immediate save when leaving screen or pressing save manually
    fun saveImmediately() {
        viewModelScope.launch {
            val state = _uiState.value
            repository.updateChapterContent(chapterId, state.title, state.content)
        }
    }

    fun updateFontSize(size: Float) {
        _uiState.update { it.copy(fontSize = size) }
    }

    fun updateFontFamily(name: String) {
        _uiState.update { it.copy(fontFamilyName = name) }
    }

    fun exportToClipboard(onCopy: (String) -> Unit) {
        // Convert [[RPG]] ... [[/RPG]] to HTML div
        val raw = _uiState.value.content
        val regex = "\\[\\[RPG\\]\\]([\\s\\S]*?)\\[\\[/RPG\\]\\]".toRegex()
        val processed = regex.replace(raw) { match ->
            val inner = match.groupValues[1].trim()
            "<div style=\"border: 1px solid blue; background: #e0f7fa; padding: 10px; border-radius: 8px;\">$inner</div>"
        }
        onCopy(processed)
    }
}
