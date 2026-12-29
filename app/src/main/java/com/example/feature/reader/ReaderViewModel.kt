package com.example.feature.reader

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.ai.AiQuickAction
import com.example.core.ai.AiStreamEvent
import com.example.core.database.AiMessageEntity
import com.example.core.database.AnnotationEntity
import com.example.core.database.AnnotationType
import com.example.core.database.BookmarkEntity
import com.example.core.database.DocumentEntity
import com.example.core.database.SignatureEntity
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.PdfMetadata
import com.example.core.pdf.PdfOpenResult
import com.example.core.pdf.PdfSearchHit
import com.example.core.pdf.NormalizedRect
import com.example.core.pdf.SignatureGeometry
import com.example.core.pdf.SignaturePlacement
import com.example.core.pdf.TocItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface ReaderOpenUiState {
    data object Loading : ReaderOpenUiState
    data class Ready(val document: DocumentEntity, val renderFile: File, val pageCount: Int) : ReaderOpenUiState
    data class PasswordRequired(val document: DocumentEntity, val wrongAttempt: Boolean = false) : ReaderOpenUiState
    data class Error(val message: String) : ReaderOpenUiState
}

sealed interface AiPanelState {
    data object Idle : AiPanelState
    data object Extracting : AiPanelState
    data class Streaming(val partialText: String) : AiPanelState
    data class Error(val message: String) : AiPanelState
}

private sealed interface UndoAction {
    data class Added(val annotation: AnnotationEntity) : UndoAction
}

class ReaderViewModel(
    private val container: AppContainer,
    private val docId: Long
) : ViewModel() {

    private val repo = container.documentRepository
    private val pdfEngine = repo.pdfEngine
    private val aiRepo = container.aiRepository

    private val _openState = MutableStateFlow<ReaderOpenUiState>(ReaderOpenUiState.Loading)
    val openState: StateFlow<ReaderOpenUiState> = _openState.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = repo.observeBookmarks(docId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val annotations: StateFlow<List<AnnotationEntity>> = repo.observeAnnotations(docId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiMessages: StateFlow<List<AiMessageEntity>> = repo.observeAiMessages(docId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val signatures: StateFlow<List<SignatureEntity>> = repo.observeSignatures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _exportedFile = MutableStateFlow<File?>(null)
    val exportedFile: StateFlow<File?> = _exportedFile.asStateFlow()

    private val _toc = MutableStateFlow<List<TocItem>>(emptyList())
    val toc: StateFlow<List<TocItem>> = _toc.asStateFlow()

    private val _metadata = MutableStateFlow<PdfMetadata?>(null)
    val metadata: StateFlow<PdfMetadata?> = _metadata.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PdfSearchHit>>(emptyList())
    val searchResults: StateFlow<List<PdfSearchHit>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _aiState = MutableStateFlow<AiPanelState>(AiPanelState.Idle)
    val aiState: StateFlow<AiPanelState> = _aiState.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast = _toast.asSharedFlow()

    private val undoStack = ArrayDeque<UndoAction>()
    private val redoStack = ArrayDeque<UndoAction>()

    private var activePassword: String? = null
    private var cachedExtractedText: String? = null
    private var activeRenderFile: File? = null
    private var activeDocument: DocumentEntity? = null
    private var sessionStartMillis: Long = System.currentTimeMillis()
    private val visitedPages = mutableSetOf<Int>()
    private var lastSavedPage: Int = 0
    private var aiJob: Job? = null

    init {
        openDocument(password = null)
    }

    fun openDocument(password: String? = null) {
        viewModelScope.launch {
            _openState.value = ReaderOpenUiState.Loading
            val doc = repo.getDocumentById(docId)
            if (doc == null) {
                _openState.value = ReaderOpenUiState.Error("Document not found.")
                return@launch
            }
            activeDocument = doc
            activePassword = password
            lastSavedPage = doc.lastPage
            visitedPages.add(doc.lastPage)
            sessionStartMillis = System.currentTimeMillis()

            when (val res = pdfEngine.prepareForReading(File(doc.filePath), password)) {
                is PdfOpenResult.Ready -> {
                    activeRenderFile = res.renderFile
                    _openState.value = ReaderOpenUiState.Ready(doc, res.renderFile, res.pageCount)
                    repo.updateReadingProgress(doc.id, doc.lastPage.coerceIn(0, (res.pageCount - 1).coerceAtLeast(0)), res.pageCount)
                    // Load TOC and metadata quietly in background
                    launch { _toc.value = pdfEngine.extractTableOfContents(File(doc.filePath), password) }
                    launch { _metadata.value = pdfEngine.inspectMetadata(File(doc.filePath), password).getOrNull() }
                }
                PdfOpenResult.PasswordRequired -> {
                    _openState.value = ReaderOpenUiState.PasswordRequired(doc, wrongAttempt = false)
                }
                is PdfOpenResult.WrongPassword -> {
                    _openState.value = ReaderOpenUiState.PasswordRequired(doc, wrongAttempt = true)
                }
                is PdfOpenResult.Error -> {
                    _openState.value = ReaderOpenUiState.Error(res.message)
                }
            }
        }
    }

    suspend fun renderPage(pageIndex: Int, widthPx: Int): Bitmap? {
        val file = activeRenderFile ?: return null
        return pdfEngine.renderPage(file, pageIndex, widthPx)
    }

    fun onPageVisible(pageIndex: Int, pageCount: Int) {
        visitedPages.add(pageIndex)
        if (pageIndex != lastSavedPage) {
            lastSavedPage = pageIndex
            viewModelScope.launch {
                repo.updateReadingProgress(docId, pageIndex, pageCount)
            }
        }
    }

    fun toggleBookmark(pageIndex: Int) {
        viewModelScope.launch {
            val existing = bookmarks.value.firstOrNull { it.pageIndex == pageIndex }
            repo.toggleBookmark(docId, pageIndex, existing)
            _toast.tryEmit(if (existing != null) "Bookmark removed" else "Bookmarked Page ${pageIndex + 1}")
        }
    }

    fun searchInPdf(query: String) {
        val doc = activeDocument ?: return
        viewModelScope.launch {
            _isSearching.value = true
            _searchResults.value = pdfEngine.searchInDocument(File(doc.filePath), query, activePassword)
            _isSearching.value = false
        }
    }

    fun addAnnotation(
        pageIndex: Int,
        type: AnnotationType,
        colorArgb: Long,
        geometryJson: String,
        strokeWidth: Float = 4f,
        textContent: String = ""
    ) {
        viewModelScope.launch {
            val entity = AnnotationEntity(
                documentId = docId,
                pageIndex = pageIndex,
                type = type.name,
                colorArgb = colorArgb,
                strokeWidth = strokeWidth,
                geometryJson = geometryJson,
                textContent = textContent
            )
            val newId = repo.insertAnnotation(entity)
            undoStack.addLast(UndoAction.Added(entity.copy(id = newId)))
            redoStack.clear()
            updateUndoRedoFlags()
        }
    }

    fun undoAnnotation() {
        val action = undoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            when (action) {
                is UndoAction.Added -> {
                    repo.deleteAnnotationById(action.annotation.id)
                    redoStack.addLast(action)
                }
            }
            updateUndoRedoFlags()
        }
    }

    fun redoAnnotation() {
        val action = redoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            when (action) {
                is UndoAction.Added -> {
                    val newId = repo.insertAnnotation(action.annotation.copy(id = 0L))
                    undoStack.addLast(UndoAction.Added(action.annotation.copy(id = newId)))
                }
            }
            updateUndoRedoFlags()
        }
    }

    private fun updateUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun exportAnnotatedPdf() {
        val doc = activeDocument ?: return
        viewModelScope.launch {
            val list = repo.getAnnotationsForDocument(docId)
            val outFile = repo.newExportFile("${doc.title}_annotated")
            pdfEngine.exportAnnotatedPdf(File(doc.filePath), list, outFile, activePassword)
                .onSuccess {
                    repo.registerLocalPdfFile(outFile, "${doc.title} (Annotated)")
                    _exportedFile.value = outFile
                    _toast.tryEmit("Exported PDF to Library")
                }
                .onFailure {
                    _toast.tryEmit(it.localizedMessage ?: "Export failed")
                }
        }
    }

    fun consumeExportedFile() {
        _exportedFile.value = null
    }

    /**
     * Persists a drawn signature and hands the stored entity back so the reader can
     * start placing it right away.
     */
    fun saveSignature(bitmap: Bitmap, label: String, onSaved: (SignatureEntity?) -> Unit) {
        viewModelScope.launch {
            val saved = repo.saveSignature(bitmap, label)
            onSaved(saved)
        }
    }

    fun deleteSignature(signature: SignatureEntity) {
        viewModelScope.launch { repo.deleteSignature(signature) }
    }

    /**
     * Drops a saved signature onto a page. The placement rect is stored normalized so
     * the stamp lands in the same spot at every zoom level and in the exported PDF.
     */
    fun placeSignature(pageIndex: Int, signature: SignatureEntity, rect: NormalizedRect) {
        val placement = SignaturePlacement(rect = SignatureGeometry.clamp(rect), signatureId = signature.id)
        viewModelScope.launch { repo.markSignatureUsed(signature.id) }
        addAnnotation(
            pageIndex = pageIndex,
            type = AnnotationType.SIGNATURE,
            colorArgb = 0xFF111827L,
            geometryJson = SignatureGeometry.encode(placement),
            strokeWidth = 0f,
            textContent = signature.filePath
        )
    }

    fun signatureImageAspect(signature: SignatureEntity): Float =
        com.example.core.signature.SignatureStore.imageAspect(signature.filePath)

    fun runAiQuickAction(action: AiQuickAction, language: AppLanguage) {
        val doc = activeDocument ?: return
        val prompt = aiRepo.buildQuickPrompt(action, doc.title, language)
        askAi(prompt, language)
    }

    fun askAi(question: String, language: AppLanguage) {
        val doc = activeDocument ?: return
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            repo.saveAiMessage(docId, "user", trimmed, language.code)
            val docText = cachedExtractedText ?: run {
                _aiState.value = AiPanelState.Extracting
                val extracted = pdfEngine.extractText(File(doc.filePath), activePassword).getOrElse { "" }
                cachedExtractedText = extracted
                extracted
            }
            val history = aiMessages.value.takeLast(6).map { it.role to it.content }
            _aiState.value = AiPanelState.Streaming("")

            aiRepo.streamDocumentReply(
                docTitle = doc.title,
                extractedText = docText,
                userQuestion = trimmed,
                language = language,
                history = history
            ).collect { event ->
                when (event) {
                    is AiStreamEvent.Delta -> _aiState.value = AiPanelState.Streaming(event.accumulated)
                    is AiStreamEvent.Done -> {
                        repo.saveAiMessage(docId, "model", event.finalText, language.code)
                        _aiState.value = AiPanelState.Idle
                    }
                    is AiStreamEvent.Error -> {
                        _aiState.value = AiPanelState.Error(event.message)
                    }
                }
            }
        }
    }

    fun clearAiChat() {
        viewModelScope.launch {
            repo.clearAiHistory(docId)
            _aiState.value = AiPanelState.Idle
        }
    }

    fun dismissAiError() {
        if (_aiState.value is AiPanelState.Error) _aiState.value = AiPanelState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        val elapsedSeconds = ((System.currentTimeMillis() - sessionStartMillis) / 1000L).coerceAtLeast(0L)
        val pages = visitedPages.size
        if (elapsedSeconds >= 2 || pages > 0) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                repo.recordReadingSession(docId, pages, elapsedSeconds)
            }
        }
    }

    class Factory(private val container: AppContainer, private val docId: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReaderViewModel(container, docId) as T
        }
    }
}
