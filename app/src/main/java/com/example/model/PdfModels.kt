package com.example.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

data class PdfDocumentItem(
    val id: String,
    val title: String,
    val filePath: String,
    val pageCount: Int,
    val fileSizeFormatted: String,
    val lastModifiedDate: String,
    val isSample: Boolean = false,
    val summary: String = ""
)

sealed class PageAnnotation {
    data class Stroke(
        val id: String,
        val points: List<Offset>,
        val colorHex: Long,
        val strokeWidth: Float,
        val isHighlighter: Boolean = false
    ) : PageAnnotation()

    data class Text(
        val id: String,
        val content: String,
        val position: Offset,
        val fontSizeSp: Float,
        val colorHex: Long
    ) : PageAnnotation()

    data class Stamp(
        val id: String,
        val label: String,
        val colorHex: Long,
        val position: Offset,
        val rotation: Float = -12f
    ) : PageAnnotation()

    data class Signature(
        val id: String,
        val strokes: List<List<Offset>>,
        val position: Offset,
        val scale: Float = 1.0f,
        val colorHex: Long = 0xFF1E293B
    ) : PageAnnotation()
}

enum class ConversionFormat(val extension: String, val displayName: String, val mimeType: String) {
    WORD(".docx", "Microsoft Word", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    EXCEL(".xlsx", "Microsoft Excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV(".csv", "CSV Spreadsheet", "text/csv"),
    TEXT(".txt", "Plain Text Document", "text/plain"),
    MARKDOWN(".md", "Markdown Document", "text/markdown"),
    PDF_EXPORT(".pdf", "Exported PDF", "application/pdf")
}

data class SamplePhotoItem(
    val id: String,
    val title: String,
    val description: String,
    val filePath: String,
    val dateLabel: String
)

data class ConvertedFileItem(
    val id: String,
    val sourcePdfTitle: String,
    val fileName: String,
    val filePath: String,
    val format: ConversionFormat,
    val createdTimestamp: Long,
    val fileSizeFormatted: String,
    val extraStat: String // e.g. "450 words" or "28 rows, 5 cols"
)

data class ExcelTable(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summaryLabel: String? = null,
    val summaryValues: List<String>? = null
)

data class WordDocumentModel(
    val title: String,
    val subtitle: String,
    val sections: List<DocSection>
)

sealed class DocSection {
    data class Header(val level: Int, val text: String) : DocSection()
    data class Paragraph(val text: String, val isBold: Boolean = false) : DocSection()
    data class BulletList(val items: List<String>) : DocSection()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : DocSection()
    data class Callout(val title: String, val message: String) : DocSection()
}
