package com.example.core.signature

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * File handling for reusable signatures: the PNG files live in the app's private
 * storage and are only referenced from the Room table by path.
 */
object SignatureStore {

    private const val TAG = "SignatureStore"
    private const val ALPHA_THRESHOLD = 12

    fun signaturesDir(context: Context): File = File(context.filesDir, "signatures").apply { mkdirs() }

    fun newSignatureFile(context: Context, timestamp: Long = System.currentTimeMillis()): File =
        File(signaturesDir(context), "signature_$timestamp.png")

    /**
     * Writes [bitmap] as a transparent PNG and returns the file, or null when the write failed.
     */
    fun saveBitmap(context: Context, bitmap: Bitmap, timestamp: Long = System.currentTimeMillis()): File? {
        val target = newSignatureFile(context, timestamp)
        return runCatching {
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            target
        }.onFailure { Log.w(TAG, "Could not save signature PNG", it) }.getOrNull()
    }

    fun loadBitmap(path: String): Bitmap? = runCatching {
        if (path.isBlank()) return null
        BitmapFactory.decodeFile(path)
    }.getOrNull()

    /** Width / height of the stored signature, used to keep the first placement undistorted. */
    fun imageAspect(path: String): Float {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(path, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) return 4f
        return options.outWidth.toFloat() / options.outHeight.toFloat()
    }

    /**
     * Crops away the empty margins around the ink so the saved signature only takes
     * up the space it needs when it is placed on a page.
     */
    fun trimTransparent(bitmap: Bitmap, paddingPx: Int = 16): Bitmap {
        if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap
        var left = bitmap.width
        var top = bitmap.height
        var right = -1
        var bottom = -1
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
            for (x in 0 until bitmap.width) {
                if ((row[x] ushr 24) > ALPHA_THRESHOLD) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < left || bottom < top) return bitmap

        val safeLeft = (left - paddingPx).coerceAtLeast(0)
        val safeTop = (top - paddingPx).coerceAtLeast(0)
        val safeRight = (right + paddingPx).coerceAtMost(bitmap.width - 1)
        val safeBottom = (bottom + paddingPx).coerceAtMost(bitmap.height - 1)
        val width = safeRight - safeLeft + 1
        val height = safeBottom - safeTop + 1
        if (width <= 0 || height <= 0) return bitmap
        if (width == bitmap.width && height == bitmap.height) return bitmap

        val cropped = Bitmap.createBitmap(bitmap, safeLeft, safeTop, width, height)
        if (cropped !== bitmap) bitmap.recycle()
        return cropped
    }

    /**
     * Renders normalized strokes (0..1 coordinates inside the pad) into a transparent
     * bitmap, which is what gets trimmed and stored.
     */
    fun renderStrokes(
        strokes: List<List<Pair<Float, Float>>>,
        widthPx: Int = 1400,
        heightPx: Int = 560,
        strokeWidth: Float = 9f,
        inkColor: Int = Color.BLACK
    ): Bitmap {
        val safeWidth = widthPx.coerceIn(200, 4000)
        val safeHeight = heightPx.coerceIn(120, 4000)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        if (strokes.isEmpty()) return bitmap
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { stroke ->
            if (stroke.size < 2) {
                // A single tap still leaves a dot.
                if (stroke.size == 1) {
                    val (x, y) = stroke.first()
                    canvas.drawCircle(x * safeWidth, y * safeHeight, strokeWidth / 2f, paint)
                }
                return@forEach
            }
            val path = Path()
            path.moveTo(stroke.first().first * safeWidth, stroke.first().second * safeHeight)
            stroke.drop(1).forEach { (x, y) -> path.lineTo(x * safeWidth, y * safeHeight) }
            canvas.drawPath(path, paint)
        }
        return bitmap
    }

    /** Smallest bounding rectangle helper kept for the export preview and tests. */
    fun contentBounds(bitmap: Bitmap): Rect {
        var left = bitmap.width
        var top = bitmap.height
        var right = -1
        var bottom = -1
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
            for (x in 0 until bitmap.width) {
                if ((row[x] ushr 24) > ALPHA_THRESHOLD) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < left || bottom < top) return Rect(0, 0, 0, 0)
        return Rect(left, top, right + 1, bottom + 1)
    }
}
