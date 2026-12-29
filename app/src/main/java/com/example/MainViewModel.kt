package com.example

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.datastore.PageLayoutMode
import com.example.core.datastore.ScrollDirection
import com.example.core.datastore.SortOption
import com.example.core.datastore.ThemeMode
import com.example.core.datastore.UserPreferences
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(val container: AppContainer) : ViewModel() {

    private val repo = container.documentRepository
    private val prefsStore = container.preferencesStore

    val preferences: StateFlow<UserPreferences> = prefsStore.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val allDocuments: StateFlow<List<DocumentEntity>> = repo.allDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentDocuments: StateFlow<List<DocumentEntity>> = repo.recentDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteDocuments: StateFlow<List<DocumentEntity>> = repo.favoriteDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentlyImported: StateFlow<List<DocumentEntity>> = repo.recentlyImported.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allFolders: StateFlow<List<FolderEntity>> = repo.allFolders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalPagesRead: StateFlow<Int> = repo.totalPagesRead.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val totalReadTimeSeconds: StateFlow<Long> = repo.totalReadTimeSeconds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0L
    )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _pendingOpenDocId = MutableStateFlow<Long?>(null)
    val pendingOpenDocId: StateFlow<Long?> = _pendingOpenDocId.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = prefsStore.preferences.first()
            if (!prefs.sampleGuideSeeded) {
                repo.addSampleGuide()
                prefsStore.markSampleGuideSeeded()
            }
        }
    }

    fun consumePendingOpenDoc() {
        _pendingOpenDocId.value = null
    }

    fun importPdfUri(uri: Uri, openImmediately: Boolean = false) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repo.importFromUri(uri)
            _isBusy.value = false
            result.onSuccess { doc ->
                _toastMessage.tryEmit("Imported ${doc.title}")
                if (openImmediately) _pendingOpenDocId.value = doc.id
            }.onFailure { err ->
                _toastMessage.tryEmit(err.localizedMessage ?: "Failed to import PDF")
            }
        }
    }

    fun addSampleGuide() {
        viewModelScope.launch {
            _isBusy.value = true
            repo.addSampleGuide().onSuccess {
                _toastMessage.tryEmit("Added PDF Nova Quick Guide")
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "Could not add guide")
            }
            _isBusy.value = false
        }
    }

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch { repo.toggleFavorite(doc.id, doc.isFavorite) }
    }

    fun renameDocument(docId: Long, newTitle: String) {
        viewModelScope.launch { repo.renameDocument(docId, newTitle) }
    }

    fun deleteDocument(doc: DocumentEntity) {
        viewModelScope.launch { repo.deleteDocument(doc) }
    }

    fun deleteDocuments(docs: List<DocumentEntity>) {
        viewModelScope.launch { docs.forEach { repo.deleteDocument(it) } }
    }

    fun createFolder(name: String, colorHex: Long) {
        viewModelScope.launch {
            if (name.isNotBlank()) repo.createFolder(name, colorHex)
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch { repo.deleteFolder(folder) }
    }

    fun moveDocumentsToFolder(docIds: Set<Long>, folderId: Long?) {
        viewModelScope.launch {
            docIds.forEach { repo.moveToFolder(it, folderId) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsStore.setThemeMode(mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsStore.setAppLanguage(language) }
    }

    fun setAiLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsStore.setAiLanguage(language) }
    }

    fun setScrollDirection(direction: ScrollDirection) {
        viewModelScope.launch { prefsStore.setScrollDirection(direction) }
    }

    fun setPageLayoutMode(mode: PageLayoutMode) {
        viewModelScope.launch { prefsStore.setPageLayoutMode(mode) }
    }

    fun setDefaultNightMode(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDefaultNightMode(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setKeepScreenOn(enabled) }
    }

    fun setDefaultSort(sort: SortOption) {
        viewModelScope.launch { prefsStore.setDefaultSort(sort) }
    }

    fun clearCache() {
        viewModelScope.launch {
            repo.pdfEngine.clearThumbnailCache()
            _toastMessage.tryEmit("Cache cleared")
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            repo.exportBackupJson(uri).onSuccess {
                _toastMessage.tryEmit("Backup exported successfully")
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "Backup failed")
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            repo.restoreBackupJson(uri).onSuccess { count ->
                _toastMessage.tryEmit("Restored $count items")
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "Restore failed")
            }
        }
    }

    fun showMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
