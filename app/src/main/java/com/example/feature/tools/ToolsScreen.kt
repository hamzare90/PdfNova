package com.example.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.DocumentEntity
import com.example.core.i18n.LocalNovaStrings
import com.example.core.pdf.FileFormatters
import com.example.core.pdf.PdfMetadata
import com.example.core.ui.GlassCard
import com.example.ui.theme.NovaTheme

enum class PdfToolType {
    MERGE, SPLIT, EXTRACT, ROTATE, REORDER, METADATA, AI_PICKER
}

@Composable
fun ToolsScreen(
    allDocuments: List<DocumentEntity>,
    viewModel: ToolsViewModel,
    initialInspectDocId: Long? = null,
    onConsumeInspectDoc: () -> Unit = {},
    onOpenDocument: (Long) -> Unit,
    onOpenAiForDoc: (Long) -> Unit
) {
    val strings = LocalNovaStrings.current
    val tokens = NovaTheme.tokens
    val toolState by viewModel.state.collectAsStateWithLifecycle()
    val metadata by viewModel.inspectedMetadata.collectAsStateWithLifecycle()
    val metadataError by viewModel.metadataError.collectAsStateWithLifecycle()

    var activeTool by remember { mutableStateOf<PdfToolType?>(null) }
    var inspectPreselectId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(initialInspectDocId) {
        if (initialInspectDocId != null) {
            inspectPreselectId = initialInspectDocId
            activeTool = PdfToolType.METADATA
            allDocuments.firstOrNull { it.id == initialInspectDocId }?.let { viewModel.inspectDocument(it) }
            onConsumeInspectDoc()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.toolsTitle,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.toolsSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Highlighted AI PDF Studio Banner Card
            item {
                Surface(
                    onClick = { activeTool = PdfToolType.AI_PICKER },
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, tokens.accentViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("tool_card_ai")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF1E1B4B),
                                        Color(0xFF172554)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.accentViolet.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = strings.toolAiStudio,
                                    tint = Color(0xFFD8B4FE),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    strings.toolAiStudio,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    strings.toolAiStudioDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFC7D2FE)
                                )
                            }
                        }
                    }
                }
            }

            val tools = listOf(
                Triple(PdfToolType.MERGE, Icons.AutoMirrored.Filled.CallMerge, tokens.accentBlue) to (strings.toolMerge to strings.toolMergeDesc),
                Triple(PdfToolType.SPLIT, Icons.AutoMirrored.Filled.CallSplit, tokens.accentCyan) to (strings.toolSplit to strings.toolSplitDesc),
                Triple(PdfToolType.EXTRACT, Icons.Filled.ContentCopy, tokens.success) to (strings.toolExtract to strings.toolExtractDesc),
                Triple(PdfToolType.ROTATE, Icons.AutoMirrored.Filled.RotateRight, tokens.warning) to (strings.toolRotate to strings.toolRotateDesc),
                Triple(PdfToolType.REORDER, Icons.Filled.SwapVert, tokens.accentViolet) to (strings.toolReorder to strings.toolReorderDesc),
                Triple(PdfToolType.METADATA, Icons.Filled.Info, tokens.accentBlue) to (strings.toolMetadata to strings.toolMetadataDesc)
            )

            items(tools, key = { it.first.first.name }) { (meta, copy) ->
                val (type, icon, tint) = meta
                val (title, desc) = copy
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("tool_card_${type.name.lowercase()}"),
                    cornerRadius = 22.dp,
                    onClick = {
                        viewModel.resetState()
                        activeTool = type
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    activeTool?.let { tool ->
        PdfToolSheet(
            tool = tool,
            documents = allDocuments,
            preselectedDocId = inspectPreselectId,
            toolState = toolState,
            metadata = metadata,
            metadataError = metadataError,
            onDismiss = {
                activeTool = null
                inspectPreselectId = null
                viewModel.resetState()
            },
            onMerge = { docs, name -> viewModel.mergeDocuments(docs, name) },
            onSplitExtract = { doc, range, name -> viewModel.splitOrExtract(doc, range, name) },
            onRotate = { doc, deg, range, name -> viewModel.rotateDocument(doc, deg, range, name) },
            onReorder = { doc, order, name -> viewModel.reorderDocument(doc, order, name) },
            onInspect = { doc -> viewModel.inspectDocument(doc) },
            onOpenDocument = { id ->
                activeTool = null
                viewModel.resetState()
                onOpenDocument(id)
            },
            onOpenAi = { id ->
                activeTool = null
                onOpenAiForDoc(id)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfToolSheet(
    tool: PdfToolType,
    documents: List<DocumentEntity>,
    preselectedDocId: Long?,
    toolState: ToolExecutionState,
    metadata: PdfMetadata?,
    metadataError: String?,
    onDismiss: () -> Unit,
    onMerge: (List<DocumentEntity>, String) -> Unit,
    onSplitExtract: (DocumentEntity, String, String) -> Unit,
    onRotate: (DocumentEntity, Int, String, String) -> Unit,
    onReorder: (DocumentEntity, List<Int>, String) -> Unit,
    onInspect: (DocumentEntity) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenAi: (Long) -> Unit
) {
    val strings = LocalNovaStrings.current
    val tokens = NovaTheme.tokens

    var selectedSingleDoc by remember(preselectedDocId, documents) {
        mutableStateOf(
            preselectedDocId?.let { id -> documents.firstOrNull { it.id == id } } ?: documents.firstOrNull()
        )
    }
    val mergeSelection = remember { mutableStateListOf<DocumentEntity>() }
    var outputName by remember(tool) { mutableStateOf("") }
    var rangeInput by remember(tool) { mutableStateOf("1-2") }
    var rotateDegrees by remember { mutableIntStateOf(90) }
    val pageOrder = remember(selectedSingleDoc) {
        mutableStateListOf<Int>().apply {
            val count = selectedSingleDoc?.pageCount ?: 0
            addAll(0 until count.coerceAtMost(80))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val title = when (tool) {
                PdfToolType.MERGE -> strings.toolMerge
                PdfToolType.SPLIT -> strings.toolSplit
                PdfToolType.EXTRACT -> strings.toolExtract
                PdfToolType.ROTATE -> strings.toolRotate
                PdfToolType.REORDER -> strings.toolReorder
                PdfToolType.METADATA -> strings.toolMetadata
                PdfToolType.AI_PICKER -> strings.toolAiStudio
            }
            Text(title, style = MaterialTheme.typography.headlineSmall)

            if (documents.isEmpty()) {
                Text(strings.emptyLibraryBody, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }

            if (toolState is ToolExecutionState.Success) {
                GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tokens.success, modifier = Modifier.size(36.dp))
                        Text(strings.toolSuccess, style = MaterialTheme.typography.titleMedium)
                        Text(toolState.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { onOpenDocument(toolState.outputDoc.id) }) { Text("Open PDF") }
                            OutlinedButton(onClick = onDismiss) { Text(strings.done) }
                        }
                    }
                }
                return@Column
            }

            when (tool) {
                PdfToolType.MERGE -> {
                    Text(strings.toolSelectPdfs, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    documents.forEach { doc ->
                        val picked = mergeSelection.any { it.id == doc.id }
                        Surface(
                            onClick = {
                                if (picked) mergeSelection.removeAll { it.id == doc.id } else mergeSelection.add(doc)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) tokens.accentBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (picked) tokens.accentBlue else tokens.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(doc.title, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(
                                    if (picked) "#${mergeSelection.indexOfFirst { it.id == doc.id } + 1}" else "${doc.pageCount}p",
                                    color = if (picked) tokens.accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = outputName,
                        onValueChange = { outputName = it },
                        label = { Text(strings.toolOutputName) },
                        placeholder = { Text("Merged Document") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onMerge(mergeSelection.toList(), outputName) },
                        enabled = mergeSelection.size >= 2 && toolState !is ToolExecutionState.Working,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (toolState is ToolExecutionState.Working) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(strings.toolExecute)
                    }
                }

                PdfToolType.SPLIT, PdfToolType.EXTRACT -> {
                    DocPickerList(documents, selectedSingleDoc) { selectedSingleDoc = it }
                    OutlinedTextField(
                        value = rangeInput,
                        onValueChange = { rangeInput = it },
                        label = { Text(strings.toolRangeHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = outputName,
                        onValueChange = { outputName = it },
                        label = { Text(strings.toolOutputName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { selectedSingleDoc?.let { onSplitExtract(it, rangeInput, outputName) } },
                        enabled = selectedSingleDoc != null && toolState !is ToolExecutionState.Working,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (toolState is ToolExecutionState.Working) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(strings.toolExecute)
                    }
                }

                PdfToolType.ROTATE -> {
                    DocPickerList(documents, selectedSingleDoc) { selectedSingleDoc = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(90 to "+90°", 180 to "180°", -90 to "-90°").forEach { (deg, lbl) ->
                            FilterChip(
                                selected = rotateDegrees == deg,
                                onClick = { rotateDegrees = deg },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = rangeInput,
                        onValueChange = { rangeInput = it },
                        label = { Text("Pages (empty = all)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { selectedSingleDoc?.let { onRotate(it, rotateDegrees, rangeInput.trim(), outputName) } },
                        enabled = selectedSingleDoc != null && toolState !is ToolExecutionState.Working,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (toolState is ToolExecutionState.Working) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(strings.toolExecute)
                    }
                }

                PdfToolType.REORDER -> {
                    DocPickerList(documents, selectedSingleDoc) { selectedSingleDoc = it }
                    Text("Reorder pages (first ${pageOrder.size} pages):", style = MaterialTheme.typography.labelLarge)
                    pageOrder.forEachIndexed { idx, originalPage ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${strings.pageLabel} ${originalPage + 1}", style = MaterialTheme.typography.bodyMedium)
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val tmp = pageOrder[idx - 1]
                                                pageOrder[idx - 1] = pageOrder[idx]
                                                pageOrder[idx] = tmp
                                            }
                                        },
                                        enabled = idx > 0
                                    ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                                    IconButton(
                                        onClick = {
                                            if (idx < pageOrder.lastIndex) {
                                                val tmp = pageOrder[idx + 1]
                                                pageOrder[idx + 1] = pageOrder[idx]
                                                pageOrder[idx] = tmp
                                            }
                                        },
                                        enabled = idx < pageOrder.lastIndex
                                    ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { selectedSingleDoc?.let { onReorder(it, pageOrder.toList(), outputName) } },
                        enabled = selectedSingleDoc != null && toolState !is ToolExecutionState.Working,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (toolState is ToolExecutionState.Working) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(strings.toolExecute)
                    }
                }

                PdfToolType.METADATA -> {
                    DocPickerList(documents, selectedSingleDoc) { doc ->
                        selectedSingleDoc = doc
                        onInspect(doc)
                    }
                    LaunchedEffect(selectedSingleDoc) {
                        selectedSingleDoc?.let { onInspect(it) }
                    }
                    if (metadataError != null) {
                        Text(metadataError, color = tokens.danger)
                    } else if (metadata != null) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetaRow("Title", metadata.title)
                                MetaRow("Author", metadata.author)
                                MetaRow("Subject", metadata.subject)
                                MetaRow("Creator", metadata.creator)
                                MetaRow("Producer", metadata.producer)
                                MetaRow("PDF Version", metadata.pdfVersion)
                                MetaRow("Pages", metadata.pageCount.toString())
                                MetaRow("File Size", FileFormatters.formatSize(metadata.fileSizeBytes))
                                MetaRow("Created", metadata.creationDate)
                                MetaRow("Modified", metadata.modificationDate)
                                MetaRow("Encrypted", if (metadata.isEncrypted) "Yes" else "No")
                            }
                        }
                    }
                }

                PdfToolType.AI_PICKER -> {
                    Text(strings.aiNoDocumentSelected, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    documents.forEach { doc ->
                        Surface(
                            onClick = { onOpenAi(doc.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = tokens.accentViolet)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text("${doc.pageCount} ${strings.pages}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            if (toolState is ToolExecutionState.Error) {
                Text(toolState.message, color = tokens.danger, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DocPickerList(
    documents: List<DocumentEntity>,
    selected: DocumentEntity?,
    onSelect: (DocumentEntity) -> Unit
) {
    val tokens = NovaTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        documents.take(8).forEach { doc ->
            val active = selected?.id == doc.id
            Surface(
                onClick = { onSelect(doc) },
                shape = RoundedCornerShape(14.dp),
                color = if (active) tokens.accentBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, if (active) tokens.accentBlue else tokens.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(doc.title, modifier = Modifier.weight(1f), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    Text("${doc.pageCount}p", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        HorizontalDivider(color = NovaTheme.tokens.glassBorder, modifier = Modifier.padding(top = 4.dp))
    }
}
