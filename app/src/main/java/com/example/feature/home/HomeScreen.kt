package com.example.feature.home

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.i18n.LocalNovaStrings
import com.example.core.pdf.FileFormatters
import com.example.core.ui.DeleteConfirmDialog
import com.example.core.ui.DocumentActionsSheet
import com.example.core.ui.GlassCard
import com.example.core.ui.MoveToFolderDialog
import com.example.core.ui.NovaContinueReadingCard
import com.example.core.ui.NovaDocumentCard
import com.example.core.ui.NovaEmptyState
import com.example.core.ui.NovaStatTile
import com.example.core.ui.PdfThumbnailBox
import com.example.core.ui.RenameDocumentDialog
import com.example.core.ui.sharePdfFile
import com.example.ui.theme.NovaTheme

@Composable
fun HomeScreen(
    allDocuments: List<DocumentEntity>,
    recentDocuments: List<DocumentEntity>,
    favoriteDocuments: List<DocumentEntity>,
    recentlyImported: List<DocumentEntity>,
    folders: List<FolderEntity>,
    totalPagesRead: Int,
    totalReadTimeSeconds: Long,
    onImportPdf: () -> Unit,
    onAddSampleGuide: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenAiForDoc: (Long) -> Unit,
    onOpenLibraryTab: () -> Unit,
    onOpenToolsTab: () -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onRenameDocument: (Long, String) -> Unit,
    onDeleteDocument: (DocumentEntity) -> Unit,
    onMoveToFolder: (Long, Long?) -> Unit,
    onInspectDocument: (Long) -> Unit
) {
    val strings = LocalNovaStrings.current
    val tokens = NovaTheme.tokens
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var activeDocMenu by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToRename by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToDelete by remember { mutableStateOf<DocumentEntity?>(null) }
    var docToMove by remember { mutableStateOf<DocumentEntity?>(null) }

    val totalBytes by remember(allDocuments) {
        derivedStateOf { allDocuments.sumOf { it.fileSizeBytes } }
    }
    val continueDoc = remember(recentDocuments, allDocuments) {
        recentDocuments.firstOrNull() ?: allDocuments.firstOrNull()
    }
    val searchResults by remember(searchQuery, allDocuments) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else allDocuments.filter { it.title.contains(q, ignoreCase = true) || (it.author?.contains(q, ignoreCase = true) == true) }
        }
    }

    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_nova_1798547389388) else null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Premium Brand Header + Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF070B18))
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_nova_1798547389388,
                        contentDescription = strings.appName,
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xDE060914),
                                        Color(0x880B1024),
                                        Color(0x300B1024)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color.White.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = strings.appName,
                                            tint = Color(0xFF7DD3FC),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                }
                                Surface(
                                    onClick = onOpenToolsTab,
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                                ) {
                                    Text(
                                        text = "AI Studio",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = strings.tagline,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFE2E8FF),
                                    maxLines = 2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onImportPdf,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF3B82F6),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                        modifier = Modifier.testTag("home_import_pdf_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.importPdf, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Instant Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(strings.searchHint, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = strings.searchHint, tint = tokens.accentBlue)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.close)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.glassSurfaceElevated,
                        unfocusedContainerColor = tokens.glassSurface,
                        focusedBorderColor = tokens.accentBlue,
                        unfocusedBorderColor = tokens.glassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )
            }

            if (searchQuery.isNotBlank()) {
                if (searchResults.isEmpty()) {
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
                    items(searchResults, key = { "search_${it.id}" }) { doc ->
                        NovaDocumentCard(
                            document = doc,
                            onClick = { onOpenDocument(doc.id) },
                            onFavoriteClick = { onToggleFavorite(doc) },
                            onMoreClick = { activeDocMenu = doc }
                        )
                    }
                }
            } else if (allDocuments.isEmpty()) {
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
            } else {
                // Quick Categories Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickCategoryPill(strings.all, allDocuments.size.toString(), Icons.Filled.Description, tokens.accentBlue, onOpenLibraryTab)
                        QuickCategoryPill(strings.favorites, favoriteDocuments.size.toString(), Icons.Filled.Favorite, tokens.danger, onOpenLibraryTab)
                        QuickCategoryPill(strings.recents, recentDocuments.size.toString(), Icons.Filled.Schedule, tokens.accentCyan, onOpenLibraryTab)
                        QuickCategoryPill(strings.folders, folders.size.toString(), Icons.Filled.Folder, tokens.accentViolet, onOpenLibraryTab)
                    }
                }

                // Continue Reading Spotlight
                if (continueDoc != null) {
                    item {
                        SectionHeader(title = strings.continueReading)
                        Spacer(Modifier.height(8.dp))
                        NovaContinueReadingCard(
                            document = continueDoc,
                            onClick = { onOpenDocument(continueDoc.id) },
                            onAskAi = { onOpenAiForDoc(continueDoc.id) }
                        )
                    }
                }

                // Storage & Reading Insights Grid
                item {
                    SectionHeader(title = strings.storageStats)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NovaStatTile(
                            label = strings.totalDocs,
                            value = allDocuments.size.toString(),
                            icon = Icons.Outlined.Description,
                            tint = tokens.accentBlue,
                            modifier = Modifier.weight(1f)
                        )
                        NovaStatTile(
                            label = strings.storageUsed,
                            value = FileFormatters.formatSize(totalBytes),
                            icon = Icons.Filled.Storage,
                            tint = tokens.accentViolet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NovaStatTile(
                            label = strings.totalPagesRead,
                            value = totalPagesRead.toString(),
                            icon = Icons.Filled.MenuBook,
                            tint = tokens.accentCyan,
                            modifier = Modifier.weight(1f)
                        )
                        NovaStatTile(
                            label = strings.readingTime,
                            value = FileFormatters.formatDuration(totalReadTimeSeconds),
                            icon = Icons.Filled.Schedule,
                            tint = tokens.success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Favorites Horizontal Shelf
                if (favoriteDocuments.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = strings.favoriteDocs,
                            actionLabel = strings.seeAll,
                            onAction = onOpenLibraryTab
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(favoriteDocuments, key = { "fav_${it.id}" }) { doc ->
                                CompactDocumentPosterCard(
                                    document = doc,
                                    onClick = { onOpenDocument(doc.id) }
                                )
                            }
                        }
                    }
                }

                // Recently Opened / Imported List
                val listTitle = if (recentDocuments.isNotEmpty()) strings.recentDocuments else strings.recentlyImported
                val listDocs = if (recentDocuments.isNotEmpty()) recentDocuments else recentlyImported
                item {
                    SectionHeader(
                        title = listTitle,
                        actionLabel = strings.seeAll,
                        onAction = onOpenLibraryTab
                    )
                }
                items(listDocs.take(6), key = { "recent_${it.id}" }) { doc ->
                    NovaDocumentCard(
                        document = doc,
                        onClick = { onOpenDocument(doc.id) },
                        onFavoriteClick = { onToggleFavorite(doc) },
                        onMoreClick = { activeDocMenu = doc }
                    )
                }
            }
        }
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
            onConfirm = { newTitle -> onRenameDocument(doc.id, newTitle) }
        )
    }
    docToDelete?.let { doc ->
        DeleteConfirmDialog(
            onDismiss = { docToDelete = null },
            onConfirm = { onDeleteDocument(doc) }
        )
    }
    docToMove?.let { doc ->
        MoveToFolderDialog(
            folders = folders,
            onDismiss = { docToMove = null },
            onSelectFolder = { folderId -> onMoveToFolder(doc.id, folderId) }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = NovaTheme.tokens.accentBlue)
            }
        }
    }
}

@Composable
private fun QuickCategoryPill(
    label: String,
    count: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val tokens = NovaTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = tokens.glassSurface,
        border = BorderStroke(1.dp, tokens.glassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(count, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CompactDocumentPosterCard(
    document: DocumentEntity,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.width(126.dp),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PdfThumbnailBox(
                document = document,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f),
                cornerRadius = 12.dp
            )
            Text(
                text = document.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${(document.readingProgress * 100).toInt()}% · ${document.pageCount}p",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
