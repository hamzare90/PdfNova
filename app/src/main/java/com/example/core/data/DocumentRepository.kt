package com.example.core.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.core.database.AiMessageEntity
import com.example.core.database.AnnotationEntity
import com.example.core.database.BookmarkEntity
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.database.PdfNovaDatabase
import com.example.core.database.ReadingSessionEntity
import com.example.core.database.SignatureEntity
import com.example.core.pdf.FileFormatters
import com.example.core.pdf.PdfEngine
import com.example.core.pdf.SampleGuideGenerator
import com.example.core.signature.SignatureStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private const val TAG = "DocumentRepository"

class DocumentRepository(
    private val context: Context,
    private val db: PdfNovaDatabase,
    val pdfEngine: PdfEngine
) {
    val allDocuments: Flow<List<DocumentEntity>> = db.documentDao().observeAll()
    val recentDocuments: Flow<List<DocumentEntity>> = db.documentDao().observeRecent(10)
    val favoriteDocuments: Flow<List<DocumentEntity>> = db.documentDao().observeFavorites()
    val recentlyImported: Flow<List<DocumentEntity>> = db.documentDao().observeRecentlyImported(10)
    val allFolders: Flow<List<FolderEntity>> = db.folderDao().observeAll()
    val totalPagesRead: Flow<Int> = db.readingSessionDao().observeTotalPagesRead()
    val totalReadTimeSeconds: Flow<Long> = db.readingSessionDao().observeTotalDurationSeconds()

    fun observeDocument(id: Long): Flow<DocumentEntity?> = db.documentDao().observeById(id)
    fun observeBookmarks(docId: Long): Flow<List<BookmarkEntity>> = db.bookmarkDao().observeForDocument(docId)
    fun observeAnnotations(docId: Long): Flow<List<AnnotationEntity>> = db.annotationDao().observeForDocument(docId)
    fun observeAiMessages(docId: Long): Flow<List<AiMessageEntity>> = db.aiMessageDao().observeForDocument(docId)

    fun observeSignatures(): Flow<List<SignatureEntity>> = db.signatureDao().observeAll()

    suspend fun getDocumentById(id: Long): DocumentEntity? = db.documentDao().getById(id)
    suspend fun getAnnotationsForDocument(docId: Long): List<AnnotationEntity> = db.annotationDao().getForDocument(docId)

    private fun pdfDir(): File = File(context.filesDir, "pdfs").apply { mkdirs() }
    fun exportsDir(): File = File(context.filesDir, "exports").apply { mkdirs() }

    /**
     * Imports a PDF selected via Android Storage Access Framework (zero broad storage permissions).
     */
    suspend fun importFromUri(uri: Uri): Result<DocumentEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(uri) ?: "Document_${System.currentTimeMillis()}"
            val cleanName = FileFormatters.sanitizePdfName(displayName, "Imported PDF")
            val destFile = File(pdfDir(), "${cleanName.replace(" ", "_")}_${System.currentTimeMillis()}.pdf")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: error("Unable to read selected PDF.")

            require(destFile.exists() && destFile.length() > 0L) { "Selected file is empty." }

            registerLocalPdfFile(
                file = destFile,
                title = cleanName,
                originalUri = uri.toString(),
                author = null
            )
        }
    }

    suspend fun addSampleGuide(): Result<DocumentEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val guideFile = SampleGuideGenerator.generateGuide(context)
            registerLocalPdfFile(
                file = guideFile,
                title = "PDF Nova Quick Guide",
                originalUri = null,
                author = "PDF Nova",
                markOpened = true
            )
        }
    }

    suspend fun registerLocalPdfFile(
        file: File,
        title: String,
        originalUri: String? = null,
        author: String? = null,
        folderId: Long? = null,
        markOpened: Boolean = false
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val (pageCount, isProtected) = pdfEngine.getPageCountAndProtected(file)
        val thumbPath = if (!isProtected) pdfEngine.generateThumbnail(file, "${file.nameWithoutExtension}_${System.currentTimeMillis()}") else null
        val entity = DocumentEntity(
            title = title,
            filePath = file.absolutePath,
            originalUri = originalUri,
            thumbnailPath = thumbPath,
            folderId = folderId,
            pageCount = pageCount.coerceAtLeast(1),
            fileSizeBytes = file.length(),
            lastPage = 0,
            readingProgress = 0f,
            isPasswordProtected = isProtected,
            author = author,
            addedAt = System.currentTimeMillis(),
            lastOpenedAt = if (markOpened) System.currentTimeMillis() else null
        )
        val id = db.documentDao().insert(entity)
        entity.copy(id = id)
    }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()

    suspend fun createFolder(name: String, colorHex: Long = 0xFF3B82F6): Long =
        db.folderDao().insert(FolderEntity(name = name.trim(), colorHex = colorHex))

    suspend fun deleteFolder(folder: FolderEntity) = db.folderDao().delete(folder)

    suspend fun renameDocument(docId: Long, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isNotEmpty()) db.documentDao().rename(docId, cleaned)
    }

    suspend fun toggleFavorite(docId: Long, currentlyFavorite: Boolean) {
        db.documentDao().setFavorite(docId, !currentlyFavorite)
    }

    suspend fun moveToFolder(docId: Long, folderId: Long?) {
        db.documentDao().moveToFolder(docId, folderId)
    }

    suspend fun deleteDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        runCatching { File(doc.filePath).delete() }
        doc.thumbnailPath?.let { runCatching { File(it).delete() } }
        db.documentDao().deleteById(doc.id)
    }

    suspend fun updateReadingProgress(docId: Long, pageIndex: Int, pageCount: Int) {
        val safeCount = pageCount.coerceAtLeast(1)
        val progress = ((pageIndex + 1).toFloat() / safeCount.toFloat()).coerceIn(0f, 1f)
        db.documentDao().updateProgress(docId, pageIndex.coerceIn(0, safeCount - 1), progress)
    }

    suspend fun recordReadingSession(docId: Long, pagesViewed: Int, durationSeconds: Long) {
        if (durationSeconds < 2 && pagesViewed <= 0) return
        db.documentDao().addReadTime(docId, durationSeconds.coerceAtLeast(0L))
        db.readingSessionDao().insert(
            ReadingSessionEntity(
                documentId = docId,
                pagesViewed = pagesViewed.coerceAtLeast(0),
                durationSeconds = durationSeconds.coerceAtLeast(0L)
            )
        )
    }

    suspend fun toggleBookmark(docId: Long, pageIndex: Int, existing: BookmarkEntity?) {
        if (existing != null) {
            db.bookmarkDao().delete(existing)
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    documentId = docId,
                    pageIndex = pageIndex,
                    label = "Page ${pageIndex + 1}"
                )
            )
        }
    }

    suspend fun deleteBookmark(bookmark: BookmarkEntity) = db.bookmarkDao().delete(bookmark)

    suspend fun insertAnnotation(annotation: AnnotationEntity): Long = db.annotationDao().insert(annotation)

    /**
     * Stores a freshly drawn signature: trims the empty margins, writes the PNG and
     * records it so it can be reused on other pages and documents.
     */
    suspend fun saveSignature(bitmap: Bitmap, label: String): SignatureEntity? = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = SignatureStore.trimTransparent(bitmap)
            val file = SignatureStore.saveBitmap(context, trimmed)
                ?: error("Could not write the signature image.")
            val cleanLabel = label.trim().ifBlank { "Signature" }
            val entity = SignatureEntity(label = cleanLabel, filePath = file.absolutePath)
            val id = db.signatureDao().insert(entity)
            entity.copy(id = id)
        }.onFailure { Log.e(TAG, "Saving signature failed", it) }.getOrNull()
    }

    suspend fun markSignatureUsed(signatureId: Long) {
        runCatching { db.signatureDao().markUsed(signatureId) }
    }

    suspend fun deleteSignature(signature: SignatureEntity) = withContext(Dispatchers.IO) {
        runCatching { db.signatureDao().delete(signature) }
        runCatching { File(signature.filePath).delete() }
        Unit
    }

    suspend fun deleteAnnotationById(id: Long) = db.annotationDao().deleteById(id)

    suspend fun saveAiMessage(docId: Long, role: String, content: String, languageCode: String) {
        db.aiMessageDao().insert(
            AiMessageEntity(
                documentId = docId,
                role = role,
                content = content,
                languageCode = languageCode
            )
        )
    }

    suspend fun clearAiHistory(docId: Long) = db.aiMessageDao().clearForDocument(docId)

    /**
     * Exports metadata backup (folders, bookmarks, annotations, reading progress) as JSON via SAF.
     */
    suspend fun exportBackupJson(destinationUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject()
            root.put("version", 1)
            root.put("exportedAt", System.currentTimeMillis())

            val foldersArr = JSONArray()
            db.folderDao().getAll().forEach { f ->
                foldersArr.put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("colorHex", f.colorHex)
                })
            }
            root.put("folders", foldersArr)

            val docsArr = JSONArray()
            db.documentDao().getAll().forEach { d ->
                docsArr.put(JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("lastPage", d.lastPage)
                    put("readingProgress", d.readingProgress.toDouble())
                    put("isFavorite", d.isFavorite)
                    put("folderId", d.folderId ?: JSONObject.NULL)
                })
            }
            root.put("documents", docsArr)

            val bookmarksArr = JSONArray()
            db.bookmarkDao().getAll().forEach { b ->
                bookmarksArr.put(JSONObject().apply {
                    put("documentId", b.documentId)
                    put("pageIndex", b.pageIndex)
                    put("label", b.label)
                })
            }
            root.put("bookmarks", bookmarksArr)

            val annotationsArr = JSONArray()
            db.annotationDao().getAll().forEach { a ->
                annotationsArr.put(JSONObject().apply {
                    put("documentId", a.documentId)
                    put("pageIndex", a.pageIndex)
                    put("type", a.type)
                    put("colorArgb", a.colorArgb)
                    put("strokeWidth", a.strokeWidth.toDouble())
                    put("geometryJson", a.geometryJson)
                    put("textContent", a.textContent)
                })
            }
            root.put("annotations", annotationsArr)

            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Could not open backup destination.")
        }
    }

    suspend fun restoreBackupJson(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not read backup file.")

            val root = JSONObject(raw)
            var restoredCount = 0

            val existingFolders = db.folderDao().getAll().associateBy { it.name.lowercase() }
            val folderIdMap = mutableMapOf<Long, Long>()
            val foldersArr = root.optJSONArray("folders") ?: JSONArray()
            for (i in 0 until foldersArr.length()) {
                val obj = foldersArr.getJSONObject(i)
                val oldId = obj.getLong("id")
                val name = obj.getString("name")
                val existing = existingFolders[name.lowercase()]
                val newId = existing?.id ?: db.folderDao().insert(
                    FolderEntity(name = name, colorHex = obj.optLong("colorHex", 0xFF3B82F6))
                )
                folderIdMap[oldId] = newId
                restoredCount++
            }

            val docsByTitle = db.documentDao().getAll().associateBy { it.title.lowercase() }
            val docIdMap = mutableMapOf<Long, Long>()
            val docsArr = root.optJSONArray("documents") ?: JSONArray()
            for (i in 0 until docsArr.length()) {
                val obj = docsArr.getJSONObject(i)
                val oldId = obj.getLong("id")
                val title = obj.getString("title")
                val match = docsByTitle[title.lowercase()] ?: continue
                docIdMap[oldId] = match.id
                db.documentDao().setFavorite(match.id, obj.optBoolean("isFavorite", match.isFavorite))
                val oldFolderId = if (obj.isNull("folderId")) null else obj.getLong("folderId")
                db.documentDao().moveToFolder(match.id, oldFolderId?.let { folderIdMap[it] })
                restoredCount++
            }

            val bookmarksArr = root.optJSONArray("bookmarks") ?: JSONArray()
            for (i in 0 until bookmarksArr.length()) {
                val obj = bookmarksArr.getJSONObject(i)
                val mappedDoc = docIdMap[obj.getLong("documentId")] ?: continue
                db.bookmarkDao().insert(
                    BookmarkEntity(
                        documentId = mappedDoc,
                        pageIndex = obj.getInt("pageIndex"),
                        label = obj.optString("label", "Page ${obj.getInt("pageIndex") + 1}")
                    )
                )
                restoredCount++
            }

            val annotationsArr = root.optJSONArray("annotations") ?: JSONArray()
            for (i in 0 until annotationsArr.length()) {
                val obj = annotationsArr.getJSONObject(i)
                val mappedDoc = docIdMap[obj.getLong("documentId")] ?: continue
                db.annotationDao().insert(
                    AnnotationEntity(
                        documentId = mappedDoc,
                        pageIndex = obj.getInt("pageIndex"),
                        type = obj.getString("type"),
                        colorArgb = obj.getLong("colorArgb"),
                        strokeWidth = obj.optDouble("strokeWidth", 4.0).toFloat(),
                        geometryJson = obj.getString("geometryJson"),
                        textContent = obj.optString("textContent", "")
                    )
                )
                restoredCount++
            }

            restoredCount
        }.onFailure { Log.e(TAG, "Backup restore failed", it) }
    }

    fun newExportFile(prefix: String): File {
        val clean = FileFormatters.sanitizePdfName(prefix, "PDF_Nova_Export").replace(" ", "_")
        return File(pdfDir(), "${clean}_${System.currentTimeMillis()}.pdf")
    }
}
