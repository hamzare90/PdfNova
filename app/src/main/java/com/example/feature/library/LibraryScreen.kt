package com.example.feature.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.datastore.SortOption
import com.example.core.i18n.LocalNovaStrings
import com.example.core.ui.DeleteConfirmDialog
import com.example.core.ui.DocumentActionsSheet
import com.example.core.ui.GlassCard
import com.example.core.ui.MoveToFolderDialog
import com.example.core.ui.NovaDocumentCard
import com.example.core.ui.NovaEmptyState
import com.example.core.ui.RenameDocumentDialog
import com.example.core.ui.sharePdfFile
import com.example.ui.theme.NovaTheme

@Composable
fun LibraryScreen(
    allDocuments: List<DocumentEntity>,
    folders: List<FolderEntity>,
    currentSort: SortOption,
    onChangeSort: (SortOption) -> Unit,
    onImportPdf: () -> Unit,
    onAddSampleGuide: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenAiForDoc: (Long) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onRenameDocument: (Long, String) -> Unit,
    onDeleteDocuments: (List<DocumentEntity>) -> Unit,
    onCreateFolder: (String, Long) -> Unit,
    onMoveDocumentsToFolder: (Set<Long>, Long?) -> Unit,
    onInspectDocument: (Long) -> Unit
) {
    val strings = LocalNovaStrings.current
    val tokens = NovaTheme.tokens
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") } // "all" | "fav" | "folder:<id>"
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showMoveBulkDialog by remember { mutableStateOf(false) }
    var showDeleteBulkDialog by remember { mutableStateOf(false) }
    var activeDocMenu by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToRename by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToDelete by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToMove by remember { mutableStateOf<DocumentEntity?>(null) }

    val filteredDocs by remember(allDocuments, query, selectedFilter, currentSort) {
        derivedStateOf {
            val base = allDocuments.filter { doc ->
                val matchesQuery = query.isBlank() || doc.title.contains(query.trim(), ignoreCase = true)
                val matchesCat = when {
                    selectedFilter == "all" -> true
                    selectedFilter == "fav" -> doc.isFavorite
                    selectedFilter.startsWith("folder:") -> {
                        val fid = selectedFilter.removePrefix("folder:").toLongOrNull()
                        doc.folderId == fid
                    }
                    else -> true
                }
                matchesQuery && matchesCat
            }
            when (currentSort) {
                SortOption.NAME -> base.sortedBy { it.title.lowercase() }
                SortOption.SIZE -> base.sortedByDescending { it.fileSizeBytes }
                SortOption.DATE -> base.sortedByDescending { it.lastOpenedAt ?: it.addedAt }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.libraryTitle,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { showNewFolderDialog = true },
                            modifier = Modifier.testTag("library_new_folder_btn")
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = strings.newFolder, tint = tokens.accentViolet)
                        }
                        IconButton(
                            onClick = {
                                selectionMode = !selectionMode
                                if (!selectionMode) selectedIds = emptySet()
                            },
                            modifier = Modifier.testTag("library_multiselect_btn")
                        ) {
                            Icon(
                                imageVector = if (selectionMode) Icons.Filled.Close else Icons.Filled.Checklist,
                                contentDescription = "Multi-select",
                                tint = if (selectionMode) tokens.accentBlue else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Multi-select action bar
            item {
                AnimatedVisibility(visible = selectionMode) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        accentBorder = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${selectedIds.size} ${strings.selectedCount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.accentBlue
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { showMoveBulkDialog = true },
                                    enabled = selectedIds.isNotEmpty()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = strings.moveToFolder)
                                }
                                IconButton(
                                    onClick = { showDeleteBulkDialog = true },
                                    enabled = selectedIds.isNotEmpty()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = tokens.danger)
                                }
                            }
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = tokens.accentBlue) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.close)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.glassSurfaceElevated,
                        unfocusedContainerColor = tokens.glassSurface,
                        focusedBorderColor = tokens.accentBlue,
                        unfocusedBorderColor = tokens.glassBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("library_search_input")
                )
            }

            // Folder & category filter row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == "all",
                        onClick = { selectedFilter = "all" },
                        label = { Text(strings.all) }
                    )
                    FilterChip(
                        selected = selectedFilter == "fav",
                        onClick = { selectedFilter = "fav" },
                        leadingIcon = { Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.favorites) }
                    )
                    folders.forEach { folder ->
                        val key = "folder:${folder.id}"
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = Color(folder.colorHex),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(folder.name) }
                        )
                    }
                }
            }

            // Sort selector row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Sort, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(strings.sortBy, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    SortOption.entries.forEach { option ->
                        val label = when (option) {
                            SortOption.DATE -> strings.sortDate
                            SortOption.NAME -> strings.sortName
                            SortOption.SIZE -> strings.sortSize
                        }
                        val active = currentSort == option
                        Surface(
                            onClick = { onChangeSort(option) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) tokens.accentBlue.copy(alpha = 0.2f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (active) tokens.accentBlue else tokens.glassBorder)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) tokens.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (allDocuments.isEmpty()) {
                item {
                    NovaEmptyState(
                        title = strings.emptyLibraryTitle,
                        body = strings.emptyLibraryBody,
                        primaryActionLabel = strings.importPdf,
                        onPrimaryAction = onImportPdf,
                        secondaryActionLabel = strings.addSampleGuide,
                        onSecondaryAction = onAddSampleGuide
                    )
                }
            } else if (filteredDocs.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.noMatches,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(filteredDocs, key = { it.id }) { doc ->
                    val isSelected = doc.id in selectedIds
                    NovaDocumentCard(
                        document = doc,
                        isSelected = isSelected,
                        selectionMode = selectionMode,
                        onClick = {
                            if (selectionMode) {
                                selectedIds = if (isSelected) selectedIds - doc.id else selectedIds + doc.id
                            } else {
                                onOpenDocument(doc.id)
                            }
                        },
                        onFavoriteClick = { onToggleFavorite(doc) },
                        onMoreClick = { activeDocMenu = doc }
                    )
                }
            }
        }

        // Import FAB positioned cleanly above floating nav bar
        FloatingActionButton(
            onClick = onImportPdf,
            containerColor = tokens.accentBlue,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 104.dp)
                .testTag("library_import_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = strings.importPdf)
        }
    }

    if (showNewFolderDialog) {
        NewFolderDialog(
            onDismiss = { showNewFolderDialog = false },
            onCreate = { name, color -> onCreateFolder(name, color) }
        )
    }

    if (showMoveBulkDialog) {
        MoveToFolderDialog(
            folders = folders,
            onDismiss = { showMoveBulkDialog = false },
            onSelectFolder = { fid ->
                onMoveDocumentsToFolder(selectedIds, fid)
                selectedIds = emptySet()
                selectionMode = false
            }
        )
    }

    if (showDeleteBulkDialog) {
        DeleteConfirmDialog(
            count = selectedIds.size,
            onDismiss = { showDeleteBulkDialog = false },
            onConfirm = {
                val targets = allDocuments.filter { it.id in selectedIds }
                onDeleteDocuments(targets)
                selectedIds = emptySet()
                selectionMode = false
            }
        )
    }

    activeDocMenu?.let { doc ->
        DocumentActionsSheet(
            document = doc,
            onDismiss = { activeDocMenu = null },
            onOpenAi = { onOpenAiForDoc(doc.id) },
            onRename = { docToRename = doc },
            onMoveToFolder = { docToMove = doc },
            onShare = { sharePdfFile(context, doc) },
            onInspect = { onInspectDocument(doc.id) },
            onDelete = { docToDelete = doc }
        )
    }
    docToRename?.let { doc ->
        RenameDocumentDialog(
            currentTitle = doc.title,
            onDismiss = { docToRename = null },
            onConfirm = { onRenameDocument(doc.id, it) }
        )
    }
    docToDelete?.let { doc ->
        DeleteConfirmDialog(
            onDismiss = { docToDelete = null },
            onConfirm = { onDeleteDocuments(listOf(doc)) }
        )
    }
    docToMove?.let { doc ->
        MoveToFolderDialog(
            folders = folders,
            onDismiss = { docToMove = null },
            onSelectFolder = { fid -> onMoveDocumentsToFolder(setOf(doc.id), fid) }
        )
    }
}

@Composable
private fun NewFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Long) -> Unit
) {
    val strings = LocalNovaStrings.current
    val palette = listOf(0xFF3B82F6L, 0xFF8B5CF6L, 0xFF10B981L, 0xFFF59E0BL, 0xFFF43F5EL, 0xFF38BDF8L)
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newFolder) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(strings.folderNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_folder_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { colorHex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .clickable { selectedColor = colorHex }
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColor == colorHex) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, selectedColor); onDismiss() },
                enabled = name.isNotBlank()
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
