package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PdfDocumentItem
import com.example.theme.AppTheme
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DIconButton
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel

@Composable
fun PdfReaderScreen(
    doc: PdfDocumentItem,
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    val currentPageIndex by viewModel.currentPageIndex.collectAsState()
    val pageBitmap by viewModel.currentPageBitmap.collectAsState()
    val isLoadingPage by viewModel.isLoadingPage.collectAsState()

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
    ) {
        // Top 3D Control Bar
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
                        testTag = "reader_back_button"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = doc.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.width(140.dp)
                        )
                        Text(
                            text = "Page ${currentPageIndex + 1} of ${doc.pageCount}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                    }
                }

                // 3D Header Action Shortcuts
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tactile3DButton(
                        text = "Edit",
                        icon = Icons.Default.Edit,
                        onClick = { viewModel.openDocumentInEditor(doc) },
                        style = Button3DStyle.PRIMARY,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                        testTag = "reader_edit_shortcut"
                    )

                    Tactile3DButton(
                        text = "OCR",
                        icon = Icons.Default.TextFields,
                        onClick = { viewModel.processPdfToText(context, doc) },
                        style = Button3DStyle.ACCENT,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                        testTag = "reader_ocr_shortcut"
                    )

                    Tactile3DButton(
                        text = "Word",
                        icon = Icons.Default.Description,
                        onClick = { viewModel.convertToWord(context, doc) },
                        style = Button3DStyle.OUTLINE,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 7.dp),
                        testTag = "reader_word_shortcut"
                    )

                    Tactile3DButton(
                        text = "Excel",
                        icon = Icons.Default.TableChart,
                        onClick = { viewModel.convertToExcel(context, doc) },
                        style = Button3DStyle.OUTLINE,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 7.dp),
                        testTag = "reader_excel_shortcut"
                    )
                }
            }
        }

        // Main Document Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(0.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.8f, 4.0f)
                        val maxOffsetX = (size.width * (scale - 1f) / 2f).coerceAtLeast(0f)
                        val maxOffsetY = (size.height * (scale - 1f) / 2f).coerceAtLeast(0f)
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                            y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isLoadingPage) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = colors.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Rendering PDF Page ${currentPageIndex + 1}...",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            } else if (pageBitmap != null) {
                Box(
                    modifier = Modifier
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                        .padding(12.dp)
                        .shadow(12.dp, RoundedCornerShape(8.dp), spotColor = Color.Black.copy(alpha = 0.5f))
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                ) {
                    Image(
                        bitmap = pageBitmap!!.asImageBitmap(),
                        contentDescription = "PDF Page ${currentPageIndex + 1}",
                        modifier = Modifier.testTag("pdf_rendered_page_image")
                    )
                }
            }
        }

        // Bottom 3D Navigation Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(1.dp, colors.surfaceBorder)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Prev Page Button
                Tactile3DButton(
                    text = "Prev",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = {
                        viewModel.prevPage()
                        scale = 1f
                        offset = Offset.Zero
                    },
                    enabled = currentPageIndex > 0,
                    style = Button3DStyle.SECONDARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    testTag = "reader_prev_page"
                )

                // Page Indicator Pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.surfaceBorder, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "${currentPageIndex + 1} / ${doc.pageCount}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }

                // Zoom reset & Controls
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tactile3DIconButton(
                        icon = Icons.Default.ZoomOut,
                        onClick = {
                            scale = (scale - 0.3f).coerceAtLeast(0.8f)
                            if (scale <= 1.0f) offset = Offset.Zero
                        },
                        size = 38.dp,
                        iconSize = 18.dp,
                        testTag = "reader_zoom_out"
                    )

                    Tactile3DIconButton(
                        icon = Icons.Default.ZoomIn,
                        onClick = {
                            scale = (scale + 0.4f).coerceAtMost(4.0f)
                        },
                        size = 38.dp,
                        iconSize = 18.dp,
                        testTag = "reader_zoom_in"
                    )

                    // Next Page Button
                    Tactile3DButton(
                        text = "Next",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = {
                            viewModel.nextPage()
                            scale = 1f
                            offset = Offset.Zero
                        },
                        enabled = currentPageIndex < doc.pageCount - 1,
                        style = Button3DStyle.PRIMARY,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        testTag = "reader_next_page"
                    )
                }
            }
        }
    }
}
