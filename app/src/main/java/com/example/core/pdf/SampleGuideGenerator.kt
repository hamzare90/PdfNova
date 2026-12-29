package com.example.core.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a real, multi-page PDF Nova Quick Guide stored in app files so users can immediately
 * test rendering, zooming, search, annotations, bookmarks, PDF studio tools, and multilingual AI.
 */
object SampleGuideGenerator {

    suspend fun generateGuide(context: Context): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val outputFile = File(dir, "PDF_Nova_Quick_Guide.pdf")

        val doc = PdfDocument()
        val pageW = 595 // A4 points
        val pageH = 842

        // Page 1: Cover
        drawCoverPage(doc, pageW, pageH)
        // Page 2: Core Reading Architecture
        drawArticlePage(
            doc, pageW, pageH, 2,
            chapter = "CHAPTER 01",
            title = "Precision Reading Experience",
            body = "PDF Nova delivers a responsive, hardware-friendly document engine designed for modern high-refresh OLED displays such as the Samsung Galaxy S23.\n\n" +
                "• Smooth Vertical & Horizontal Scrolling: Switch effortlessly between continuous document flow and crisp single-page navigation directly from the reader toolbar.\n\n" +
                "• Adaptive Zoom: Double-tap any section for instant 2.2x magnification or pinch smoothly up to 4.5x for technical schematics, charts, and fine print.\n\n" +
                "• Memory Efficiency: Pages render asynchronously through Android PdfRenderer backed by an intelligent LRU bitmap cache so large books remain fluid without exhausting RAM.\n\n" +
                "• Night Reading & Brightness: Reduce glare late at night with the inverted optical filter and independent in-reader brightness control."
        )
        // Page 3: Annotation & Editing Studio
        drawArticlePage(
            doc, pageW, pageH, 3,
            chapter = "CHAPTER 02",
            title = "Markup, Annotation & PDF Studio",
            body = "Every annotation is stored cleanly in your local Room database with full undo and redo support, then burned permanently onto exported PDFs on demand.\n\n" +
                "1. Highlight, Underline & Strikethrough: Drag across key passages in five curated accent colors.\n\n" +
                "2. Freehand Ink & Text Labels: Sketch diagrams or place crisp labels anywhere on a page.\n\n" +
                "3. Sticky Notes: Pin concise commentary without obscuring underlying text.\n\n" +
                "4. On-Device PDF Tools: Merge multiple documents, split by custom page ranges (e.g., 1-3, 5), extract chapters, permanently rotate pages, and reorder sequences offline."
        )
        // Page 4: Multilingual Arabic RTL Showcase
        drawArticlePage(
            doc, pageW, pageH, 4,
            chapter = "الفصل الثالث · CHAPTER 03",
            title = "دعم متكامل للغة العربية واللغات المتعددة",
            body = "يوفر تطبيق PDF Nova تجربة قراءة وإدارة مستندات مصممة بعناية مع دعم كامل لاتجاه القراءة من اليمين إلى اليسار (RTL) وخط Cairo الحديث.\n\n" +
                "يمكنك التبديل الفوري بين الإنجليزية والعربية والفرنسية من شاشة الإعدادات مع تكيّف الواجهة بالكامل بسلاسة.\n\n" +
                "أمثلة على استخدام المساعد الذكي:\n" +
                "• تلخيص المستندات الطويلة واستخراج الأفكار الرئيسية.\n" +
                "• شرح الفقرات العلمية والقانونية بلغة واضحة.\n" +
                "• إنشاء ملاحظات دراسية منظمة للاستعداد للامتحانات.\n\n" +
                "Search tip: Try searching inside this PDF for \"Gemini\", \"RTL\", or \"Galaxy\"."
        )
        // Page 5: French Multilingual Section
        drawArticlePage(
            doc, pageW, pageH, 5,
            chapter = "CHAPITRE 04",
            title = "Intelligence Documentaire & Confidentialité",
            body = "PDF Nova adopte une architecture hors ligne prioritaire (Offline-First) respectueuse de la confidentialité de vos documents.\n\n" +
                "• Zéro permission de stockage étendue : Les fichiers PDF sont importés via le Storage Access Framework (SAF) natif d'Android.\n\n" +
                "• Assistant IA Gemini intégré : Lorsque vous le demandez explicitement, l'assistant analyse le texte extrait localement pour résumer le contenu, expliquer un passage complexe ou préparer des fiches d'étude en français, arabe ou anglais.\n\n" +
                "• Sauvegarde transparente : Exportez et restaurez les métadonnées de votre bibliothèque, vos dossiers, signets et annotations en toute sécurité."
        )
        // Page 6: Quick Reference Summary
        drawArticlePage(
            doc, pageW, pageH, 6,
            chapter = "SUMMARY",
            title = "Keyboard & Gesture Quick Reference",
            body = "Key Facts for Testing PDF Nova AI Assistant:\n\n" +
                "• App Name: PDF Nova\n" +
                "• Storage Engine: Room Database + DataStore Preferences\n" +
                "• PDF Rendering: Android PdfRenderer + PDFBox-Android\n" +
                "• AI Engine: Firebase AI Logic (Gemini 4 Hydrogen with Gemini 3.5 Flash-Lite fallback)\n" +
                "• Supported Interface Languages: English (LTR), Arabic (RTL), French (LTR)\n" +
                "• Document Protection: Supports unlocking password-protected PDF files and viewing detailed PDF metadata.\n\n" +
                "Open the Nova AI button inside the Reader to generate a live summary, extract key points, or ask questions about any chapter in this guide."
        )

        FileOutputStream(outputFile).use { out -> doc.writeTo(out) }
        doc.close()
        outputFile
    }

    private fun drawCoverPage(doc: PdfDocument, w: Int, h: Int) {
        val pageInfo = PdfDocument.PageInfo.Builder(w, h, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#060914"), Color.parseColor("#111A3D"), Color.parseColor("#2A1B59")),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Geometric frosted glass card motif
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 120, 165, 255)
        }
        c.drawRoundRect(RectF(56f, 240f, w - 56f, 520f), 28f, 28f, cardPaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 138, 180, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        c.drawRoundRect(RectF(56f, 240f, w - 56f, 520f), 28f, 28f, borderPaint)

        // Accent pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B82F6") }
        c.drawRoundRect(RectF(92f, 282f, 252f, 314f), 16f, 16f, pillPaint)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        c.drawText("WELCOME GUIDE · V1.0", 108f, 303f, pillText)

        // Main Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("PDF Nova", 92f, 392f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8C7F0")
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        c.drawText("Precision PDF Reading, Annotation,", 92f, 434f, subPaint)
        c.drawText("On-Device Studio & Multilingual AI", 92f, 462f, subPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8C9AC7")
            textSize = 13f
        }
        c.drawText("English · العربية (RTL) · Français", 92f, h - 72f, footerPaint)
        c.drawText("6 Pages · Interactive Reference Document", w - 310f, h - 72f, footerPaint)

        doc.finishPage(page)
    }

    private fun drawArticlePage(
        doc: PdfDocument,
        w: Int,
        h: Int,
        pageNumber: Int,
        chapter: String,
        title: String,
        body: String
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(w, h, pageNumber).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        c.drawColor(Color.parseColor("#F8FAFF"))

        // Top accent bar
        val barPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                Color.parseColor("#2563EB"),
                Color.parseColor("#7C3AED"),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), 8f, barPaint)

        val chapterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        c.drawText(chapter, 54f, 78f, chapterPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E152E")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, w - 108)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.1f)
            .build()
        c.save()
        c.translate(54f, 98f)
        titleLayout.draw(c)
        c.restore()

        val dividerY = 98f + titleLayout.height + 18f
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#DCE4F7")
            strokeWidth = 1.5f
        }
        c.drawLine(54f, dividerY, w - 54f, dividerY, dividerPaint)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#243052")
            textSize = 14.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyLayout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, w - 108)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1.25f)
            .build()
        c.save()
        c.translate(54f, dividerY + 26f)
        bodyLayout.draw(c)
        c.restore()

        val footerLinePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        c.drawLine(54f, h - 62f, w - 54f, h - 62f, footerLinePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 11f
        }
        c.drawText("PDF Nova Quick Guide", 54f, h - 40f, footerPaint)
        c.drawText("Page $pageNumber of 6", w - 122f, h - 40f, footerPaint)

        doc.finishPage(page)
    }
}
