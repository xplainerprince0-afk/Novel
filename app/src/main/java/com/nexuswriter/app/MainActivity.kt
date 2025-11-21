package com.nexuswriter.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.nexuswriter.app.ui.navigation.Screen
import com.nexuswriter.app.ui.theme.NexusWriterTheme
import com.nexuswriter.app.ui.screens.home.HomeScreen
import com.nexuswriter.app.ui.screens.universe.UniverseHubScreen
import com.nexuswriter.app.ui.screens.book.BookOverviewScreen
import com.nexuswriter.app.ui.screens.editor.ZenEditorScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NexusWriterTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = Screen.Home) {
                        composable<Screen.Home> {
                            HomeScreen(
                                onUniverseClick = { universeId ->
                                    navController.navigate(Screen.UniverseHub(universeId))
                                }
                            )
                        }

                        composable<Screen.UniverseHub> { backStackEntry ->
                            val route: Screen.UniverseHub = backStackEntry.toRoute()
                            UniverseHubScreen(
                                universeId = route.universeId,
                                onBookClick = { bookId ->
                                    navController.navigate(Screen.BookOverview(bookId))
                                },
                                onBackClick = { navController.popBackStack() }
                            )
                        }

                        composable<Screen.BookOverview> { backStackEntry ->
                            val route: Screen.BookOverview = backStackEntry.toRoute()
                            BookOverviewScreen(
                                bookId = route.bookId,
                                onChapterClick = { chapterId ->
                                    navController.navigate(Screen.ZenEditor(chapterId))
                                },
                                onBackClick = { navController.popBackStack() }
                            )
                        }

                        composable<Screen.ZenEditor> { backStackEntry ->
                            val route: Screen.ZenEditor = backStackEntry.toRoute()
                            ZenEditorScreen(
                                chapterId = route.chapterId,
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
