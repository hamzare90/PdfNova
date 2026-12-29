package com.example

import androidx.compose.ui.unit.LayoutDirection
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.stringsFor
import com.example.core.pdf.AnnotationGeometry
import com.example.core.pdf.FileFormatters
import com.example.core.pdf.NormalizedPoint
import com.example.core.pdf.NormalizedRect
import com.example.core.pdf.PageRangeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PdfNovaUnitTests {

    @Test
    fun pageRangeParser_handlesRangesAndSingles() {
        val result = PageRangeParser.parse("1-3, 5, 8-10", totalPages = 12)
        assertEquals(listOf(0, 1, 2, 4, 7, 8, 9), result)
    }

    @Test
    fun pageRangeParser_clampsOutOfBoundsAndDeduplicates() {
        val result = PageRangeParser.parse("0-2, 2, 50, 4-3", totalPages = 5)
        assertEquals(listOf(0, 1, 3, 2), result)
    }

    @Test
    fun pageRangeParser_returnsEmptyForBlankOrInvalid() {
        assertTrue(PageRangeParser.parse("", totalPages = 5).isEmpty())
        assertTrue(PageRangeParser.parse("abc", totalPages = 5).isEmpty())
        assertTrue(PageRangeParser.parse("1-3", totalPages = 0).isEmpty())
    }

    @Test
    fun annotationGeometry_roundTripsPointsRectAndAnchor() {
        val pts = listOf(NormalizedPoint(0.1f, 0.2f), NormalizedPoint(0.8f, 0.9f))
        val encodedPts = AnnotationGeometry.encodePoints(pts)
        val decodedPts = AnnotationGeometry.decodePoints(encodedPts)
        assertEquals(2, decodedPts.size)
        assertEquals(0.1f, decodedPts[0].x, 0.001f)
        assertEquals(0.9f, decodedPts[1].y, 0.001f)

        val rect = NormalizedRect(0.15f, 0.25f, 0.65f, 0.45f)
        val decodedRect = AnnotationGeometry.decodeRect(AnnotationGeometry.encodeRect(rect))
        assertNotNull(decodedRect)
        assertEquals(0.15f, decodedRect!!.left, 0.001f)
        assertEquals(0.45f, decodedRect.bottom, 0.001f)

        val anchor = NormalizedPoint(0.5f, 0.33f)
        val decodedAnchor = AnnotationGeometry.decodeAnchor(AnnotationGeometry.encodeAnchor(anchor))
        assertNotNull(decodedAnchor)
        assertEquals(0.5f, decodedAnchor!!.x, 0.001f)
    }

    @Test
    fun fileFormatters_formatSizesDurationsAndSanitizeArabicNames() {
        assertEquals("512 B", FileFormatters.formatSize(512))
        assertEquals("2.0 KB", FileFormatters.formatSize(2048))
        assertEquals("1.5 MB", FileFormatters.formatSize((1.5 * 1024 * 1024).toLong()))
        assertEquals("45 min", FileFormatters.formatDuration(45 * 60))
        assertEquals("2h 15m", FileFormatters.formatDuration(135 * 60))
        assertEquals("تقرير المشروع", FileFormatters.sanitizePdfName("تقرير المشروع.pdf"))
        assertEquals("My Report", FileFormatters.sanitizePdfName("My:Report*.pdf"))
    }

    @Test
    fun localization_supportsArabicRtlEnglishAndFrench() {
        assertEquals(LayoutDirection.Rtl, AppLanguage.ARABIC.layoutDirection)
        assertEquals(LayoutDirection.Ltr, AppLanguage.ENGLISH.layoutDirection)
        assertEquals(LayoutDirection.Ltr, AppLanguage.FRENCH.layoutDirection)

        assertEquals("الرئيسية", stringsFor(AppLanguage.ARABIC).navHome)
        assertEquals("Home", stringsFor(AppLanguage.ENGLISH).navHome)
        assertEquals("Accueil", stringsFor(AppLanguage.FRENCH).navHome)
    }
}
