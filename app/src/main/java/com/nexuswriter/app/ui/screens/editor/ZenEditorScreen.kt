package com.nexuswriter.app.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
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
    val clipboardManager = LocalClipboardManager.current

    // We need local state for TextFieldValue to handle cursor position for insertion
    var contentTextFieldValue by remember { mutableStateOf(TextFieldValue(uiState.content)) }

    // Sync local state from VM if it changes externally (e.g. initial load)
    LaunchedEffect(uiState.content) {
        if (uiState.content != contentTextFieldValue.text) {
            contentTextFieldValue = contentTextFieldValue.copy(text = uiState.content)
        }
    }

    var isFocusMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }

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
                            // Preview Button
                            IconButton(onClick = { showPreview = true }) {
                                Icon(Icons.Default.PhoneAndroid, "Mobile Preview")
                            }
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
                    val insert = { text: String, offset: Int ->
                        val currentText = contentTextFieldValue.text
                        val selection = contentTextFieldValue.selection
                        val newText = currentText.replaceRange(selection.start, selection.end, text)
                        val newCursor = selection.start + offset

                        contentTextFieldValue = TextFieldValue(newText, TextRange(newCursor))
                        viewModel.onContentChange(newText)
                    }

                    IconButton(onClick = { insert("**", 2) }) { Text("B", style = TextStyle(fontWeight = FontWeight.Bold)) }
                    IconButton(onClick = { insert("_", 1) }) { Text("I", style = TextStyle(fontStyle = FontStyle.Italic)) }
                    IconButton(onClick = { insert("# ", 2) }) { Text("H1") }
                    // RPG Box Tool
                    TextButton(onClick = {
                        insert("[[RPG]]\nSystem: \n[[/RPG]]", 14) // Cursor after "System: "
                    }) {
                        Text("RPG Box")
                    }

                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {
                         viewModel.exportToClipboard { processed ->
                             clipboardManager.setText(AnnotatedString(processed))
                         }
                    }) {
                        Icon(Icons.Default.ContentCopy, "Copy HTML")
                    }
                }
            } else {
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

    if (showPreview) {
        ModalBottomSheet(onDismissRequest = { showPreview = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                // Phone Simulation Box
                Box(
                    modifier = Modifier
                        .width(360.dp) // Exact Requirement
                        .fillMaxHeight(0.8f) // Simulate phone height roughly
                        .background(Color.White)
                        .padding(16.dp)
                ) {
                    MobilePreviewContent(uiState.content)
                }
            }
        }
    }
}

@Composable
fun MobilePreviewContent(content: String) {
    SelectionContainer {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            // Simple Parse logic for [[RPG]] blocks
            val parts = content.split("(?=\\[\\[RPG\\]\\])|(?<=\\[\\[/RPG\\]\\])".toRegex())

            parts.forEach { part ->
                if (part.startsWith("[[RPG]]")) {
                    val inner = part.removePrefix("[[RPG]]").removeSuffix("[[/RPG]]").trim()
                    if (inner.isNotEmpty()) {
                        RpgSystemBox(inner)
                    }
                } else {
                    if (part.isNotBlank()) {
                        Text(
                            text = part.trim(),
                            style = TextStyle(
                                fontFamily = FontFamily.Serif, // Requirement
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                                color = Color.Black
                            ),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RpgSystemBox(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(Color(0xFFE0F7FA), RoundedCornerShape(8.dp)) // Light Blue
            .padding(10.dp)
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = Color(0xFF0D47A1), // Dark Blue Text for contrast
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
