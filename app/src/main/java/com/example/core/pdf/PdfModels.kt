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
