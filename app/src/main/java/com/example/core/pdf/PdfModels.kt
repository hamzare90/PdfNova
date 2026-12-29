package com.example.core.pdf

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class PdfMetadata(
    val title: String,
    val author: String,
    val subject: String,
    val keywords: String,
    val creator: String,
    val producer: String,
    val creationDate: String,
    val modificationDate: String,
    val pdfVersion: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val isEncrypted: Boolean
)

@Immutable
data class TocItem(
    val title: String,
    val pageIndex: Int,
    val level: Int
)

@Immutable
data class PdfSearchHit(
    val pageIndex: Int,
    val snippet: String,
    val matchCount: Int
)

data class NormalizedPoint(val x: Float, val y: Float)

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

object AnnotationGeometry {
    fun encodePoints(points: List<NormalizedPoint>): String {
        val arr = JSONArray()
        points.forEach { p ->
            arr.put(JSONObject().apply {
                put("x", p.x.toDouble())
                put("y", p.y.toDouble())
            })
        }
        return JSONObject().apply { put("points", arr) }.toString()
    }

    fun decodePoints(json: String): List<NormalizedPoint> = runCatching {
        val arr = JSONObject(json).optJSONArray("points") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(NormalizedPoint(obj.getDouble("x").toFloat(), obj.getDouble("y").toFloat()))
            }
        }
    }.getOrDefault(emptyList())

    fun encodeRect(rect: NormalizedRect): String = JSONObject().apply {
        put("left", rect.left.toDouble())
        put("top", rect.top.toDouble())
        put("right", rect.right.toDouble())
        put("bottom", rect.bottom.toDouble())
    }.toString()

    fun decodeRect(json: String): NormalizedRect? = runCatching {
        val obj = JSONObject(json)
        if (!obj.has("left")) return null
        NormalizedRect(
            left = obj.getDouble("left").toFloat(),
            top = obj.getDouble("top").toFloat(),
            right = obj.getDouble("right").toFloat(),
            bottom = obj.getDouble("bottom").toFloat()
        )
    }.getOrNull()

    fun encodeAnchor(point: NormalizedPoint): String = JSONObject().apply {
        put("ax", point.x.toDouble())
        put("ay", point.y.toDouble())
    }.toString()

    fun decodeAnchor(json: String): NormalizedPoint? = runCatching {
        val obj = JSONObject(json)
        if (!obj.has("ax")) return null
        NormalizedPoint(obj.getDouble("ax").toFloat(), obj.getDouble("ay").toFloat())
    }.getOrNull()
}

/**
 * Where a saved signature sits on a page: the [rect] is normalized to the page
 * (0..1 of width and height, origin top-left) so it survives zoom, re-render and
 * page rotation the same way the other annotations do.
 */
data class SignaturePlacement(
    val rect: NormalizedRect,
    val signatureId: Long
)

object SignatureGeometry {
    const val MIN_WIDTH = 0.05f
    const val MIN_HEIGHT = 0.02f

    fun encode(placement: SignaturePlacement): String = JSONObject().apply {
        put("left", placement.rect.left.toDouble())
        put("top", placement.rect.top.toDouble())
        put("right", placement.rect.right.toDouble())
        put("bottom", placement.rect.bottom.toDouble())
        put("signatureId", placement.signatureId)
    }.toString()

    fun decode(json: String): SignaturePlacement? = runCatching {
        val obj = JSONObject(json)
        if (!obj.has("left") || !obj.has("right")) return null
        SignaturePlacement(
            rect = NormalizedRect(
                left = obj.getDouble("left").toFloat(),
                top = obj.getDouble("top").toFloat(),
                right = obj.getDouble("right").toFloat(),
                bottom = obj.getDouble("bottom").toFloat()
            ),
            signatureId = obj.optLong("signatureId", 0L)
        )
    }.getOrNull()

    /**
     * Keeps a dragged or resized signature inside the page and above a usable size.
     */
    fun clamp(rect: NormalizedRect): NormalizedRect {
        val width = (rect.right - rect.left).coerceAtLeast(MIN_WIDTH)
        val height = (rect.bottom - rect.top).coerceAtLeast(MIN_HEIGHT)
        val left = rect.left.coerceIn(0f, 1f - width)
        val top = rect.top.coerceIn(0f, 1f - height)
        return NormalizedRect(
            left = left,
            top = top,
            right = (left + width).coerceAtMost(1f),
            bottom = (top + height).coerceAtMost(1f)
        )
    }

    /**
     * Sensible starting spot for a freshly chosen signature: centered horizontally,
     * in the lower half of the page where signatures usually go.
     *
     * @param imageAspect width / height of the signature image.
     * @param pageAspect height / width of the page.
     */
    fun defaultPlacement(
        signatureId: Long,
        imageAspect: Float,
        pageAspect: Float = 1.414f,
        widthFraction: Float = 0.42f
    ): SignaturePlacement {
        val safeImageAspect = if (imageAspect.isFinite() && imageAspect > 0.05f) imageAspect else 4f
        val safePageAspect = if (pageAspect.isFinite() && pageAspect > 0.05f) pageAspect else 1.414f
        val width = widthFraction.coerceIn(MIN_WIDTH, 0.9f)
        // Height as a fraction of page height that keeps the image aspect intact.
        val height = (width / (safeImageAspect * safePageAspect)).coerceIn(MIN_HEIGHT, 0.9f)
        val left = ((1f - width) / 2f).coerceAtLeast(0f)
        val top = ((1f - height) * 0.68f).coerceAtLeast(0f)
        return SignaturePlacement(
            rect = NormalizedRect(left, top, left + width, top + height),
            signatureId = signatureId
        )
    }
}

object PageRangeParser {
    /**
     * Parses a 1-based page range string such as "1-3, 5, 7-9" into unique 0-based page indices.
     */
    fun parse(input: String, totalPages: Int): List<Int> {
        if (totalPages <= 0 || input.isBlank()) return emptyList()
        val result = linkedSetOf<Int>()
        input.split(',', ';').forEach { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) return@forEach
            if ('-' in trimmed) {
                val parts = trimmed.split('-', limit = 2)
                val start = parts.getOrNull(0)?.trim()?.toIntOrNull()
                val end = parts.getOrNull(1)?.trim()?.toIntOrNull()
                if (start != null && end != null) {
                    val safeStart = start.coerceIn(1, totalPages)
                    val safeEnd = end.coerceIn(1, totalPages)
                    val range = if (safeStart <= safeEnd) safeStart..safeEnd else safeStart downTo safeEnd
                    range.forEach { result.add(it - 1) }
                }
            } else {
                val page = trimmed.toIntOrNull()
                if (page != null && page in 1..totalPages) {
                    result.add(page - 1)
                }
            }
        }
        return result.toList()
    }
}

object FileFormatters {
    fun formatSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
        return String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun formatDuration(seconds: Long): String {
        val mins = seconds / 60
        return if (mins < 60) {
            "$mins min"
        } else {
            val hrs = mins / 60
            val rem = mins % 60
            if (rem == 0L) "${hrs}h" else "${hrs}h ${rem}m"
        }
    }

    fun sanitizePdfName(raw: String, fallback: String = "document"): String {
        val cleaned = raw
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF\\s_-]"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
        return cleaned.ifBlank { fallback }
    }
}
