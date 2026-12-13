package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConversionFormat
import com.example.model.ConvertedFileItem
import com.example.theme.AppTheme
import com.example.ui.components.AdMobBanner
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DCard
import com.example.ui.components.Tactile3DIconButton
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConvertedFilesScreen(
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    val convertedFiles by viewModel.convertedFiles.collectAsState()
    val documents by viewModel.documents.collectAsState()
    val isPro by viewModel.billingManager.isPro.collectAsState()
    val isAdFree by viewModel.billingManager.isAdFree.collectAsState()

    var selectedFilter by remember { mutableStateOf<ConversionFormat?>(null) }

    val filteredList = remember(convertedFiles, selectedFilter) {
        if (selectedFilter == null) {
            convertedFiles
        } else {
            convertedFiles.filter { it.format == selectedFilter }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
    ) {
        // Top Bar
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tactile3DIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = { viewModel.navigateTo(AppScreen.Home) },
                        size = 40.dp,
                        iconSize = 20.dp,
                        testTag = "converted_files_back_button"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "Converted Files",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${convertedFiles.size} Total Documents Generated",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                // Store / VIP Button
                Tactile3DButton(
                    text = if (isPro) "VIP" else "PRO",
                    icon = if (isPro) Icons.Default.WorkspacePremium else Icons.Default.Diamond,
                    onClick = { viewModel.navigateTo(AppScreen.Store) },
                    style = if (isPro) Button3DStyle.ACCENT else Button3DStyle.PRIMARY,
                    cornerRad = 10.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    testTag = "btn_store_converted"
                )
            }
        }

        // Filter Pills Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filterOptions = listOf(
                null to "All Files",
                ConversionFormat.WORD to "Word (.docx)",
                ConversionFormat.EXCEL to "Excel (.xlsx)",
                ConversionFormat.TEXT to "Text (.txt)",
                ConversionFormat.PDF_EXPORT to "PDF (.pdf)",
                ConversionFormat.MARKDOWN to "Markdown (.md)"
            )
            items(filterOptions) { (format, label) ->
                val isSelected = selectedFilter == format
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.primary else colors.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) colors.primary else colors.surfaceBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedFilter = format }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) colors.textOnPrimary else colors.textSecondary
                    )
                }
            }
        }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderZip,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No converted documents yet",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Use 'PDF to Word' or 'PDF to Excel' on any document",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredList) { item ->
                    ConvertedFileCard(
                        item = item,
                        onOpen = {
                            when (item.format) {
                                ConversionFormat.WORD -> {
                                    // Preview from the source PDF; without it, hand the saved file to another app
                                    val doc = documents.firstOrNull { it.title == item.sourcePdfTitle }
                                    if (doc != null) {
                                        viewModel.navigateTo(AppScreen.WordViewer(doc, item))
                                    } else {
                                        viewModel.shareFile(context, File(item.filePath), item.format.mimeType)
                                    }
                                }
                                ConversionFormat.EXCEL, ConversionFormat.CSV -> {
                                    // Preview from the source PDF; without it, hand the saved file to another app
                                    val doc = documents.firstOrNull { it.title == item.sourcePdfTitle }
                                    if (doc != null) {
                                        viewModel.navigateTo(AppScreen.ExcelViewer(doc, item))
                                    } else {
                                        viewModel.shareFile(context, File(item.filePath), item.format.mimeType)
                                    }
                                }
                                ConversionFormat.TEXT, ConversionFormat.MARKDOWN -> {
                                    val textContent = try {
                                        File(item.filePath).readText(Charsets.UTF_8)
                                    } catch (e: Exception) {
                                        "Could not read text content: ${e.message}"
                                    }
                                    viewModel.navigateTo(
                                        AppScreen.TextResultViewer(
                                            title = item.fileName,
                                            initialText = textContent,
                                            sourcePdfTitle = item.sourcePdfTitle,
                                            convertedFile = item
                                        )
                                    )
                                }
                                ConversionFormat.PDF_EXPORT -> {
                                    viewModel.shareFile(context, File(item.filePath), item.format.mimeType)
                                }
                            }
                        },
                        onShare = {
                            viewModel.shareFile(context, File(item.filePath), item.format.mimeType)
                        }
                    )
                }

                // AdMob Banner
                item {
                    AdMobBanner(
                        isAdFree = isAdFree,
                        onUpgradeClick = { viewModel.navigateTo(AppScreen.Store) }
                    )
                }
            }
        }
    }
}

@Composable
fun ConvertedFileCard(
    item: ConvertedFileItem,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val colors = AppTheme.colors
    val (badgeColor, formatIcon) = when (item.format) {
        ConversionFormat.WORD -> Color(0xFF2563EB) to Icons.Default.Description
        ConversionFormat.EXCEL, ConversionFormat.CSV -> Color(0xFF10B981) to Icons.Default.TableChart
        ConversionFormat.TEXT -> Color(0xFF0284C7) to Icons.Default.TextFields
        ConversionFormat.PDF_EXPORT -> Color(0xFFDC2626) to Icons.Default.PictureAsPdf
        ConversionFormat.MARKDOWN -> Color(0xFF7C3AED) to Icons.Default.Download
    }
    val dateStr = remember(item.createdTimestamp) {
        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US).format(Date(item.createdTimestamp))
    }

    Tactile3DCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = formatIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = item.fileName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "From: ${item.sourcePdfTitle}",
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.format.extension,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$dateStr • ${item.fileSizeFormatted} • ${item.extraStat}",
                    fontSize = 10.5.sp,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Tactile3DButton(
                    text = "Open Document",
                    icon = Icons.Default.OpenInNew,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                    style = Button3DStyle.PRIMARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    testTag = "btn_open_${item.id}"
                )

                Tactile3DButton(
                    text = "Share",
                    icon = Icons.Default.Share,
                    onClick = onShare,
                    modifier = Modifier.weight(0.7f),
                    style = Button3DStyle.SECONDARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    testTag = "btn_share_${item.id}"
                )
            }
        }
    }
}
