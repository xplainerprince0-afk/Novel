package com.nexuswriter.app.ui.screens.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexuswriter.app.data.repository.MainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MainRepository
) : ViewModel() {

    val universes = repository.getAllUniverses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bufferHealth = repository.getPolishingBufferHealth()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun createUniverse(name: String, description: String, themeColorHex: String, coverUri: Uri?) {
        viewModelScope.launch {
            repository.createUniverse(name, description, themeColorHex, coverUri)
        }
    }
}
