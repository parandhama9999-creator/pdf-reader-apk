package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.model.PdfDocumentItem
import com.example.model.SamplePhotoItem
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** One recognised text line with its position on the page bitmap (pixels). */
data class OcrLine(val text: String, val left: Int, val top: Int, val bottom: Int) {
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val centerY: Float get() = (top + bottom) / 2f
}

object OcrEngine {

    /** Runs ML Kit once and always closes the recognizer; null on error. */
    private suspend fun runRecognizer(bitmap: Bitmap): com.google.mlkit.vision.text.Text? =
        withContext(Dispatchers.Default) {
            suspendCancellableCoroutine { continuation ->
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    recognizer.process(InputImage.fromBitmap(bitmap, 0))
                        .addOnSuccessListener { visionText ->
                            if (continuation.isActive) continuation.resume(visionText)
                        }
                        .addOnFailureListener { error ->
                            error.printStackTrace()
                            if (continuation.isActive) continuation.resume(null)
                        }
                        .addOnCompleteListener { recognizer.close() }
                } catch (e: Exception) {
                    e.printStackTrace()
                    recognizer.close()
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }

    /**
     * Runs Google ML Kit Text Recognition on a given Bitmap.
     * Returns an empty string on error or when no text is found.
     */
    suspend fun recognizeText(bitmap: Bitmap): String = runRecognizer(bitmap)?.text ?: ""

    /** Recognised lines with positions, top to bottom (used to rebuild paragraphs and tables). */
    suspend fun recognizeLines(bitmap: Bitmap): List<OcrLine> {
        val text = runRecognizer(bitmap) ?: return emptyList()
        return text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            val t = line.text.trim()
            if (t.isEmpty()) null else OcrLine(t, box.left, box.top, box.bottom)
        }.sortedWith(compareBy({ it.top }, { it.left }))
    }

    /** Renders every page of a PDF and recognises its lines (one list per page). */
    suspend fun extractLinesFromPdf(
        pdfPath: String,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): List<List<OcrLine>> = withContext(Dispatchers.IO) {
        val totalPages = PdfRendererEngine.getPageCount(pdfPath)
        (0 until totalPages).map { pageIdx ->
            onProgress(pageIdx.toFloat() / totalPages, "Reading text on page ${pageIdx + 1} of $totalPages...")
            val bmp = PdfRendererEngine.renderPage(pdfPath, pageIdx, renderScale = 2.2f)
            if (bmp == null) emptyList() else recognizeLines(bmp).also { bmp.recycle() }
        }
    }

    /**
     * Extracts text from all pages of a PDF document using page-by-page rendering and OCR.
     */
    suspend fun extractTextFromPdf(
        pdfPath: String,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): String = withContext(Dispatchers.IO) {
        val totalPages = PdfRendererEngine.getPageCount(pdfPath)
        if (totalPages <= 0) return@withContext "Error: Unable to open PDF or document has 0 pages."

        val fullTextBuilder = StringBuilder()

        for (pageIdx in 0 until totalPages) {
            val progress = (pageIdx.toFloat() / totalPages.toFloat())
            onProgress(progress, "Rendering & scanning page ${pageIdx + 1} of $totalPages...")

            val pageBitmap = PdfRendererEngine.renderPage(pdfPath, pageIdx, renderScale = 2.2f)
            if (pageBitmap != null) {
                val pageText = recognizeText(pageBitmap)
                fullTextBuilder.append("=== Page ${pageIdx + 1} of $totalPages ===\n\n")
                if (pageText.isNotBlank()) {
                    fullTextBuilder.append(pageText.trim())
                } else {
                    fullTextBuilder.append("[Page ${pageIdx + 1} contained graphical or non-text content]")
                }
                fullTextBuilder.append("\n\n")
            } else {
                fullTextBuilder.append("=== Page ${pageIdx + 1} of $totalPages ===\n\n[Failed to render page]\n\n")
            }
        }

        onProgress(1.0f, "Completed extraction of $totalPages pages!")
        fullTextBuilder.toString().trim()
    }

    /**
     * Prepares realistic sample document photos on local storage so users can test Photo to Text immediately.
     */
    suspend fun ensureSamplePhotos(context: Context): List<SamplePhotoItem> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "sample_photos").apply { mkdirs() }

        val receiptFile = File(dir, "sample_receipt.png")
        if (!receiptFile.exists()) {
            generateReceiptBitmap(receiptFile)
        }

        val memoFile = File(dir, "sample_business_memo.png")
        if (!memoFile.exists()) {
            generateBusinessMemoBitmap(memoFile)
        }

        val notesFile = File(dir, "sample_whiteboard_notes.png")
        if (!notesFile.exists()) {
            generateWhiteboardNotesBitmap(notesFile)
        }

        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())

        listOf(
            SamplePhotoItem(
                id = "sample_receipt",
                title = "Retail Store Receipt",
                description = "Point-of-sale itemized purchase slip with totals and tax",
                filePath = receiptFile.absolutePath,
                dateLabel = dateStr
            ),
            SamplePhotoItem(
                id = "sample_business_memo",
                title = "Executive Partnership Memo",
                description = "Corporate memorandum with formal headings and clauses",
                filePath = memoFile.absolutePath,
                dateLabel = dateStr
            ),
            SamplePhotoItem(
                id = "sample_whiteboard_notes",
                title = "Strategy Whiteboard Notes",
                description = "Team sprint planning agenda, action items and goals",
                filePath = notesFile.absolutePath,
                dateLabel = dateStr
            )
        )
    }

    private fun generateReceiptBitmap(targetFile: File) {
        val width = 600
        val height = 900
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Cream thermal paper background
        canvas.drawColor(Color.rgb(250, 248, 245))

        val textPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 20f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }

        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }

        val centerBoldPaint = Paint(boldPaint).apply {
            textAlign = Paint.Align.CENTER
        }

        val centerTextPaint = Paint(textPaint).apply {
            textAlign = Paint.Align.CENTER
        }

        var y = 60f
        canvas.drawText("AURORA RETAIL & CAFE", width / 2f, y, centerBoldPaint)
        y += 30f
        canvas.drawText("100 Innovation Parkway", width / 2f, y, centerTextPaint)
        y += 26f
        canvas.drawText("Cambridge, MA 02142", width / 2f, y, centerTextPaint)
        y += 26f
        canvas.drawText("Tel: (617) 555-0199", width / 2f, y, centerTextPaint)
        y += 35f
        canvas.drawText("--------------------------------", width / 2f, y, centerTextPaint)
        y += 35f

        val leftX = 40f
        val rightX = width - 40f

        val rightPaint = Paint(textPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("Order #884920", leftX, y, textPaint)
        canvas.drawText("Oct 14, 2026 14:28", rightX, y, rightPaint)
        y += 30f
        canvas.drawText("Server: Jessica M.", leftX, y, textPaint)
        canvas.drawText("Table: 04", rightX, y, rightPaint)
        y += 35f
        canvas.drawText("================================", width / 2f, y, centerTextPaint)
        y += 35f

        val items = listOf(
            Triple("Espresso Blend 12oz", "1", "$ 4.50"),
            Triple("Almond Croissant", "2", "$ 9.00"),
            Triple("Smoked Salmon Bagel", "1", "$ 12.75"),
            Triple("Matcha Green Tea Latte", "1", "$ 5.25"),
            Triple("Fresh Squeezed Orange", "1", "$ 4.00")
        )

        for (item in items) {
            canvas.drawText("${item.second}x ${item.first}", leftX, y, textPaint)
            canvas.drawText(item.third, rightX, y, rightPaint)
            y += 32f
        }

        y += 15f
        canvas.drawText("--------------------------------", width / 2f, y, centerTextPaint)
        y += 35f

        canvas.drawText("SUBTOTAL", leftX, y, textPaint)
        canvas.drawText("$ 35.50", rightX, y, rightPaint)
        y += 30f

        canvas.drawText("STATE TAX (6.25%)", leftX, y, textPaint)
        canvas.drawText("$ 2.22", rightX, y, rightPaint)
        y += 35f

        canvas.drawText("TOTAL AMOUNT", leftX, y, boldPaint)
        canvas.drawText("$ 37.72", rightX, y, rightBoldPaint)
        y += 45f

        canvas.drawText("PAID VIA VISA ENDING IN *4921", leftX, y, textPaint)
        y += 28f
        canvas.drawText("AUTH CODE: 981240 - APPROVED", leftX, y, textPaint)
        y += 45f

        canvas.drawText("THANK YOU FOR YOUR VISIT!", width / 2f, y, centerBoldPaint)
        y += 30f
        canvas.drawText("Please retain for your expense records", width / 2f, y, centerTextPaint)

        FileOutputStream(targetFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun generateBusinessMemoBitmap(targetFile: File) {
        val width = 750
        val height = 1000
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // White paper background
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subHeaderPaint = Paint().apply {
            color = Color.rgb(37, 99, 235)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val bodyPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }

        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 2f
        }

        val leftMargin = 60f
        val rightMargin = width - 60f
        var y = 80f

        canvas.drawText("APEX GLOBAL TECHNOLOGIES INC.", leftMargin, y, headerPaint)
        y += 30f
        canvas.drawText("EXECUTIVE STRATEGY MEMORANDUM", leftMargin, y, subHeaderPaint)
        y += 20f
        canvas.drawLine(leftMargin, y, rightMargin, y, linePaint)
        y += 40f

        canvas.drawText("DATE: October 18, 2026", leftMargin, y, bodyPaint)
        y += 30f
        canvas.drawText("TO: Senior Leadership Council & Department Directors", leftMargin, y, bodyPaint)
        y += 30f
        canvas.drawText("FROM: Marcus Vance, Chief Operating Officer", leftMargin, y, bodyPaint)
        y += 30f
        canvas.drawText("SUBJECT: Q4 Cloud Migration & Product Scaling Directive", leftMargin, y, bodyPaint)
        y += 25f
        canvas.drawLine(leftMargin, y, rightMargin, y, linePaint)
        y += 45f

        val paragraphs = listOf(
            "1. Purpose and Overview",
            "This memorandum formalizes our enterprise commitment to complete the hybrid-cloud transition across all European and North American regions prior to November 30, 2026.",
            "2. Key Milestones & Deliverables",
            "• Phase 1: Core Database Re-indexing completed with 99.99% operational uptime.",
            "• Phase 2: User Access Management federated with Single Sign-On across 12,000 corporate seats.",
            "• Phase 3: Zero-downtime microservices switchover scheduled for the final weekend of November.",
            "3. Resource Allocation & Next Steps",
            "All engineering managers are requested to submit team sprint capacity forecasts by Friday at 5:00 PM EST. Regular syncs will occur on Tuesday mornings at 9:00 AM.",
            "Sincerely,",
            "Marcus Vance, VP Operations"
        )

        for (para in paragraphs) {
            if (para.startsWith("1.") || para.startsWith("2.") || para.startsWith("3.")) {
                val secPaint = Paint(bodyPaint).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    color = Color.rgb(15, 23, 42)
                }
                canvas.drawText(para, leftMargin, y, secPaint)
                y += 32f
            } else if (para.startsWith("•")) {
                canvas.drawText("  $para", leftMargin, y, bodyPaint)
                y += 30f
            } else if (para == "Sincerely,") {
                y += 20f
                canvas.drawText(para, leftMargin, y, bodyPaint)
                y += 30f
            } else if (para.contains("Marcus Vance, VP Operations")) {
                val sigPaint = Paint(bodyPaint).apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    color = Color.rgb(15, 23, 42)
                }
                canvas.drawText(para, leftMargin, y, sigPaint)
                y += 30f
            } else {
                // Word wrap line roughly
                val words = para.split(" ")
                var curLine = StringBuilder()
                for (w in words) {
                    if (bodyPaint.measureText(curLine.toString() + " " + w) > (rightMargin - leftMargin)) {
                        canvas.drawText(curLine.toString(), leftMargin, y, bodyPaint)
                        y += 28f
                        curLine = StringBuilder(w)
                    } else {
                        if (curLine.isNotEmpty()) curLine.append(" ")
                        curLine.append(w)
                    }
                }
                if (curLine.isNotEmpty()) {
                    canvas.drawText(curLine.toString(), leftMargin, y, bodyPaint)
                    y += 36f
                }
            }
        }

        FileOutputStream(targetFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun generateWhiteboardNotesBitmap(targetFile: File) {
        val width = 750
        val height = 950
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Light gray whiteboard background
        canvas.drawColor(Color.rgb(245, 247, 250))

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 58, 138)
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        val blueMarker = Paint().apply {
            color = Color.rgb(29, 78, 216)
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }

        val greenMarker = Paint().apply {
            color = Color.rgb(22, 101, 52)
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }

        val redMarker = Paint().apply {
            color = Color.rgb(185, 28, 28)
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        var y = 70f
        val leftX = 50f

        canvas.drawText("[WHITEBOARD] SPRINT 42 PLANNING & RETRO", leftX, y, titlePaint)
        y += 45f

        canvas.drawText("Goal: Reduce PDF rendering latency < 80ms", leftX, y, redMarker)
        y += 40f

        canvas.drawText("TOP ARCHITECTURE PRIORITIES:", leftX, y, titlePaint.apply { textSize = 22f })
        y += 35f

        val bullets = listOf(
            "[DONE] 1. Hardware accelerated canvas drawing layer",
            "[DONE] 2. OpenXML Word & Excel builders in Kotlin",
            "[IN PROGRESS] 3. Photo & PDF to Text OCR Engine",
            "[IN PROGRESS] 4. Multi-format export pipeline (.txt, .pdf, .docx, .md)",
            "[NEXT] 5. Batch document converter queue"
        )

        for (b in bullets) {
            val p = if (b.contains("[DONE]")) greenMarker else blueMarker
            canvas.drawText(b, leftX, y, p)
            y += 34f
        }

        y += 25f
        canvas.drawText("ACTION ITEM OWNERS:", leftX, y, titlePaint)
        y += 35f

        val actions = listOf(
            "• Alex: Finalize bitmap compression for photo capture",
            "• Sarah: Test ML Kit recognition accuracy on receipts",
            "• David: Verify system share sheet permissions",
            "• Elena: Theme synchronization with 3D tactile buttons"
        )

        for (a in actions) {
            canvas.drawText(a, leftX, y, blueMarker)
            y += 32f
        }

        y += 35f
        canvas.drawText("CRITICAL DEADLINE: Friday 5PM before release build!", leftX, y, redMarker)

        FileOutputStream(targetFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
