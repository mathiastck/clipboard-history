package com.mattkanninen.cliphistory.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mattkanninen.cliphistory.data.ClipboardEntry
import com.mattkanninen.cliphistory.service.OverlayWindowService
import com.mattkanninen.cliphistory.ui.main.ClipHistoryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipHistoryScreen(
    uiState: ClipHistoryUiState,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDeleteClip: (ClipboardEntry) -> Unit,
    onAddClip: (String) -> Unit,
    onSearchActivated: () -> Unit,
    onSearchDeactivated: () -> Unit,
    onToggleBubbles: () -> Unit,
    onClearHistory: () -> Unit = {},
    //TODO discuss onSaveNote do we know its intent?
    onSaveNote: (String) -> Unit = {},
    onSecureClip: (ClipboardEntry) -> Unit = {}
) {
    val context = LocalContext.current

    val focusManager = LocalFocusManager.current
    val categories = if (uiState.isSearchActive) {
        listOf("All", "Text", "URL", "SECURE")
    } else {
        listOf("All", "Unpinned", "Pinned", "SECURE")
    }
    var showMenu by remember { mutableStateOf(false) }
    var addText by remember { mutableStateOf("") }
    var isAddFocused by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var lastSeenTopId by remember { mutableStateOf<Long?>(null) }

    val topId = uiState.clips.firstOrNull()?.id
    LaunchedEffect(topId) {
        if (lastSeenTopId != null && topId != null && topId != lastSeenTopId
            && !uiState.isSearchActive
        ) {
            listState.animateScrollToItem(0)
        }
        lastSeenTopId = topId
    }

    BackHandler(enabled = uiState.isSearchActive) {
        focusManager.clearFocus()
        onSearchDeactivated()
    }

    fun submitAdd() {
        if (addText.isNotBlank()) {
            onAddClip(addText)
            addText = ""
            focusManager.clearFocus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
            //TODO externalize strings, Matt assumes strings.xml
                title = { Text("Clipboard History", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                actions = {
                    if (!uiState.isSearchActive) {
                        IconButton(onClick = onSearchActivated) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search"
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Menu"
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Clear unpinned history") },
                                onClick = {
                                    showMenu = false
                                    onClearHistory()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Biometric lock (coming soon)") },
                                enabled = false,
                                onClick = { showMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Bubbles") },
                                trailingIcon = {
                                    if (uiState.bubblesEnabled) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Bubbles On"
                                        )
                                    }
                                },
                                onClick = {
                                    showMenu = false
                                    onToggleBubbles()
                                    context.startService(
                                        Intent(
                                            context,
                                            OverlayWindowService::class.java
                                        ).setAction(OverlayWindowService.ACTION_UPDATE_NOTIFICATION)
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edge panel (coming soon)") },
                                enabled = false,
                                onClick = { showMenu = false }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Expandable Multiline Text Editor / Entry field
            if (uiState.isSearchActive) {
                val isExpanded = isSearchFocused || uiState.searchQuery.isNotEmpty()
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .onFocusChanged { isSearchFocused = it.isFocused }
                        .then(
                            if (isExpanded) {
                                Modifier.fillMaxHeight(0.45f)
                            } else {
                                Modifier
                            }
                        ),
                    placeholder = { Text("Search clipboard history...") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.Edit else Icons.Default.Search,
                            contentDescription = if (isExpanded) "Text Editor" else "Search"
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            focusManager.clearFocus()
                            onSearchDeactivated()
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "Exit Search")
                        }
                    },
                    singleLine = !isExpanded,
                    minLines = if (isExpanded) 6 else 1,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                )
            } else {
                val isExpanded = isAddFocused || addText.isNotEmpty()
                OutlinedTextField(
                    value = addText,
                    onValueChange = { addText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .onFocusChanged { isAddFocused = it.isFocused }
                        .then(
                            if (isExpanded) {
                                Modifier.fillMaxHeight(0.45f)
                            } else {
                                Modifier
                            }
                        ),
                    placeholder = { Text("Add a clip or note...") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.Edit else Icons.Default.Add,
                            contentDescription = if (isExpanded) "Text Editor" else "Add"
                        )
                    },
                    trailingIcon = {
                        if (addText.isNotBlank()) {
                            IconButton(onClick = { submitAdd() }) {
                                Icon(Icons.Default.Send, contentDescription = "Save Clip")
                            }
                        }
                    },
                    singleLine = !isExpanded,
                    minLines = if (isExpanded) 6 else 1,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitAdd() })
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(categories) { category ->
                    FilterChip(
                        selected = uiState.selectedCategory == category,
                        onClick = { onCategorySelected(category) },
                        label = { Text(category) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clip Items List
            if (uiState.clips.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No clips in history",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.clips, key = { it.id }) { clip ->
                        ClipItemCard(
                            clip = clip,
                            onCopyClick = {
                                copyToClipboard(context, clip.content)
                            },
                            onTogglePin = { onTogglePin(clip) },
                            onDelete = { onDeleteClip(clip) },
                            onEditNote = { textToEdit ->
                                addText = textToEdit
                            },
                            onSecureClip = { onSecureClip(clip) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClipItemCard(
    clip: ClipboardEntry,
    onCopyClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onEditNote: (String) -> Unit = {},
    onSecureClip: () -> Unit = {}
) {
    val context = LocalContext.current
    val dateFormat = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    var showContextMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onCopyClick() },
                onLongClick = {
                    onCopyClick() // 1. Copy to clipboard & show cool toast
                    showContextMenu = true // 2. Surface long press context menu
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (clip.isPinned) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val categoryText = when {
                //TODO lets use kotlin data classes instead of these magic strings, or an enum, we can discuss
                    clip.content.startsWith("http://") || clip.content.startsWith("https://") -> "URL"
                    clip.content.contains("[SECURE]") || clip.content.contains("{") || clip.content.contains("val ") || clip.content.contains("fun ") || clip.content.contains("key") || clip.content.contains("token") || clip.content.contains("password") -> "SECURE"
                    else -> "Text"
                }

                Text(
                    text = categoryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Row {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (clip.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin Clip",
                            tint = if (clip.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Clip",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = clip.content,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = dateFormat.format(Date(clip.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )

            // Long Press Context Menu
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("SECURE THIS") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Secure This") },
                    onClick = {
                        showContextMenu = false
                        onSecureClip()
                        Toast.makeText(context, "Marked as SECURE", Toast.LENGTH_SHORT).show()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (clip.isPinned) "Unpin Note" else "Pin Note") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (clip.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin"
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onTogglePin()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Copy to Clipboard") },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = "Copy") },
                    onClick = {
                        showContextMenu = false
                        onCopyClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Edit Note") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = "Edit") },
                    onClick = {
                        showContextMenu = false
                        onEditNote(clip.content)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share Note") },
                    //TODO Share works to open chrome, which is cool, but I also want an Open option, which opens chrome
                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = "Share") },
                    onClick = {
                        showContextMenu = false
                        shareText(context, clip.content)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete Note", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private fun shareText(context: Context, text: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Share note via")
    context.startActivity(shareIntent)
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Copied Clip", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
}
