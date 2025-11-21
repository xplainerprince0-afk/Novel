package com.nexuswriter.app.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZenEditorScreen(
    chapterId: Int,
    viewModel: EditorViewModel = hiltViewModel(),
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // We need local state for TextFieldValue to handle cursor position for markdown insertion
    var contentTextFieldValue by remember { mutableStateOf(TextFieldValue(uiState.content)) }

    // Sync local state from VM if it changes externally (e.g. initial load)
    // Only update if text is different to avoid cursor jumping during typing
    LaunchedEffect(uiState.content) {
        if (uiState.content != contentTextFieldValue.text) {
            contentTextFieldValue = contentTextFieldValue.copy(text = uiState.content)
        }
    }

    var isFocusMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler {
        viewModel.saveImmediately()
        onBackClick()
    }

    Scaffold(
        topBar = {
            if (!isFocusMode) {
                Column {
                    TopAppBar(
                        title = {
                            BasicTextField(
                                value = uiState.title,
                                onValueChange = { viewModel.onTitleChange(it) },
                                textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                singleLine = true
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                viewModel.saveImmediately()
                                onBackClick()
                            }) {
                                Icon(Icons.Default.ArrowBack, "Back")
                            }
                        },
                        actions = {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Check, "Saved", tint = Color.Green)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = { isFocusMode = true }) {
                                Icon(Icons.Default.Fullscreen, "Focus Mode")
                            }
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Default.Settings, "Settings")
                            }
                        }
                    )
                    Divider()
                }
            }
        },
        bottomBar = {
            if (!isFocusMode) {
                BottomAppBar {
                    // Markdown Toolbar
                    val insert = { text: String ->
                        val currentText = contentTextFieldValue.text
                        val selection = contentTextFieldValue.selection
                        val newText = currentText.replaceRange(selection.start, selection.end, text)
                        val newCursor = selection.start + text.length

                        contentTextFieldValue = TextFieldValue(newText, TextRange(newCursor))
                        viewModel.onContentChange(newText)
                    }

                    IconButton(onClick = { insert("**") }) { Text("B", style = TextStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) }
                    IconButton(onClick = { insert("_") }) { Text("I", style = TextStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) }
                    IconButton(onClick = { insert("# ") }) { Text("H1") }
                    IconButton(onClick = { insert("## ") }) { Text("H2") }

                    Spacer(Modifier.weight(1f))
                    Text("${uiState.wordCount} words", modifier = Modifier.padding(end = 16.dp))
                }
            } else {
                 // Minimal Focus Mode Exit Button
                 Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                     IconButton(onClick = { isFocusMode = false }) {
                        Icon(Icons.Default.FullscreenExit, "Exit Focus", tint = Color.Gray.copy(alpha = 0.5f))
                     }
                 }
            }
        }
    ) { padding ->
        val fontFamily = when (uiState.fontFamilyName) {
            "Serif" -> FontFamily.Serif
            "Monospace" -> FontFamily.Monospace
            else -> FontFamily.Default
        }

        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            BasicTextField(
                value = contentTextFieldValue,
                onValueChange = {
                    contentTextFieldValue = it
                    viewModel.onContentChange(it.text)
                },
                textStyle = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = uiState.fontSize.sp,
                    lineHeight = (uiState.fontSize * 1.5).sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Editor Settings") },
            text = {
                Column {
                    Text("Font Size: ${uiState.fontSize.toInt()} sp")
                    Slider(
                        value = uiState.fontSize,
                        onValueChange = { viewModel.updateFontSize(it) },
                        valueRange = 12f..32f
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Font Family")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Default", "Serif", "Monospace").forEach { font ->
                            FilterChip(
                                selected = uiState.fontFamilyName == font,
                                onClick = { viewModel.updateFontFamily(font) },
                                label = { Text(font) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("Done") }
            }
        )
    }
}
