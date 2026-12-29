package com.example.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.database.DocumentEntity
import com.example.core.pdf.PageRangeParser
import com.example.core.pdf.PdfMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface ToolExecutionState {
    data object Idle : ToolExecutionState
    data object Working : ToolExecutionState
    data class Success(val outputDoc: DocumentEntity, val summary: String) : ToolExecutionState
    data class Error(val message: String) : ToolExecutionState
}

class ToolsViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.documentRepository
    private val engine = repo.pdfEngine

    private val _state = MutableStateFlow<ToolExecutionState>(ToolExecutionState.Idle)
    val state: StateFlow<ToolExecutionState> = _state.asStateFlow()

    private val _inspectedMetadata = MutableStateFlow<PdfMetadata?>(null)
    val inspectedMetadata: StateFlow<PdfMetadata?> = _inspectedMetadata.asStateFlow()

    private val _metadataError = MutableStateFlow<String?>(null)
    val metadataError: StateFlow<String?> = _metadataError.asStateFlow()

    fun resetState() {
        _state.value = ToolExecutionState.Idle
    }

    fun mergeDocuments(docs: List<DocumentEntity>, outputName: String) {
        viewModelScope.launch {
            if (docs.size < 2) {
                _state.value = ToolExecutionState.Error("Select at least 2 PDF files to merge.")
                return@launch
            }
            _state.value = ToolExecutionState.Working
            val files = docs.map { File(it.filePath) }
            val outFile = repo.newExportFile(outputName.ifBlank { "Merged_Document" })
            engine.mergePdfs(files, outFile)
                .onSuccess { pages ->
                    val saved = repo.registerLocalPdfFile(
                        file = outFile,
                        title = outputName.ifBlank { "Merged Document" },
                        markOpened = true
                    )
                    _state.value = ToolExecutionState.Success(saved, "Merged ${docs.size} PDFs ($pages pages).")
                }
                .onFailure {
                    _state.value = ToolExecutionState.Error(it.localizedMessage ?: "Merge failed.")
                }
        }
    }

    fun splitOrExtract(doc: DocumentEntity, rangeText: String, outputName: String) {
        viewModelScope.launch {
            val indices = PageRangeParser.parse(rangeText, doc.pageCount)
            if (indices.isEmpty()) {
                _state.value = ToolExecutionState.Error("Enter a valid page range (e.g. 1-3, 5) within 1-${doc.pageCount}.")
                return@launch
            }
            _state.value = ToolExecutionState.Working
            val outFile = repo.newExportFile(outputName.ifBlank { "${doc.title}_extracted" })
            engine.extractOrSplitPages(File(doc.filePath), indices, outFile)
                .onSuccess { pages ->
                    val saved = repo.registerLocalPdfFile(
                        file = outFile,
                        title = outputName.ifBlank { "${doc.title} (Pages $rangeText)" },
                        markOpened = true
                    )
                    _state.value = ToolExecutionState.Success(saved, "Created $pages-page PDF.")
                }
                .onFailure {
                    _state.value = ToolExecutionState.Error(it.localizedMessage ?: "Extraction failed.")
                }
        }
    }

    fun rotateDocument(doc: DocumentEntity, degrees: Int, rangeText: String, outputName: String) {
        viewModelScope.launch {
            val targets = if (rangeText.isBlank()) null else {
                val parsed = PageRangeParser.parse(rangeText, doc.pageCount).toSet()
                if (parsed.isEmpty()) {
                    _state.value = ToolExecutionState.Error("Invalid page range for rotation.")
                    return@launch
                }
                parsed
            }
            _state.value = ToolExecutionState.Working
            val outFile = repo.newExportFile(outputName.ifBlank { "${doc.title}_rotated" })
            engine.rotatePages(File(doc.filePath), degrees, targets, outFile)
                .onSuccess { pages ->
                    val saved = repo.registerLocalPdfFile(
                        file = outFile,
                        title = outputName.ifBlank { "${doc.title} (Rotated)" },
                        markOpened = true
                    )
                    _state.value = ToolExecutionState.Success(saved, "Rotated PDF saved ($pages pages).")
                }
                .onFailure {
                    _state.value = ToolExecutionState.Error(it.localizedMessage ?: "Rotation failed.")
                }
        }
    }

    fun reorderDocument(doc: DocumentEntity, newOrder0Based: List<Int>, outputName: String) {
        viewModelScope.launch {
            if (newOrder0Based.isEmpty()) {
                _state.value = ToolExecutionState.Error("No pages to reorder.")
                return@launch
            }
            _state.value = ToolExecutionState.Working
            val outFile = repo.newExportFile(outputName.ifBlank { "${doc.title}_reordered" })
            engine.reorderPages(File(doc.filePath), newOrder0Based, outFile)
                .onSuccess { pages ->
                    val saved = repo.registerLocalPdfFile(
                        file = outFile,
                        title = outputName.ifBlank { "${doc.title} (Reordered)" },
                        markOpened = true
                    )
                    _state.value = ToolExecutionState.Success(saved, "Reordered $pages pages successfully.")
                }
                .onFailure {
                    _state.value = ToolExecutionState.Error(it.localizedMessage ?: "Reorder failed.")
                }
        }
    }

    fun inspectDocument(doc: DocumentEntity, password: String? = null) {
        viewModelScope.launch {
            _metadataError.value = null
            _inspectedMetadata.value = null
            engine.inspectMetadata(File(doc.filePath), password)
                .onSuccess { _inspectedMetadata.value = it }
                .onFailure { _metadataError.value = it.localizedMessage ?: "Unable to read metadata." }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ToolsViewModel(container) as T
        }
    }
}
