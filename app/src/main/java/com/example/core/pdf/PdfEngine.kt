package com.example.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import android.util.LruCache
import com.example.core.database.AnnotationEntity
import com.example.core.database.AnnotationType
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val TAG = "PdfEngine"

sealed class PdfOpenResult {
    data class Ready(val renderFile: File, val pageCount: Int, val isPasswordProtected: Boolean) : PdfOpenResult()
    data object PasswordRequired : PdfOpenResult()
    data class WrongPassword(val message: String) : PdfOpenResult()
    data class Error(val message: String) : PdfOpenResult()
}

class PdfEngine(private val context: Context) {

    private val renderMutex = Mutex()
    private val maxCacheKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(8_192, 65_536)

    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun clearMemoryCache() {
        bitmapCache.evictAll()
    }

    suspend fun clearThumbnailCache(): Long = withContext(Dispatchers.IO) {
        clearMemoryCache()
        val thumbDir = File(context.filesDir, "thumbnails")
        var freed = 0L
        if (thumbDir.exists()) {
            thumbDir.listFiles()?.forEach { file ->
                freed += file.length()
                file.delete()
            }
        }
        freed
    }

    /**
     * Checks if a PDF is readable by PdfRenderer, or detects password protection via PDFBox.
     */
    suspend fun prepareForReading(file: File, password: String? = null): PdfOpenResult = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) {
            return@withContext PdfOpenResult.Error("PDF file is missing or empty.")
        }

        // Fast path: try native PdfRenderer directly when no password was explicitly provided.
        if (password == null) {
            val fastCount = runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { it.pageCount }
                }
            }
            if (fastCount.isSuccess) {
                return@withContext PdfOpenResult.Ready(file, fastCount.getOrThrow(), isPasswordProtected = false)
            }
        }

        // Fallback: inspect with PDFBox (handles encrypted PDFs and clearer error messages).
        try {
            val doc = if (password.isNullOrEmpty()) {
                PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
            }
            doc.use { pdDoc ->
                val count = pdDoc.numberOfPages
                if (pdDoc.isEncrypted) {
                    val decryptedDir = File(context.cacheDir, "decrypted").apply { mkdirs() }
                    val unlockedFile = File(decryptedDir, "unlocked_${file.name.hashCode()}.pdf")
                    pdDoc.isAllSecurityToBeRemoved = true
                    pdDoc.save(unlockedFile)
                    return@withContext PdfOpenResult.Ready(unlockedFile, count, isPasswordProtected = true)
                }
                return@withContext PdfOpenResult.Ready(file, count, isPasswordProtected = false)
            }
        } catch (e: InvalidPasswordException) {
            return@withContext if (password.isNullOrEmpty()) {
                PdfOpenResult.PasswordRequired
            } else {
                PdfOpenResult.WrongPassword("Incorrect password.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open PDF: ${file.name}", e)
            return@withContext PdfOpenResult.Error(e.localizedMessage ?: "Unsupported or corrupted PDF.")
        }
    }

    /**
     * Renders a single page safely using PdfRenderer with LRU caching and memory awareness.
     */
    suspend fun renderPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val safeWidth = targetWidthPx.coerceIn(240, 2200)
        val cacheKey = "${file.absolutePath}|${file.lastModified()}|$pageIndex|$safeWidth"
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        renderMutex.withLock {
            bitmapCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withContext cached
            }
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                            val width = safeWidth
                            val height = (safeWidth * aspect).toInt().coerceIn(240, 3200)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(AndroidColor.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmapCache.put(cacheKey, bitmap)
                            return@withContext bitmap
                        }
                    }
                }
            } catch (oom: OutOfMemoryError) {
                Log.e(TAG, "OOM rendering page $pageIndex, clearing cache", oom)
                bitmapCache.evictAll()
                return@withContext null
            } catch (e: Exception) {
                Log.e(TAG, "Error rendering page $pageIndex", e)
                return@withContext null
            }
        }
    }

    suspend fun getPageCountAndProtected(file: File): Pair<Int, Boolean> = withContext(Dispatchers.IO) {
        val fast = runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        }
        if (fast.isSuccess) return@withContext Pair(fast.getOrThrow(), false)

        return@withContext try {
            PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                Pair(doc.numberOfPages, doc.isEncrypted)
            }
        } catch (_: InvalidPasswordException) {
            Pair(0, true)
        } catch (_: Exception) {
            Pair(0, false)
        }
    }

    suspend fun generateThumbnail(pdfFile: File, docKey: String): String? = withContext(Dispatchers.IO) {
        val thumbDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
        val thumbFile = File(thumbDir, "thumb_$docKey.jpg")
        try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@withContext null
                    renderer.openPage(0).use { page ->
                        val width = 360
                        val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                        val height = (width * aspect).toInt().coerceIn(280, 640)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        FileOutputStream(thumbFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        bitmap.recycle()
                        return@withContext thumbFile.absolutePath
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Thumbnail generation skipped for ${pdfFile.name}: ${e.message}")
            return@withContext null
        }
    }

    suspend fun inspectMetadata(file: File, password: String? = null): Result<PdfMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = if (password.isNullOrEmpty()) {
                PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
            }
            doc.use { pd ->
                val info = pd.documentInformation
                PdfMetadata(
                    title = info?.title?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension,
                    author = info?.author?.takeIf { it.isNotBlank() } ?: "—",
                    subject = info?.subject?.takeIf { it.isNotBlank() } ?: "—",
                    keywords = info?.keywords?.takeIf { it.isNotBlank() } ?: "—",
                    creator = info?.creator?.takeIf { it.isNotBlank() } ?: "—",
                    producer = info?.producer?.takeIf { it.isNotBlank() } ?: "—",
                    creationDate = formatCalendar(info?.creationDate),
                    modificationDate = formatCalendar(info?.modificationDate),
                    pdfVersion = "PDF ${pd.version}",
                    pageCount = pd.numberOfPages,
                    fileSizeBytes = file.length(),
                    isEncrypted = pd.isEncrypted
                )
            }
        }
    }

    private fun formatCalendar(cal: Calendar?): String {
        if (cal == null) return "—"
        return runCatching { dateFormatter.format(cal.time) }.getOrDefault("—")
    }

    suspend fun extractTableOfContents(file: File, password: String? = null): List<TocItem> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = if (password.isNullOrEmpty()) {
                PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
            }
            doc.use { pd ->
                val root = pd.documentCatalog.documentOutline ?: return@use emptyList()
                val items = mutableListOf<TocItem>()
                collectOutline(pd, root, 0, items)
                items
            }
        }.getOrDefault(emptyList())
    }

    private fun collectOutline(doc: PDDocument, node: PDOutlineNode, level: Int, out: MutableList<TocItem>) {
        var current: PDOutlineItem? = node.firstChild
        while (current != null && out.size < 200) {
            val title = current.title?.trim().orEmpty()
            val pageIndex = runCatching {
                val dest = current.destination
                if (dest is PDPageDestination) {
                    dest.retrievePageNumber()
                } else {
                    val page = current.findDestinationPage(doc)
                    if (page != null) doc.pages.indexOf(page) else -1
                }
            }.getOrDefault(-1)
            if (title.isNotBlank() && pageIndex >= 0) {
                out.add(TocItem(title = title, pageIndex = pageIndex, level = level))
            }
            collectOutline(doc, current, level + 1, out)
            current = current.nextSibling
        }
    }

    suspend fun extractText(
        file: File,
        password: String? = null,
        maxChars: Int = 28_000,
        startPage1Based: Int? = null,
        endPage1Based: Int? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = if (password.isNullOrEmpty()) {
                PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
            }
            doc.use { pd ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    if (startPage1Based != null) startPage = startPage1Based.coerceIn(1, pd.numberOfPages)
                    if (endPage1Based != null) endPage = endPage1Based.coerceIn(1, pd.numberOfPages)
                }
                val text = stripper.getText(pd).trim()
                if (text.length > maxChars) text.take(maxChars) else text
            }
        }
    }

    suspend fun searchInDocument(
        file: File,
        query: String,
        password: String? = null
    ): List<PdfSearchHit> = withContext(Dispatchers.IO) {
        val needle = query.trim()
        if (needle.isEmpty()) return@withContext emptyList()
        runCatching {
            val doc = if (password.isNullOrEmpty()) {
                PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
            }
            doc.use { pd ->
                val hits = mutableListOf<PdfSearchHit>()
                val lowerNeedle = needle.lowercase(Locale.getDefault())
                val stripper = PDFTextStripper().apply { sortByPosition = true }
                for (page1 in 1..pd.numberOfPages) {
                    stripper.startPage = page1
                    stripper.endPage = page1
                    val pageText = stripper.getText(pd).replace(Regex("\\s+"), " ").trim()
                    if (pageText.isEmpty()) continue
                    val lower = pageText.lowercase(Locale.getDefault())
                    var idx = lower.indexOf(lowerNeedle)
                    if (idx < 0) continue
                    var count = 0
                    val firstIdx = idx
                    while (idx >= 0) {
                        count++
                        idx = lower.indexOf(lowerNeedle, idx + lowerNeedle.length)
                    }
                    val snippetStart = (firstIdx - 42).coerceAtLeast(0)
                    val snippetEnd = (firstIdx + lowerNeedle.length + 68).coerceAtMost(pageText.length)
                    val prefix = if (snippetStart > 0) "…" else ""
                    val suffix = if (snippetEnd < pageText.length) "…" else ""
                    hits.add(
                        PdfSearchHit(
                            pageIndex = page1 - 1,
                            snippet = "$prefix${pageText.substring(snippetStart, snippetEnd)}$suffix",
                            matchCount = count
                        )
                    )
                    if (hits.size >= 120) break
                }
                hits
            }
        }.getOrDefault(emptyList())
    }

    suspend fun mergePdfs(inputFiles: List<File>, outputFile: File): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(inputFiles.size >= 2) { "Select at least two PDF files to merge." }
            val merger = PDFMergerUtility()
            merger.destinationFileName = outputFile.absolutePath
            inputFiles.forEach { merger.addSource(it) }
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
            PDDocument.load(outputFile, MemoryUsageSetting.setupTempFileOnly()).use { it.numberOfPages }
        }
    }

    suspend fun extractOrSplitPages(
        inputFile: File,
        pageIndices0Based: List<Int>,
        outputFile: File,
        password: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(pageIndices0Based.isNotEmpty()) { "No valid pages selected." }
            val src = if (password.isNullOrEmpty()) {
                PDDocument.load(inputFile, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(inputFile, password, MemoryUsageSetting.setupTempFileOnly())
            }
            src.use { sourceDoc ->
                PDDocument().use { outDoc ->
                    pageIndices0Based.forEach { idx ->
                        if (idx in 0 until sourceDoc.numberOfPages) {
                            outDoc.importPage(sourceDoc.getPage(idx))
                        }
                    }
                    require(outDoc.numberOfPages > 0) { "No valid pages matched the range." }
                    outDoc.save(outputFile)
                    outDoc.numberOfPages
                }
            }
        }
    }

    suspend fun rotatePages(
        inputFile: File,
        degreesDelta: Int,
        targetPages0Based: Set<Int>?,
        outputFile: File,
        password: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val src = if (password.isNullOrEmpty()) {
                PDDocument.load(inputFile, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(inputFile, password, MemoryUsageSetting.setupTempFileOnly())
            }
            src.use { doc ->
                for (i in 0 until doc.numberOfPages) {
                    if (targetPages0Based == null || i in targetPages0Based) {
                        val page = doc.getPage(i)
                        page.rotation = ((page.rotation + degreesDelta) % 360 + 360) % 360
                    }
                }
                doc.save(outputFile)
                doc.numberOfPages
            }
        }
    }

    suspend fun reorderPages(
        inputFile: File,
        newOrder0Based: List<Int>,
        outputFile: File,
        password: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        extractOrSplitPages(inputFile, newOrder0Based, outputFile, password)
    }

    /**
     * Burns all saved annotations (highlights, underlines, strikes, freehand ink, text, sticky notes)
     * directly into a new exported PDF file using Android Canvas overlays for full Unicode/Arabic fidelity.
     */
    suspend fun exportAnnotatedPdf(
        inputFile: File,
        annotations: List<AnnotationEntity>,
        outputFile: File,
        password: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val src = if (password.isNullOrEmpty()) {
                PDDocument.load(inputFile, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(inputFile, password, MemoryUsageSetting.setupTempFileOnly())
            }
            val byPage = annotations.groupBy { it.pageIndex }
            src.use { doc ->
                if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
                for ((pageIndex, pageAnnotations) in byPage) {
                    if (pageIndex !in 0 until doc.numberOfPages) continue
                    val page = doc.getPage(pageIndex)
                    val box = page.mediaBox
                    val isRotated = page.rotation % 180 != 0
                    val pageW = if (isRotated) box.height else box.width
                    val pageH = if (isRotated) box.width else box.height
                    val bmpW = 1240
                    val bmpH = (bmpW * (pageH / pageW)).toInt().coerceIn(400, 2200)
                    val overlay = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(overlay)
                    drawAnnotationsOnCanvas(canvas, bmpW.toFloat(), bmpH.toFloat(), pageAnnotations)

                    val pdImage = LosslessFactory.createFromImage(doc, overlay)
                    PDPageContentStream(
                        doc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { cs ->
                        cs.drawImage(pdImage, box.lowerLeftX, box.lowerLeftY, box.width, box.height)
                    }
                    overlay.recycle()
                }
                doc.save(outputFile)
                doc.numberOfPages
            }
        }
    }

    private fun drawAnnotationsOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        annotations: List<AnnotationEntity>
    ) {
        annotations.forEach { ann ->
            val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: return@forEach
            val baseColor = ann.colorArgb.toInt()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = baseColor
                strokeWidth = (ann.strokeWidth * (width / 400f)).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            when (type) {
                AnnotationType.HIGHLIGHT -> {
                    val rect = AnnotationGeometry.decodeRect(ann.geometryJson) ?: return@forEach
                    paint.style = Paint.Style.FILL
                    paint.alpha = 95
                    canvas.drawRoundRect(
                        RectF(rect.left * width, rect.top * height, rect.right * width, rect.bottom * height),
                        10f, 10f, paint
                    )
                }
                AnnotationType.UNDERLINE -> {
                    val rect = AnnotationGeometry.decodeRect(ann.geometryJson) ?: return@forEach
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (width * 0.0045f).coerceAtLeast(4f)
                    val y = rect.bottom * height
                    canvas.drawLine(rect.left * width, y, rect.right * width, y, paint)
                }
                AnnotationType.STRIKETHROUGH -> {
                    val rect = AnnotationGeometry.decodeRect(ann.geometryJson) ?: return@forEach
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (width * 0.0045f).coerceAtLeast(4f)
                    val y = ((rect.top + rect.bottom) / 2f) * height
                    canvas.drawLine(rect.left * width, y, rect.right * width, y, paint)
                }
                AnnotationType.DRAW -> {
                    val pts = AnnotationGeometry.decodePoints(ann.geometryJson)
                    if (pts.size < 2) return@forEach
                    paint.style = Paint.Style.STROKE
                    val path = Path()
                    path.moveTo(pts.first().x * width, pts.first().y * height)
                    pts.drop(1).forEach { p -> path.lineTo(p.x * width, p.y * height) }
                    canvas.drawPath(path, paint)
                }
                AnnotationType.TEXT -> {
                    val anchor = AnnotationGeometry.decodeAnchor(ann.geometryJson) ?: return@forEach
                    if (ann.textContent.isBlank()) return@forEach
                    paint.style = Paint.Style.FILL
                    paint.textSize = (width * 0.032f).coerceAtLeast(24f)
                    canvas.drawText(ann.textContent, anchor.x * width, anchor.y * height, paint)
                }
                AnnotationType.SIGNATURE -> {
                    val placement = SignatureGeometry.decode(ann.geometryJson) ?: return@forEach
                    val signatureBitmap = runCatching { BitmapFactory.decodeFile(ann.textContent) }.getOrNull()
                        ?: return@forEach
                    val r = placement.rect
                    val dst = RectF(r.left * width, r.top * height, r.right * width, r.bottom * height)
                    if (dst.width() > 0f && dst.height() > 0f) {
                        canvas.drawBitmap(signatureBitmap, null, dst, null)
                    }
                    signatureBitmap.recycle()
                }
                AnnotationType.NOTE -> {
                    val anchor = AnnotationGeometry.decodeAnchor(ann.geometryJson) ?: return@forEach
                    val x = anchor.x * width
                    val y = anchor.y * height
                    val r = width * 0.022f
                    paint.style = Paint.Style.FILL
                    paint.alpha = 230
                    canvas.drawRoundRect(RectF(x - r, y - r, x + r, y + r), 12f, 12f, paint)
                    if (ann.textContent.isNotBlank()) {
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.argb(235, 16, 23, 51)
                            style = Paint.Style.FILL
                        }
                        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.WHITE
                            textSize = (width * 0.022f).coerceAtLeast(18f)
                        }
                        val label = ann.textContent.take(36)
                        val tw = textPaint.measureText(label)
                        val boxRect = RectF(x + r + 8f, y - r, (x + r + tw + 30f).coerceAtMost(width - 12f), y + r)
                        canvas.drawRoundRect(boxRect, 10f, 10f, bgPaint)
                        canvas.drawText(label, boxRect.left + 12f, y + textPaint.textSize / 3f, textPaint)
                    }
                }
            }
        }
    }
}
