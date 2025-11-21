package com.nexuswriter.app.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Home : Screen

    @Serializable
    data class UniverseHub(val universeId: Int) : Screen

    @Serializable
    data class BookOverview(val bookId: Int) : Screen

    @Serializable
    data class ZenEditor(val chapterId: Int) : Screen
}
