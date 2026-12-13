package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.model.PageAnnotation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfRendererEngine {

    suspend fun getPageCount(filePath: String): Int = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext 0
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            renderer.pageCount
        } catch (e: Exception) {
            e.printStackTrace()
            0
        } finally {
            renderer?.close()
            pfd?.close()
        }
    }

    suspend fun renderPage(
        filePath: String,
        pageIndex: Int,
        renderScale: Float = 1.8f
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null

            page = renderer.openPage(pageIndex)
            val width = (page.width * renderScale).toInt().coerceAtLeast(1)
            val height = (page.height * renderScale).toInt().coerceAtLeast(1)

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE) // Ensure clean background

            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            page?.close()
            renderer?.close()
            pfd?.close()
        }
    }

    suspend fun exportEditedPdf(
        originalFilePath: String,
        pageAnnotations: Map<Int, List<PageAnnotation>>,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        val originalFile = File(originalFilePath)
        if (!originalFile.exists()) return@withContext false

        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val outputPdf = PdfDocument()

        try {
            pfd = ParcelFileDescriptor.open(originalFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val totalPages = renderer.pageCount

            for (pageIdx in 0 until totalPages) {
                val origPage = renderer.openPage(pageIdx)
                val baseWidth = origPage.width
                val baseHeight = origPage.height

                // Render high-res base image
                val renderScale = 2.0f
                val bmpWidth = (baseWidth * renderScale).toInt()
                val bmpHeight = (baseHeight * renderScale).toInt()
                val pageBmp = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                val bmpCanvas = Canvas(pageBmp)
                bmpCanvas.drawColor(Color.WHITE)
                origPage.render(pageBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                origPage.close()

                // Now start a page in output PDF
                val pageInfo = PdfDocument.PageInfo.Builder(baseWidth, baseHeight, pageIdx + 1).create()
                val newPage = outputPdf.startPage(pageInfo)
                val canvas = newPage.canvas

                // Draw base page scaled down to PDF page points
                val srcRect = android.graphics.Rect(0, 0, bmpWidth, bmpHeight)
                val dstRect = RectF(0f, 0f, baseWidth.toFloat(), baseHeight.toFloat())
                val bmpPaint = Paint().apply { isFilterBitmap = true }
                canvas.drawBitmap(pageBmp, srcRect, dstRect, bmpPaint)

                // Overlay user annotations for this page
                val annotations = pageAnnotations[pageIdx] ?: emptyList()
                for (ann in annotations) {
                    drawAnnotationOnCanvas(canvas, ann, baseWidth.toFloat(), baseHeight.toFloat())
                }

                outputPdf.finishPage(newPage)
                pageBmp.recycle()
            }

            FileOutputStream(outputFile).use { out ->
                outputPdf.writeTo(out)
            }
            outputPdf.close()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            outputPdf.close()
            false
        } finally {
            renderer?.close()
            pfd?.close()
        }
    }

    private fun drawAnnotationOnCanvas(
        canvas: Canvas,
        ann: PageAnnotation,
        pageWidth: Float,
        pageHeight: Float
    ) {
        when (ann) {
            is PageAnnotation.Stroke -> {
                if (ann.points.size < 2) return
                val paint = Paint().apply {
                    color = ann.colorHex.toInt()
                    strokeWidth = ann.strokeWidth * pageWidth   // stored relative to page width
                    style = Paint.Style.STROKE
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    isAntiAlias = true
                    if (ann.isHighlighter) {
                        alpha = 100 // Translucent highlighter
                    }
                }
                val path = Path()
                val p0 = ann.points[0]
                path.moveTo(p0.x * pageWidth, p0.y * pageHeight)
                for (i in 1 until ann.points.size) {
                    val pt = ann.points[i]
                    path.lineTo(pt.x * pageWidth, pt.y * pageHeight)
                }
                canvas.drawPath(path, paint)
            }

            is PageAnnotation.Text -> {
                val paint = Paint().apply {
                    color = ann.colorHex.toInt()
                    textSize = ann.fontSizeSp * 1.3f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                // position is the top-left of the text, as in the editor preview
                canvas.drawText(
                    ann.content,
                    ann.position.x * pageWidth,
                    ann.position.y * pageHeight - paint.ascent(),
                    paint
                )
            }

            is PageAnnotation.Stamp -> {
                canvas.save()
                val cx = ann.position.x * pageWidth
                val cy = ann.position.y * pageHeight
                canvas.rotate(ann.rotation, cx, cy)

                val stampColor = ann.colorHex.toInt()
                val textPaint = Paint().apply {
                    color = stampColor
                    textSize = 18f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    isAntiAlias = true
                }
                val bounds = android.graphics.Rect()
                textPaint.getTextBounds(ann.label, 0, ann.label.length, bounds)

                val pad = 12f
                val rect = RectF(
                    cx - (bounds.width() / 2f) - pad,
                    cy - (bounds.height() / 2f) - pad,
                    cx + (bounds.width() / 2f) + pad,
                    cy + (bounds.height() / 2f) + pad
                )

                // Stamp border & light background
                val bgPaint = Paint().apply {
                    color = stampColor
                    alpha = 30
                }
                val strokePaint = Paint().apply {
                    color = stampColor
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    isAntiAlias = true
                }

                canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
                canvas.drawText(
                    ann.label,
                    cx - (bounds.width() / 2f),
                    cy + (bounds.height() / 2f) - 2f,
                    textPaint
                )
                canvas.restore()
            }

            is PageAnnotation.Signature -> {
                val startX = ann.position.x * pageWidth
                val startY = ann.position.y * pageHeight
                val paint = Paint().apply {
                    color = ann.colorHex.toInt()
                    strokeWidth = 2.5f * ann.scale * pageWidth
                    style = Paint.Style.STROKE
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    isAntiAlias = true
                }

                for (stroke in ann.strokes) {
                    if (stroke.size < 2) continue
                    val path = Path()
                    val first = stroke[0]
                    val k = ann.scale * pageWidth   // scale is relative to page width
                    path.moveTo(startX + (first.x * k), startY + (first.y * k))
                    for (i in 1 until stroke.size) {
                        val pt = stroke[i]
                        path.lineTo(startX + (pt.x * k), startY + (pt.y * k))
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }
    }
}
