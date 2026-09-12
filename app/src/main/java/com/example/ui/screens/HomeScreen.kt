package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConversionFormat
import com.example.model.PdfDocumentItem
import com.example.theme.AppTheme
import com.example.ui.components.AdMobBanner
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DCard
import com.example.ui.components.Tactile3DIconButton
import com.example.ui.components.ThemeSwitcherSheet
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    val currentTheme by viewModel.currentTheme.collectAsState()
    val documents by viewModel.documents.collectAsState()
    val convertedFiles by viewModel.convertedFiles.collectAsState()
    val isConverting by viewModel.isConverting.collectAsState()
    val conversionMessage by viewModel.conversionMessage.collectAsState()
    val conversionProgress by viewModel.conversionProgress.collectAsState()

    val isPro by viewModel.billingManager.isPro.collectAsState()
    val isAdFree by viewModel.billingManager.isAdFree.collectAsState()

    var showThemeSheet by remember { mutableStateOf(false) }
    var showPdfToTextPicker by remember { mutableStateOf(false) }

    // File picker launcher for PDFs
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.importPdfFromUri(context, it)
        }
    }

    // PDF to text file picker launcher
    val pdfTextPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.processPdfUriToText(context, it)
        }
    }

    if (showPdfToTextPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPdfToTextPicker = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = colors.surface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 4.dp)
                        .size(width = 44.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceBorder)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PDF TO TEXT EXTRACTION",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Select a PDF document to run OCR and extract text",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                    Tactile3DIconButton(
                        icon = Icons.Default.Close,
                        onClick = { showPdfToTextPicker = false },
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom file picker option
                Tactile3DButton(
                    text = "Pick PDF from Device Storage",
                    icon = Icons.Default.FileUpload,
                    onClick = {
                        showPdfToTextPicker = false
                        pdfTextPickerLauncher.launch(arrayOf("application/pdf"))
                    },
                    style = Button3DStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRad = 12.dp,
                    testTag = "btn_pick_pdf_storage_ocr"
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "OR CHOOSE FROM LIBRARY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                documents.forEach { doc ->
                    Tactile3DCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                showPdfToTextPicker = false
                                viewModel.processPdfToText(context, doc)
                            },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = doc.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${doc.pageCount} pages • ${doc.fileSizeFormatted}",
                                        fontSize = 11.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            Tactile3DButton(
                                text = "Extract",
                                icon = Icons.Default.TextFields,
                                onClick = {
                                    showPdfToTextPicker = false
                                    viewModel.processPdfToText(context, doc)
                                },
                                style = Button3DStyle.PRIMARY,
                                cornerRad = 8.dp,
                                elevationDepth = 2.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showThemeSheet) {
        ThemeSwitcherSheet(
            currentTheme = currentTheme,
            onSelectTheme = { selectedTheme ->
                viewModel.setTheme(selectedTheme)
            },
            onDismiss = { showThemeSheet = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // App Top Bar & Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Stylized 3D App Icon Badge
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(8.dp, RoundedCornerShape(14.dp), spotColor = colors.primary)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primary3DBrush)
                            .border(1.5.dp, colors.primaryBevelTop, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "PDF Studio",
                            tint = colors.textOnPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "PDF STUDIO 3D",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Reader • Editor • Word • Excel",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // VIP Store 3D Button
                    Tactile3DButton(
                        text = if (isPro) "VIP" else "PRO",
                        icon = if (isPro) Icons.Default.WorkspacePremium else Icons.Default.Diamond,
                        onClick = { viewModel.navigateTo(AppScreen.Store) },
                        style = if (isPro) Button3DStyle.ACCENT else Button3DStyle.PRIMARY,
                        cornerRad = 12.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        testTag = "btn_store"
                    )

                    // Theme Switcher 3D Button
                    Tactile3DButton(
                        text = currentTheme.displayName.split(" ").first(),
                        icon = Icons.Default.Palette,
                        onClick = { showThemeSheet = true },
                        style = Button3DStyle.SECONDARY,
                        cornerRad = 12.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        testTag = "btn_theme_switcher"
                    )

                    // Converted Files Button with Badge
                    BadgedBox(
                        badge = {
                            if (convertedFiles.isNotEmpty()) {
                                Badge(containerColor = colors.accent) {
                                    Text("${convertedFiles.size}", color = Color.White)
                                }
                            }
                        }
                    ) {
                        Tactile3DIconButton(
                            icon = Icons.Default.FolderZip,
                            onClick = { viewModel.navigateTo(AppScreen.ConvertedFilesList) },
                            style = Button3DStyle.SECONDARY,
                            size = 46.dp,
                            iconSize = 20.dp,
                            testTag = "btn_converted_history"
                        )
                    }
                }
            }
        }

        // Conversion Progress Banner (if active)
        if (isConverting) {
            item {
                Tactile3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Conversion in Progress...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                            Text(
                                text = "${(conversionProgress * 100).toInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = conversionMessage,
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { conversionProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = colors.primary,
                            trackColor = colors.surfaceElevated
                        )
                    }
                }
            }
        }

        // 3D Quick Action Shortcuts (Hero Grid)
        item {
            Column {
                Text(
                    text = "QUICK ACTIONS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                // Row 1: OCR & Text extraction, Import
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Photo to Text Shortcut
                    QuickActionCard(
                        title = "Photo to Text",
                        subtitle = "Camera OCR",
                        icon = Icons.Default.CameraAlt,
                        modifier = Modifier.weight(1f),
                        accentColor = Color(0xFFEF4444),
                        onClick = {
                            viewModel.navigateTo(AppScreen.PhotoToTextHub)
                        }
                    )

                    // PDF to Text Shortcut
                    QuickActionCard(
                        title = "PDF to Text",
                        subtitle = "OCR Extraction",
                        icon = Icons.Default.TextFields,
                        modifier = Modifier.weight(1f),
                        accentColor = Color(0xFF8B5CF6),
                        onClick = {
                            showPdfToTextPicker = true
                        }
                    )

                    // Import PDF Button
                    QuickActionCard(
                        title = "Import PDF",
                        subtitle = "From Storage",
                        icon = Icons.Default.FileUpload,
                        modifier = Modifier.weight(1f),
                        accentColor = colors.primary,
                        onClick = {
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 2: Word, Excel, Converted History
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // PDF to Word Shortcut
                    QuickActionCard(
                        title = "PDF to Word",
                        subtitle = "Standard .docx",
                        icon = Icons.Default.Description,
                        modifier = Modifier.weight(1f),
                        accentColor = Color(0xFF2563EB),
                        onClick = {
                            val target = documents.firstOrNull { it.id == "sample_contract" } ?: documents.firstOrNull()
                            target?.let { viewModel.convertToWord(context, it) }
                        }
                    )

                    // PDF to Excel Shortcut
                    QuickActionCard(
                        title = "PDF to Excel",
                        subtitle = "Data .xlsx / .csv",
                        icon = Icons.Default.TableChart,
                        modifier = Modifier.weight(1f),
                        accentColor = Color(0xFF16A34A),
                        onClick = {
                            val target = documents.firstOrNull { it.id == "sample_financial" } ?: documents.firstOrNull()
                            target?.let { viewModel.convertToExcel(context, it) }
                        }
                    )

                    // All Converted Files Shortcut
                    QuickActionCard(
                        title = "Exports",
                        subtitle = "Files & History",
                        icon = Icons.Default.FolderZip,
                        modifier = Modifier.weight(1f),
                        accentColor = Color(0xFFF59E0B),
                        onClick = {
                            viewModel.navigateTo(AppScreen.ConvertedFilesList)
                        }
                    )
                }
            }
        }

        // Recent Converted Files (if any exist)
        if (convertedFiles.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT CONVERSIONS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "View All (${convertedFiles.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            modifier = Modifier
                                .testTag("btn_view_all_conversions")
                                .clickable { viewModel.navigateTo(AppScreen.ConvertedFilesList) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(convertedFiles.take(5)) { fileItem ->
                            ConvertedFileMiniCard(
                                fileItem = fileItem,
                                onOpen = {
                                    val doc = documents.firstOrNull { it.title == fileItem.sourcePdfTitle } ?: documents.firstOrNull()
                                    if (doc != null) {
                                        if (fileItem.format == ConversionFormat.WORD) {
                                            viewModel.navigateTo(AppScreen.WordViewer(doc, fileItem))
                                        } else {
                                            viewModel.navigateTo(AppScreen.ExcelViewer(doc, fileItem))
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Documents Library Section
        item {
            Text(
                text = "DOCUMENT LIBRARY",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = colors.textSecondary
            )
        }

        items(documents) { doc ->
            DocumentItemCard(
                doc = doc,
                onRead = { viewModel.openDocumentInReader(doc) },
                onEdit = { viewModel.openDocumentInEditor(doc) },
                onToWord = { viewModel.convertToWord(context, doc) },
                onToExcel = { viewModel.convertToExcel(context, doc) },
                onToText = { viewModel.processPdfToText(context, doc) }
            )
        }

        // AdMob Banner (automatically disappears if VIP / Ad-Free)
        item {
            AdMobBanner(
                isAdFree = isAdFree,
                onUpgradeClick = { viewModel.navigateTo(AppScreen.Store) }
            )
        }
    }
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val finalAccent = accentColor ?: colors.primary

    Tactile3DCard(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(finalAccent.copy(alpha = 0.15f))
                    .border(1.dp, finalAccent.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = finalAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DocumentItemCard(
    doc: PdfDocumentItem,
    onRead: () -> Unit,
    onEdit: () -> Unit,
    onToWord: () -> Unit,
    onToExcel: () -> Unit,
    onToText: () -> Unit
) {
    val colors = AppTheme.colors

    Tactile3DCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doc_card_${doc.id}"),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Document Icon with 3D Bevel
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(colors.primary.copy(alpha = 0.25f), colors.surfaceElevated)
                                )
                            )
                            .border(1.dp, colors.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = doc.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${doc.pageCount} ${if (doc.pageCount == 1) "Page" else "Pages"}",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                            Text(text = "•", fontSize = 11.sp, color = colors.textSecondary)
                            Text(
                                text = doc.fileSizeFormatted,
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                            if (doc.isSample) {
                                Text(text = "•", fontSize = 11.sp, color = colors.textSecondary)
                                Text(
                                    text = "Ready to Convert",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent
                                )
                            }
                        }
                    }
                }
            }

            if (doc.summary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = doc.summary,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3D Action Buttons Grid (Read, Edit, Text OCR, Word, Excel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Read 3D Button
                Tactile3DButton(
                    text = "Read",
                    icon = Icons.Default.MenuBook,
                    onClick = onRead,
                    modifier = Modifier.weight(1f),
                    style = Button3DStyle.PRIMARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                    testTag = "btn_read_${doc.id}"
                )

                // Edit 3D Button
                Tactile3DButton(
                    text = "Edit",
                    icon = Icons.Default.Edit,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    style = Button3DStyle.SECONDARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                    testTag = "btn_edit_${doc.id}"
                )

                // Text OCR 3D Button
                Tactile3DButton(
                    text = "Text OCR",
                    icon = Icons.Default.TextFields,
                    onClick = onToText,
                    modifier = Modifier.weight(1.2f),
                    style = Button3DStyle.ACCENT,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                    testTag = "btn_to_text_${doc.id}"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // To Word 3D Button
                Tactile3DButton(
                    text = "Word (.docx)",
                    icon = Icons.Default.TextSnippet,
                    onClick = onToWord,
                    modifier = Modifier.weight(1f),
                    style = Button3DStyle.OUTLINE,
                    cornerRad = 10.dp,
                    elevationDepth = 2.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    testTag = "btn_to_word_${doc.id}"
                )

                // To Excel 3D Button
                Tactile3DButton(
                    text = "Excel (.xlsx)",
                    icon = Icons.Default.TableChart,
                    onClick = onToExcel,
                    modifier = Modifier.weight(1f),
                    style = Button3DStyle.OUTLINE,
                    cornerRad = 10.dp,
                    elevationDepth = 2.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    testTag = "btn_to_excel_${doc.id}"
                )
            }
        }
    }
}

@Composable
fun ConvertedFileMiniCard(
    fileItem: com.example.model.ConvertedFileItem,
    onOpen: () -> Unit
) {
    val colors = AppTheme.colors
    val isWord = fileItem.format == ConversionFormat.WORD
    val badgeColor = if (isWord) Color(0xFF2563EB) else Color(0xFF16A34A)

    Tactile3DCard(
        modifier = Modifier
            .width(180.dp)
            .clickable { onOpen() },
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isWord) Icons.Default.Description else Icons.Default.TableChart,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = fileItem.format.extension,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = fileItem.fileName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = "${fileItem.fileSizeFormatted} • ${fileItem.extraStat}",
                fontSize = 10.sp,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}
