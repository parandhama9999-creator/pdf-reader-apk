package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.geometry.Offset
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.BillingManager
import com.example.engine.DocxConverter
import com.example.engine.DocumentContentExtractor
import com.example.engine.ExcelConverter
import com.example.engine.OcrEngine
import com.example.engine.PdfRendererEngine
import com.example.engine.PdfSampleGenerator
import com.example.engine.TextExporter
import com.example.model.ConversionFormat
import com.example.model.ConvertedFileItem
import com.example.model.PageAnnotation
import com.example.model.PdfDocumentItem
import com.example.model.SamplePhotoItem
import com.example.theme.ThemeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class AppScreen {
    object Home : AppScreen()
    data class Reader(val doc: PdfDocumentItem) : AppScreen()
    data class Editor(val doc: PdfDocumentItem) : AppScreen()
    data class WordViewer(val doc: PdfDocumentItem, val convertedFile: ConvertedFileItem? = null) : AppScreen()
    data class ExcelViewer(val doc: PdfDocumentItem, val convertedFile: ConvertedFileItem? = null) : AppScreen()
    object ConvertedFilesList : AppScreen()
    object PhotoToTextHub : AppScreen()
    data class TextResultViewer(
        val title: String,
        val initialText: String,
        val sourceBitmap: Bitmap? = null,
        val sourcePdfTitle: String? = null,
        val convertedFile: ConvertedFileItem? = null
    ) : AppScreen()
    object Store : AppScreen()
}

enum class EditorTool {
    NONE,
    PEN,
    HIGHLIGHTER,
    TEXT,
    STAMP,
    SIGNATURE
}

class PdfStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val uiPrefs = application.getSharedPreferences("pdf_studio_ui_prefs", Context.MODE_PRIVATE)

    // Current Theme (6 types), remembered between launches
    private val _currentTheme = MutableStateFlow(
        ThemeType.entries.firstOrNull { it.name == uiPrefs.getString("theme", null) } ?: ThemeType.CRIMSON_RUBY
    )
    val currentTheme: StateFlow<ThemeType> = _currentTheme.asStateFlow()

    fun setTheme(theme: ThemeType) {
        _currentTheme.value = theme
        uiPrefs.edit().putString("theme", theme.name).apply()
    }

    // Active Navigation Screen
    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // Documents
    private val _documents = MutableStateFlow<List<PdfDocumentItem>>(emptyList())
    val documents: StateFlow<List<PdfDocumentItem>> = _documents.asStateFlow()

    // Converted Files history
    private val _convertedFiles = MutableStateFlow<List<ConvertedFileItem>>(emptyList())
    val convertedFiles: StateFlow<List<ConvertedFileItem>> = _convertedFiles.asStateFlow()

    // Sample Document Photos for Photo to Text
    private val _samplePhotos = MutableStateFlow<List<SamplePhotoItem>>(emptyList())
    val samplePhotos: StateFlow<List<SamplePhotoItem>> = _samplePhotos.asStateFlow()

    // Reader state
    private val _activeDoc = MutableStateFlow<PdfDocumentItem?>(null)
    val activeDoc: StateFlow<PdfDocumentItem?> = _activeDoc.asStateFlow()

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _currentPageBitmap = MutableStateFlow<Bitmap?>(null)
    val currentPageBitmap: StateFlow<Bitmap?> = _currentPageBitmap.asStateFlow()

    private val _isLoadingPage = MutableStateFlow(false)
    val isLoadingPage: StateFlow<Boolean> = _isLoadingPage.asStateFlow()

    // Editor state
    private val _activeTool = MutableStateFlow(EditorTool.PEN)
    val activeTool: StateFlow<EditorTool> = _activeTool.asStateFlow()

    private val _selectedColor = MutableStateFlow(0xFFEF4444) // Default red
    val selectedColor: StateFlow<Long> = _selectedColor.asStateFlow()

    private val _strokeWidth = MutableStateFlow(4f)
    val strokeWidth: StateFlow<Float> = _strokeWidth.asStateFlow()

    private val _pageAnnotations = MutableStateFlow<Map<Int, List<PageAnnotation>>>(emptyMap())
    val pageAnnotations: StateFlow<Map<Int, List<PageAnnotation>>> = _pageAnnotations.asStateFlow()

    // Conversion progress
    private val _isConverting = MutableStateFlow(false)
    val isConverting: StateFlow<Boolean> = _isConverting.asStateFlow()

    private val _conversionProgress = MutableStateFlow(0f)
    val conversionProgress: StateFlow<Float> = _conversionProgress.asStateFlow()

    private val _conversionMessage = MutableStateFlow("")
    val conversionMessage: StateFlow<String> = _conversionMessage.asStateFlow()

    // Notification toast / alert
    private val _statusAlert = MutableStateFlow<String?>(null)
    val statusAlert: StateFlow<String?> = _statusAlert.asStateFlow()

    // Billing & In-App Purchases (initialized immediately to prevent UninitializedPropertyAccessException)
    val billingManager: BillingManager = BillingManager(application, viewModelScope)
    private var isAppInitialized = false

    init {
        com.example.ads.AdMobManager.initialize(application)
        viewModelScope.launch {
            loadDocuments(application)
            val photos = OcrEngine.ensureSamplePhotos(application)
            _samplePhotos.value = photos
        }
    }

    /**
     * Sample PDFs plus every PDF the user imported or saved earlier (they live in filesDir), so
     * the lists survive restarts. Merges into the current lists instead of replacing them.
     */
    private suspend fun loadDocuments(context: Context) {
        val samples = withContext(Dispatchers.IO) { PdfSampleGenerator.ensureSampleDocuments(context) }
        val saved = mutableListOf<PdfDocumentItem>()
        for ((dirName, kind) in listOf("edited" to "Edited", "imported" to "Imported")) {
            val files = withContext(Dispatchers.IO) {
                File(context.filesDir, dirName).listFiles { f -> f.isFile && f.extension.equals("pdf", true) && !f.name.startsWith("imported_ocr_") }
                    ?.toList().orEmpty()
            }
            for (f in files) {
                val pages = PdfRendererEngine.getPageCount(f.absolutePath)
                if (pages > 0) saved += fileDocument(f, pages, "$kind PDF ($pages pages)")
            }
        }
        saved.sortByDescending { File(it.filePath).lastModified() }
        _documents.value = (_documents.value + saved + samples).distinctBy { it.filePath }

        val formats = listOf(
            "converted_word" to ConversionFormat.WORD, "converted_excel" to ConversionFormat.EXCEL,
            "exported_word" to ConversionFormat.WORD, "exported_pdf" to ConversionFormat.PDF_EXPORT,
            "exported_text" to ConversionFormat.TEXT
        )
        val converted = withContext(Dispatchers.IO) {
            formats.flatMap { (dirName, format) ->
                File(context.filesDir, dirName).listFiles { f -> f.isFile && !f.name.endsWith(".csv") }?.map { f ->
                    val fmt = if (f.extension.equals("md", true)) ConversionFormat.MARKDOWN else format
                    val source = if (dirName.startsWith("converted_")) {
                        _documents.value.firstOrNull { File(it.filePath).nameWithoutExtension == f.nameWithoutExtension }?.title
                    } else null
                    ConvertedFileItem(
                        id = "file:" + f.absolutePath,
                        sourcePdfTitle = source ?: f.nameWithoutExtension,
                        fileName = f.name,
                        filePath = f.absolutePath,
                        format = fmt,
                        createdTimestamp = f.lastModified(),
                        fileSizeFormatted = "${(f.length() / 1024).coerceAtLeast(1)} KB",
                        extraStat = "Saved file"
                    )
                }.orEmpty()
            }.sortedByDescending { it.createdTimestamp }
        }
        _convertedFiles.value = (_convertedFiles.value + converted).distinctBy { it.filePath }
    }

    private fun fileDocument(f: File, pageCount: Int, summary: String) = PdfDocumentItem(
        id = "file:" + f.absolutePath,
        title = f.nameWithoutExtension,
        filePath = f.absolutePath,
        pageCount = pageCount,
        fileSizeFormatted = "${(f.length() / 1024).coerceAtLeast(1)} KB",
        lastModifiedDate = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(f.lastModified())),
        summary = summary
    )

    /** The name the picked file has in its source app (e.g. "Bank statement.pdf"), without .pdf. */
    private fun displayBaseName(context: Context, uri: Uri): String {
        val name = try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (e: Exception) {
            null
        }
        return (name ?: "Imported Document")
            .replace(Regex("(?i)\\.pdf$"), "")
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trim().take(80)
            .ifBlank { "Imported Document" }
    }

    fun dismissAlert() {
        _statusAlert.value = null
    }

    /** Called on every Activity (re)creation; the lists are loaded once by init and kept. */
    fun initApp(context: Context) {
        if (isAppInitialized) return
        isAppInitialized = true
    }

    private fun switchDocument(doc: PdfDocumentItem) {
        if (_activeDoc.value?.filePath != doc.filePath) {
            _pageAnnotations.value = emptyMap()   // annotations belong to the previous document
        }
        _activeDoc.value = doc
    }

    fun openDocumentInReader(doc: PdfDocumentItem) {
        switchDocument(doc)
        _currentPageIndex.value = 0
        _currentScreen.value = AppScreen.Reader(doc)
        loadCurrentPage()
    }

    fun openDocumentInEditor(doc: PdfDocumentItem) {
        switchDocument(doc)
        _currentPageIndex.value = 0
        _currentScreen.value = AppScreen.Editor(doc)
        loadCurrentPage()
    }

    fun setEditorTool(tool: EditorTool) {
        _activeTool.value = tool
    }

    fun setEditorColor(colorHex: Long) {
        _selectedColor.value = colorHex
    }

    fun setStrokeWidth(width: Float) {
        _strokeWidth.value = width
    }

    fun setPage(index: Int) {
        val doc = _activeDoc.value ?: return
        if (index in 0 until doc.pageCount) {
            _currentPageIndex.value = index
            loadCurrentPage()
        }
    }

    fun nextPage() {
        val doc = _activeDoc.value ?: return
        if (_currentPageIndex.value < doc.pageCount - 1) {
            _currentPageIndex.value++
            loadCurrentPage()
        }
    }

    fun prevPage() {
        if (_currentPageIndex.value > 0) {
            _currentPageIndex.value--
            loadCurrentPage()
        }
    }

    private fun loadCurrentPage() {
        val doc = _activeDoc.value ?: return
        val pageIdx = _currentPageIndex.value
        viewModelScope.launch {
            _isLoadingPage.value = true
            val bmp = PdfRendererEngine.renderPage(doc.filePath, pageIdx, renderScale = 1.8f)
            _currentPageBitmap.value = bmp
            _isLoadingPage.value = false
        }
    }

    /** Widths are stored relative to the page width so the saved PDF matches the screen. */
    fun addStroke(points: List<Offset>, isHighlighter: Boolean, canvasWidthPx: Float) {
        val wPx = canvasWidthPx.coerceAtLeast(1f)
        val pageIdx = _currentPageIndex.value
        val currentList = _pageAnnotations.value[pageIdx]?.toMutableList() ?: mutableListOf()
        val newStroke = PageAnnotation.Stroke(
            id = UUID.randomUUID().toString(),
            points = points,
            colorHex = _selectedColor.value,
            strokeWidth = (if (isHighlighter) 14f else _strokeWidth.value) / wPx,
            isHighlighter = isHighlighter
        )
        currentList.add(newStroke)
        _pageAnnotations.value = _pageAnnotations.value.toMutableMap().apply {
            put(pageIdx, currentList)
        }
    }

    fun addTextAnnotation(content: String, position: Offset) {
        if (content.isBlank()) return
        val pageIdx = _currentPageIndex.value
        val currentList = _pageAnnotations.value[pageIdx]?.toMutableList() ?: mutableListOf()
        val textAnn = PageAnnotation.Text(
            id = UUID.randomUUID().toString(),
            content = content,
            position = position,
            fontSizeSp = 16f,
            colorHex = _selectedColor.value
        )
        currentList.add(textAnn)
        _pageAnnotations.value = _pageAnnotations.value.toMutableMap().apply {
            put(pageIdx, currentList)
        }
    }

    fun addStamp(label: String, colorHex: Long, position: Offset) {
        val pageIdx = _currentPageIndex.value
        val currentList = _pageAnnotations.value[pageIdx]?.toMutableList() ?: mutableListOf()
        val stamp = PageAnnotation.Stamp(
            id = UUID.randomUUID().toString(),
            label = label,
            colorHex = colorHex,
            position = position
        )
        currentList.add(stamp)
        _pageAnnotations.value = _pageAnnotations.value.toMutableMap().apply {
            put(pageIdx, currentList)
        }
    }

    fun addSignature(strokes: List<List<Offset>>, position: Offset, canvasWidthPx: Float) {
        val pageIdx = _currentPageIndex.value
        val currentList = _pageAnnotations.value[pageIdx]?.toMutableList() ?: mutableListOf()
        val sig = PageAnnotation.Signature(
            id = UUID.randomUUID().toString(),
            strokes = strokes,
            position = position,
            scale = 0.8f / canvasWidthPx.coerceAtLeast(1f),
            colorHex = _selectedColor.value
        )
        currentList.add(sig)
        _pageAnnotations.value = _pageAnnotations.value.toMutableMap().apply {
            put(pageIdx, currentList)
        }
    }

    fun undoLastAnnotation() {
        val pageIdx = _currentPageIndex.value
        val currentList = _pageAnnotations.value[pageIdx]?.toMutableList() ?: return
        if (currentList.isNotEmpty()) {
            currentList.removeAt(currentList.size - 1)
            _pageAnnotations.value = _pageAnnotations.value.toMutableMap().apply {
                put(pageIdx, currentList)
            }
        }
    }

    fun clearAnnotationsForCurrentPage() {
        val pageIdx = _currentPageIndex.value
        _pageAnnotations.value = _pageAnnotations.value.toMutableMap().apply {
            remove(pageIdx)
        }
    }

    fun saveEditedPdf(context: Context, onComplete: ((File) -> Unit)? = null) {
        val doc = _activeDoc.value ?: return
        viewModelScope.launch {
            _isConverting.value = true
            _conversionMessage.value = "Flattening 3D annotations & rendering PDF..."
            _conversionProgress.value = 0.3f
            delay(300)

            val exportDir = File(context.filesDir, "edited").apply { mkdirs() }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val baseName = File(doc.filePath).nameWithoutExtension
            val outFile = File(exportDir, "${baseName}_edited_$timestamp.pdf")

            _conversionProgress.value = 0.7f
            val success = PdfRendererEngine.exportEditedPdf(
                originalFilePath = doc.filePath,
                pageAnnotations = _pageAnnotations.value,
                outputFile = outFile
            )
            _conversionProgress.value = 1.0f
            delay(200)
            _isConverting.value = false

            if (success) {
                _statusAlert.value = "Edited PDF saved successfully (${outFile.length() / 1024} KB)!"
                // Add to documents list
                val newDocItem = fileDocument(outFile, doc.pageCount, "Edited version of ${doc.title} with custom annotations")
                _documents.value = listOf(newDocItem) + _documents.value
                onComplete?.invoke(outFile)
            } else {
                _statusAlert.value = "Failed to export edited PDF"
            }
        }
    }

    fun convertToWord(context: Context, doc: PdfDocumentItem, openImmediately: Boolean = true) {
        viewModelScope.launch {
            _isConverting.value = true
            _conversionMessage.value = "Extracting text, structure and tables..."
            _conversionProgress.value = 0.2f
            delay(300)

            val model = DocumentContentExtractor.extractWordModel(doc) { progress, message ->
                _conversionProgress.value = 0.2f + 0.4f * progress
                _conversionMessage.value = message
            }

            _conversionMessage.value = "Building Microsoft Word (.docx) OpenXML package..."
            _conversionProgress.value = 0.6f
            delay(400)

            val outputDir = File(context.filesDir, "converted_word").apply { mkdirs() }
            val safeName = File(doc.filePath).nameWithoutExtension
            val targetFile = File(outputDir, "${safeName}.docx")

            val success = DocxConverter.convertToDocx(model, targetFile)
            _conversionProgress.value = 1.0f
            delay(200)
            _isConverting.value = false

            if (success) {
                val totalWords = model.sections.sumOf { sec ->
                    when (sec) {
                        is com.example.model.DocSection.Paragraph -> sec.text.split(" ").size
                        is com.example.model.DocSection.Header -> sec.text.split(" ").size
                        is com.example.model.DocSection.BulletList -> sec.items.sumOf { it.split(" ").size }
                        is com.example.model.DocSection.Callout -> (sec.title + " " + sec.message).split(" ").size
                        is com.example.model.DocSection.Table -> sec.headers.size + sec.rows.flatten().size
                    }
                }
                val convertedItem = ConvertedFileItem(
                    id = UUID.randomUUID().toString(),
                    sourcePdfTitle = doc.title,
                    fileName = targetFile.name,
                    filePath = targetFile.absolutePath,
                    format = ConversionFormat.WORD,
                    createdTimestamp = System.currentTimeMillis(),
                    fileSizeFormatted = "${(targetFile.length() / 1024).coerceAtLeast(1)} KB",
                    extraStat = "$totalWords words"
                )
                _convertedFiles.value = listOf(convertedItem) + _convertedFiles.value
                _statusAlert.value = "Converted to Word (.docx) successfully!"

                if (openImmediately) {
                    _activeDoc.value = doc
                    _currentScreen.value = AppScreen.WordViewer(doc, convertedItem)
                }
            } else {
                _statusAlert.value = "Failed to convert PDF to Word document"
            }
        }
    }

    fun convertToExcel(context: Context, doc: PdfDocumentItem, openImmediately: Boolean = true) {
        viewModelScope.launch {
            _isConverting.value = true
            _conversionMessage.value = "Detecting tabular data, columns & numbers..."
            _conversionProgress.value = 0.25f
            delay(300)

            val table = DocumentContentExtractor.extractExcelTable(doc) { progress, message ->
                _conversionProgress.value = 0.25f + 0.4f * progress
                _conversionMessage.value = message
            }

            _conversionMessage.value = "Compiling Microsoft Excel (.xlsx) spreadsheet..."
            _conversionProgress.value = 0.65f
            delay(400)

            val outputDir = File(context.filesDir, "converted_excel").apply { mkdirs() }
            val safeName = File(doc.filePath).nameWithoutExtension
            val targetXlsx = File(outputDir, "${safeName}.xlsx")
            val targetCsv = File(outputDir, "${safeName}.csv")

            val successXlsx = ExcelConverter.convertToXlsx(table, targetXlsx)
            ExcelConverter.convertToCsv(table, targetCsv)

            _conversionProgress.value = 1.0f
            delay(200)
            _isConverting.value = false

            if (successXlsx) {
                val convertedItem = ConvertedFileItem(
                    id = UUID.randomUUID().toString(),
                    sourcePdfTitle = doc.title,
                    fileName = targetXlsx.name,
                    filePath = targetXlsx.absolutePath,
                    format = ConversionFormat.EXCEL,
                    createdTimestamp = System.currentTimeMillis(),
                    fileSizeFormatted = "${(targetXlsx.length() / 1024).coerceAtLeast(1)} KB",
                    extraStat = "${table.rows.size} rows, ${table.headers.size} cols"
                )
                _convertedFiles.value = listOf(convertedItem) + _convertedFiles.value
                _statusAlert.value = "Converted to Excel (.xlsx) successfully!"

                if (openImmediately) {
                    _activeDoc.value = doc
                    _currentScreen.value = AppScreen.ExcelViewer(doc, convertedItem)
                }
            } else {
                _statusAlert.value = "Failed to convert PDF to Excel spreadsheet"
            }
        }
    }

    fun importPdfFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val contentResolver = context.contentResolver
                val importedDir = File(context.filesDir, "imported").apply { mkdirs() }
                val baseName = displayBaseName(context, uri)
                var targetFile = File(importedDir, "$baseName.pdf")
                var n = 2
                while (targetFile.exists()) targetFile = File(importedDir, "$baseName (${n++}).pdf")

                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                val pageCount = PdfRendererEngine.getPageCount(targetFile.absolutePath)
                if (pageCount > 0) {
                    val newDoc = fileDocument(targetFile, pageCount, "Imported PDF ($pageCount pages)")
                    _documents.value = listOf(newDoc) + _documents.value
                    _statusAlert.value = "Imported PDF successfully ($pageCount pages)!"
                    openDocumentInReader(newDoc)
                } else {
                    targetFile.delete()
                    _statusAlert.value = "Could not open this PDF (it may be damaged or password-protected)"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _statusAlert.value = "Error reading selected PDF: ${e.message}"
            }
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        try {
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share ${file.name} via"))
        } catch (e: Exception) {
            e.printStackTrace()
            _statusAlert.value = "Could not share file: ${e.localizedMessage}"
        }
    }

    fun processPhotoToText(context: Context, bitmap: Bitmap, sourceTitle: String) {
        viewModelScope.launch {
            _isConverting.value = true
            _conversionMessage.value = "Running Google ML Kit OCR on image..."
            _conversionProgress.value = 0.3f
            delay(200)

            val extracted = OcrEngine.recognizeText(bitmap)
            _conversionProgress.value = 0.8f
            delay(200)
            _conversionProgress.value = 1.0f
            _isConverting.value = false

            if (extracted.isBlank()) {
                _statusAlert.value = "No text found in $sourceTitle. Try a sharper, well-lit photo (no credit used)."
                return@launch
            }
            billingManager.useOcrCredit()   // one credit per successful scan (Pro: unlimited)
            val finalText = extracted

            val words = finalText.trim().split(Regex("\\s+")).size
            _statusAlert.value = "Recognized $words words from $sourceTitle!"

            _currentScreen.value = AppScreen.TextResultViewer(
                title = sourceTitle,
                initialText = finalText,
                sourceBitmap = bitmap
            )
        }
    }

    fun processPdfToText(context: Context, doc: PdfDocumentItem) {
        viewModelScope.launch {
            _isConverting.value = true
            _conversionMessage.value = "Starting PDF OCR text extraction for ${doc.title}..."
            _conversionProgress.value = 0.1f

            val extracted = OcrEngine.extractTextFromPdf(doc.filePath) { progress, message ->
                _conversionProgress.value = progress
                _conversionMessage.value = message
            }

            _conversionProgress.value = 1.0f
            delay(150)
            _isConverting.value = false

            val words = extracted.trim().split(Regex("\\s+")).size
            _statusAlert.value = "Extracted $words words from ${doc.pageCount} pages of ${doc.title}!"

            _currentScreen.value = AppScreen.TextResultViewer(
                title = "${doc.title} Text",
                initialText = extracted,
                sourcePdfTitle = doc.title
            )
        }
    }

    fun processPdfUriToText(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                _isConverting.value = true
                _conversionMessage.value = "Importing selected PDF file..."
                _conversionProgress.value = 0.2f

                val contentResolver = context.contentResolver
                val importedDir = File(context.filesDir, "imported").apply { mkdirs() }
                val targetFile = File(importedDir, "imported_ocr_${System.currentTimeMillis()}.pdf")
                val baseName = displayBaseName(context, uri)

                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                val pageCount = PdfRendererEngine.getPageCount(targetFile.absolutePath)
                if (pageCount > 0) {
                    val extracted = OcrEngine.extractTextFromPdf(targetFile.absolutePath) { progress, message ->
                        _conversionProgress.value = progress
                        _conversionMessage.value = message
                    }
                    targetFile.delete()   // temporary copy used only for text extraction
                    _isConverting.value = false
                    _statusAlert.value = "Extracted text from $pageCount pages!"
                    _currentScreen.value = AppScreen.TextResultViewer(
                        title = "$baseName Text",
                        initialText = extracted,
                        sourcePdfTitle = baseName
                    )
                } else {
                    targetFile.delete()
                    _isConverting.value = false
                    _statusAlert.value = "Could not open this PDF (it may be damaged or password-protected)"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _isConverting.value = false
                _statusAlert.value = "Error reading PDF: ${e.message}"
            }
        }
    }

    fun exportText(
        context: Context,
        text: String,
        title: String,
        format: ConversionFormat,
        onComplete: ((File) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isConverting.value = true
            _conversionMessage.value = "Exporting as ${format.displayName}..."
            _conversionProgress.value = 0.4f
            delay(200)

            val exportedFile: File = when (format) {
                ConversionFormat.TEXT -> TextExporter.exportToTxt(text, title, context)
                ConversionFormat.WORD -> TextExporter.exportToDocx(text, title, context)
                ConversionFormat.PDF_EXPORT -> TextExporter.exportToPdf(text, title, context)
                ConversionFormat.MARKDOWN -> TextExporter.exportToMarkdown(text, title, context)
                else -> TextExporter.exportToTxt(text, title, context)
            }

            _conversionProgress.value = 1.0f
            delay(150)
            _isConverting.value = false

            val wordCount = text.trim().split(Regex("\\s+")).size
            val fileItem = ConvertedFileItem(
                id = UUID.randomUUID().toString(),
                sourcePdfTitle = title,
                fileName = exportedFile.name,
                filePath = exportedFile.absolutePath,
                format = format,
                createdTimestamp = System.currentTimeMillis(),
                fileSizeFormatted = "${(exportedFile.length() / 1024).coerceAtLeast(1)} KB",
                extraStat = "$wordCount words"
            )

            _convertedFiles.value = listOf(fileItem) + _convertedFiles.value
            _statusAlert.value = "Saved ${exportedFile.name} successfully!"
            onComplete?.invoke(exportedFile)

            // Open share chooser automatically
            TextExporter.shareFile(context, exportedFile, format.mimeType)
        }
    }

    fun copyTextToClipboard(context: Context, text: String) {
        TextExporter.copyToClipboard(context, text, "PDF Studio Extracted Text")
        _statusAlert.value = "Text copied to clipboard!"
    }

    fun shareExtractedText(context: Context, text: String, title: String) {
        TextExporter.sharePlainText(context, text, title)
    }
}
