package com.example.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.DocSection
import com.example.model.WordDocumentModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TextExporter {

    suspend fun exportToTxt(
        text: String,
        baseName: String,
        context: Context
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exported_text").apply { mkdirs() }
        val safeName = sanitizeFilename(baseName)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${safeName}_$timestamp.txt")
        file.writeText(text, Charsets.UTF_8)
        file
    }

    suspend fun exportToMarkdown(
        text: String,
        baseName: String,
        context: Context
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exported_text").apply { mkdirs() }
        val safeName = sanitizeFilename(baseName)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${safeName}_$timestamp.md")

        val mdContent = buildString {
            appendLine("# $baseName")
            appendLine("*Extracted via PDF Studio 3D on ${SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date())}*")
            appendLine()
            appendLine("---")
            appendLine()
            appendLine(text)
        }
        file.writeText(mdContent, Charsets.UTF_8)
        file
    }

    suspend fun exportToDocx(
        text: String,
        baseName: String,
        context: Context
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exported_word").apply { mkdirs() }
        val safeName = sanitizeFilename(baseName)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${safeName}_$timestamp.docx")

        val sections = mutableListOf<DocSection>()
        val lines = text.lines()

        var currentParagraph = StringBuilder()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                if (currentParagraph.isNotEmpty()) {
                    sections.add(DocSection.Paragraph(currentParagraph.toString().trim()))
                    currentParagraph = StringBuilder()
                }
            } else if (trimmed.startsWith("===") || trimmed.startsWith("---") || trimmed.startsWith("###")) {
                if (currentParagraph.isNotEmpty()) {
                    sections.add(DocSection.Paragraph(currentParagraph.toString().trim()))
                    currentParagraph = StringBuilder()
                }
                sections.add(DocSection.Header(2, trimmed.replace("=", "").replace("-", "").replace("#", "").trim()))
            } else if (trimmed.startsWith("•") || trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                if (currentParagraph.isNotEmpty()) {
                    sections.add(DocSection.Paragraph(currentParagraph.toString().trim()))
                    currentParagraph = StringBuilder()
                }
                val bulletText = trimmed.removePrefix("•").removePrefix("- ").removePrefix("* ").trim()
                sections.add(DocSection.BulletList(listOf(bulletText)))
            } else {
                if (currentParagraph.isNotEmpty()) currentParagraph.append(" ")
                currentParagraph.append(trimmed)
            }
        }
        if (currentParagraph.isNotEmpty()) {
            sections.add(DocSection.Paragraph(currentParagraph.toString().trim()))
        }

        val docModel = WordDocumentModel(
            title = baseName.uppercase(Locale.US),
            subtitle = "OCR & Text Extraction Report | ${SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())}",
            sections = if (sections.isEmpty()) listOf(DocSection.Paragraph(text)) else sections
        )

        DocxConverter.convertToDocx(docModel, file)
        file
    }

    suspend fun exportToPdf(
        text: String,
        baseName: String,
        context: Context
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exported_pdf").apply { mkdirs() }
        val safeName = sanitizeFilename(baseName)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${safeName}_$timestamp.pdf")

        val pdfDoc = PdfDocument()
        val pageWidth = 595 // Standard A4 width in points
        val pageHeight = 842 // Standard A4 height in points
        val margin = 48f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val textPaint = TextPaint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 12f
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val metaPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
            isAntiAlias = true
        }

        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        // Split text by lines and wrap using StaticLayout
        val paragraphs = text.split("\n\n").filter { it.isNotBlank() }
        var currentPageNum = 1
        var currentY = margin + 50f

        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNum).create()
        var page = pdfDoc.startPage(pageInfo)
        var canvas = page.canvas

        // Draw header on first page
        fun drawPageHeader(c: android.graphics.Canvas, pNum: Int) {
            c.drawText(baseName, margin, margin + 14f, headerPaint)
            val dateStr = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date())
            c.drawText("PDF Studio 3D Text Export • $dateStr", margin, margin + 28f, metaPaint)
            c.drawLine(margin, margin + 36f, pageWidth - margin, margin + 36f, dividerPaint)
            // Footer
            c.drawLine(margin, pageHeight - margin + 10f, pageWidth - margin, pageHeight - margin + 10f, dividerPaint)
            c.drawText("Page $pNum", pageWidth - margin - 40f, pageHeight - margin + 22f, metaPaint)
            c.drawText("Exported document", margin, pageHeight - margin + 22f, metaPaint)
        }

        drawPageHeader(canvas, currentPageNum)

        for (para in paragraphs) {
            val isHeading = para.startsWith("===") || para.startsWith("---") || para.startsWith("###")
            val cleanPara = if (isHeading) {
                para.replace("=", "").replace("-", "").replace("#", "").trim()
            } else {
                para.trim()
            }

            val pPaint = if (isHeading) {
                TextPaint().apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 14f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
            } else {
                textPaint
            }

            @Suppress("DEPRECATION")
            val staticLayout = StaticLayout(
                cleanPara,
                pPaint,
                contentWidth,
                Layout.Alignment.ALIGN_NORMAL,
                1.2f,
                0f,
                false
            )

            val paraHeight = staticLayout.height + 14f

            // Check if paragraph exceeds page bottom
            if (currentY + paraHeight > pageHeight - margin - 20f) {
                pdfDoc.finishPage(page)
                currentPageNum++
                currentY = margin + 50f
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, currentPageNum).create()
                page = pdfDoc.startPage(pageInfo)
                canvas = page.canvas
                drawPageHeader(canvas, currentPageNum)
            }

            canvas.save()
            canvas.translate(margin, currentY)
            staticLayout.draw(canvas)
            canvas.restore()

            currentY += paraHeight
        }

        pdfDoc.finishPage(page)

        FileOutputStream(file).use { out ->
            pdfDoc.writeTo(out)
        }
        pdfDoc.close()
        file
    }

    fun copyToClipboard(context: Context, text: String, label: String = "Extracted Text") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share ${file.name} via"))
    }

    fun sharePlainText(context: Context, text: String, subject: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Extracted Text via"))
    }

    private fun sanitizeFilename(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40)
    }
}
