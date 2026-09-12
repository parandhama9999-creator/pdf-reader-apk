package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.ConversionFormat
import com.example.model.ConvertedFileItem
import com.example.theme.AppTheme
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DCard
import com.example.ui.components.Tactile3DIconButton
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextResultScreen(
    title: String,
    initialText: String,
    sourceBitmap: Bitmap? = null,
    sourcePdfTitle: String? = null,
    convertedFile: ConvertedFileItem? = null,
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    var currentText by remember { mutableStateOf(initialText) }
    var searchQuery by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showThumbnailDialog by remember { mutableStateOf(false) }

    val wordCount = remember(currentText) {
        if (currentText.isBlank()) 0 else currentText.trim().split(Regex("\\s+")).size
    }
    val charCount = remember(currentText) { currentText.length }
    val lineCount = remember(currentText) { currentText.lines().size }

    val matchCount = remember(currentText, searchQuery) {
        if (searchQuery.isBlank()) 0
        else Regex.fromLiteral(searchQuery).findAll(currentText).count()
    }

    // Thumbnail dialog for source photo
    if (showThumbnailDialog && sourceBitmap != null) {
        Dialog(onDismissRequest = { showThumbnailDialog = false }) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(2.dp, colors.surfaceBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Source Document Photo",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Tactile3DIconButton(
                            icon = Icons.Default.Close,
                            onClick = { showThumbnailDialog = false },
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "Source Photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }

    // Export Options Modal Bottom Sheet
    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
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
                Text(
                    text = "EXPORT EXTRACTED TEXT",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = colors.textPrimary
                )
                Text(
                    text = "Select format to export and save to your files",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Format 1: TXT
                ExportFormatOptionCard(
                    title = "Plain Text (.txt)",
                    subtitle = "Standard UTF-8 plain text file",
                    icon = Icons.Default.TextFields,
                    iconTint = Color(0xFF0284C7),
                    onClick = {
                        showExportSheet = false
                        viewModel.exportText(context, currentText, title, ConversionFormat.TEXT)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Format 2: DOCX
                ExportFormatOptionCard(
                    title = "Microsoft Word (.docx)",
                    subtitle = "Structured Word document with formatted headings",
                    icon = Icons.Default.Description,
                    iconTint = Color(0xFF2563EB),
                    onClick = {
                        showExportSheet = false
                        viewModel.exportText(context, currentText, title, ConversionFormat.WORD)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Format 3: PDF
                ExportFormatOptionCard(
                    title = "PDF Document (.pdf)",
                    subtitle = "Paginated document with headers and page numbers",
                    icon = Icons.Default.PictureAsPdf,
                    iconTint = Color(0xFFDC2626),
                    onClick = {
                        showExportSheet = false
                        viewModel.exportText(context, currentText, title, ConversionFormat.PDF_EXPORT)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Format 4: Markdown
                ExportFormatOptionCard(
                    title = "Markdown (.md)",
                    subtitle = "Formatted document with title metadata",
                    icon = Icons.Default.Download,
                    iconTint = Color(0xFF7C3AED),
                    onClick = {
                        showExportSheet = false
                        viewModel.exportText(context, currentText, title, ConversionFormat.MARKDOWN)
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
    ) {
        // Top App Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(1.dp, colors.surfaceBorder)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Tactile3DIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = { viewModel.navigateTo(AppScreen.Home) },
                        size = 42.dp,
                        iconSize = 20.dp,
                        testTag = "btn_back_home"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = if (sourceBitmap != null) "Photo to Text (OCR)" else "PDF to Text Extractor",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Copy Button
                    Tactile3DIconButton(
                        icon = Icons.Default.ContentCopy,
                        onClick = { viewModel.copyTextToClipboard(context, currentText) },
                        style = Button3DStyle.SECONDARY,
                        size = 40.dp,
                        iconSize = 18.dp,
                        testTag = "btn_copy_text"
                    )

                    // Share Button
                    Tactile3DIconButton(
                        icon = Icons.Default.Share,
                        onClick = { viewModel.shareExtractedText(context, currentText, title) },
                        style = Button3DStyle.SECONDARY,
                        size = 40.dp,
                        iconSize = 18.dp,
                        testTag = "btn_share_text"
                    )

                    // Export 3D Button
                    Tactile3DButton(
                        text = "Export",
                        icon = Icons.Default.FileDownload,
                        onClick = { showExportSheet = true },
                        style = Button3DStyle.PRIMARY,
                        cornerRad = 12.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        testTag = "btn_export_text"
                    )
                }
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Source Banner Card
            Tactile3DCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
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
                        if (sourceBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, colors.surfaceBorder, RoundedCornerShape(8.dp))
                                    .clickable { showThumbnailDialog = true }
                            ) {
                                Image(
                                    bitmap = sourceBitmap.asImageBitmap(),
                                    contentDescription = "Source Thumbnail",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "PDF Source",
                                    tint = colors.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column {
                            Text(
                                text = if (sourceBitmap != null) "Photo Recognition" else (sourcePdfTitle ?: "PDF Extractor"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Google ML Kit On-Device Engine",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    if (sourceBitmap != null) {
                        Tactile3DButton(
                            text = "View Photo",
                            icon = Icons.Default.Image,
                            onClick = { showThumbnailDialog = true },
                            style = Button3DStyle.SECONDARY,
                            cornerRad = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Metrics Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChip(label = "Words", value = "$wordCount", modifier = Modifier.weight(1f))
                MetricChip(label = "Characters", value = "$charCount", modifier = Modifier.weight(1f))
                MetricChip(label = "Lines", value = "$lineCount", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar & Edit Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search text...", fontSize = 13.sp, color = colors.textSecondary) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$matchCount found",
                                    fontSize = 11.sp,
                                    color = colors.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = colors.textSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { searchQuery = "" }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.surfaceBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    singleLine = true
                )

                // Edit Mode Toggle Button
                Tactile3DButton(
                    text = if (isEditing) "Done" else "Edit",
                    icon = if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                    onClick = { isEditing = !isEditing },
                    style = if (isEditing) Button3DStyle.PRIMARY else Button3DStyle.SECONDARY,
                    cornerRad = 12.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
                    testTag = "btn_toggle_edit_mode"
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Text Container (Paper Surface)
            Tactile3DCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEditing) "EDIT MODE ACTIVE" else "DOCUMENT CONTENT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = if (isEditing) colors.primary else colors.textSecondary
                        )

                        Text(
                            text = if (isEditing) "Changes affect export" else "Selectable & copyable",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isEditing) {
                        OutlinedTextField(
                            value = currentText,
                            onValueChange = { currentText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 280.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceElevated,
                                unfocusedContainerColor = colors.surfaceElevated,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.surfaceBorder,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        )
                    } else {
                        SelectionContainer {
                            Text(
                                text = currentText.ifBlank { "[No text recognized]" },
                                fontSize = 13.sp,
                                lineHeight = 22.sp,
                                fontFamily = FontFamily.Default,
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = colors.primary
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun ExportFormatOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Tactile3DCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = colors.textSecondary
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = "Download",
                tint = colors.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
