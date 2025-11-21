package com.nexuswriter.app.ui.screens.book

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexuswriter.app.data.local.entities.Chapter
import kotlinx.coroutines.delay

val LocalDragState = compositionLocalOf<DragState> { error("No DragState") }

class DragState {
    var draggedChapter: Chapter? by mutableStateOf(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookOverviewScreen(
    bookId: Int,
    viewModel: BookViewModel = hiltViewModel(),
    onChapterClick: (Int) -> Unit,
    onBackClick: () -> Unit
) {
    val book by viewModel.book.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val dragState = remember { DragState() }

    CompositionLocalProvider(LocalDragState provides dragState) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(book?.title ?: "Book Overview")
                            Text(
                                "${chapters.sumOf { it.wordCount }} words",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.Default.ArrowBack, "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.exportBook { intent ->
                                context.startActivity(intent)
                            }
                        }) {
                            Icon(Icons.Default.Share, "Export")
                        }
                    }
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.createChapter() },
                    icon = { Icon(Icons.Default.Add, "Add Chapter") },
                    text = { Text("New Chapter") }
                )
            }
        ) { padding ->
            // Kanban Board
            Row(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Columns: Draft, Polishing, Published
                listOf(
                    Triple("Draft", "Draft", Color.Gray),
                    Triple("Polishing", "Polishing", Color.Blue),
                    Triple("Published", "Published", Color.Green)
                ).forEach { (title, status, color) ->
                    KanbanColumn(
                        title = title,
                        status = status,
                        chapters = chapters.filter { it.status == status },
                        onChapterClick = onChapterClick,
                        onDrop = { chapter -> viewModel.updateChapterStatus(chapter, status) },
                        color = color.copy(alpha = 0.1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KanbanColumn(
    title: String,
    status: String,
    chapters: List<Chapter>,
    onChapterClick: (Int) -> Unit,
    onDrop: (Chapter) -> Unit,
    color: Color
) {
    val dragState = LocalDragState.current

    Box(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight()
            .padding(8.dp)
            .background(color, RoundedCornerShape(8.dp))
            .dragAndDropTarget(
                shouldStartDragAndDrop = { true },
                target = object : DragAndDropTarget {
                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        val chapter = dragState.draggedChapter
                        if (chapter != null) {
                            onDrop(chapter)
                            dragState.draggedChapter = null
                            return true
                        }
                        return false
                    }
                }
            )
    ) {
        Column {
            Text(
                text = "$title (${chapters.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(chapters) { chapter ->
                    DraggableChapterCard(chapter, onChapterClick)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DraggableChapterCard(chapter: Chapter, onClick: (Int) -> Unit) {
    val dragState = LocalDragState.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(chapter.id) }
            .dragAndDropSource {
                 awaitPointerEventScope {
                     val down = awaitFirstDown(requireUnconsumed = false)
                     // Long press detection logic using a timeout
                     // This is simplified; robust impl uses `awaitLongPressOrCancellation`
                     // Since that is an internal/complex util, we use a simple "wait and check" approach
                     try {
                         withTimeout(500) {
                             val event = awaitPointerEvent()
                             // If moved or up before 500ms, it's not a long press (handled by clickable)
                             // This is tricky to do perfectly without `detectTapGestures`.
                             // But since we are in `dragAndDropSource`, let's try the simplest functional approach:
                             // Immediate drag for this prototype? User said "Drag and drop", not "Long press drag and drop".
                             // Let's implement Immediate Drag on the CARD surface, but that conflicts with Click.

                             // Better approach:
                             // Use `detectDragGestures(onDragStart = { ... })` and assume the user drags to start.
                             // But `detectDragGestures` logic blocks the scope.
                             // And `startTransfer` is suspend.
                         }
                     } catch (e: Exception) {
                         // Timeout reached = Long Press?
                         // No, `withTimeout` throws CancellationException.
                     }

                     // FALLBACK TO ROBUST:
                     // We just trigger drag on ANY drag gesture.
                     // The `clickable` handles tap. If the user moves the finger, it becomes a drag.
                     // This is standard behavior.

                     var dragStarted = false
                     while (true) {
                         val event = awaitPointerEvent()
                         if (event.changes.any { it.positionChange() != Offset.Zero }) {
                             dragStarted = true
                             break
                         }
                         if (event.changes.all { !it.pressed }) break // Up
                     }

                     if (dragStarted) {
                         dragState.draggedChapter = chapter
                         startTransfer(
                            DragAndDropTransferData(
                                android.content.ClipData.newPlainText("chapter", chapter.id.toString())
                            )
                        )
                     }
                 }
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = chapter.title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${chapter.wordCount} words",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

// Helper to check position change
fun Offset.isNonZero() = this != Offset.Zero
