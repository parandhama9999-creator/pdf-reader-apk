package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.DocumentContentExtractor
import com.example.model.ConvertedFileItem
import com.example.model.PdfDocumentItem
import com.example.theme.AppTheme
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DCard
import com.example.ui.components.Tactile3DIconButton
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel
import java.io.File

@Composable
fun ExcelViewerScreen(
    doc: PdfDocumentItem,
    convertedFile: ConvertedFileItem?,
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    // Sample PDFs are instant; user PDFs show a placeholder until their text has been read
    val excelTable by produceState(DocumentContentExtractor.loadingExcelTable(doc), doc) {
        value = DocumentContentExtractor.extractExcelTable(doc)
    }

    var searchQuery by remember { mutableStateOf("") }
    val horizontalScrollState = rememberScrollState()

    val filteredRows = remember(excelTable, searchQuery) {
        if (searchQuery.isBlank()) {
            excelTable.rows
        } else {
            excelTable.rows.filter { row ->
                row.any { cell -> cell.contains(searchQuery, ignoreCase = true) }
            }
        }
    }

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
                        testTag = "excel_viewer_back_button"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "Excel Spreadsheet (.xlsx)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = convertedFile?.fileName ?: "${doc.title}.xlsx",
                            fontSize = 11.sp,
                            color = Color(0xFF34D399),
                            maxLines = 1,
                            modifier = Modifier.width(140.dp)
                        )
                    }
                }

                // Share .xlsx Button
                Tactile3DButton(
                    text = "Share .xlsx",
                    icon = Icons.Default.Share,
                    onClick = {
                        if (convertedFile != null) {
                            viewModel.shareFile(context, File(convertedFile.filePath), convertedFile.format.mimeType)
                        } else {
                            viewModel.convertToExcel(context, doc, openImmediately = false)
                        }
                    },
                    style = Button3DStyle.PRIMARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    testTag = "btn_share_excel_file"
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
                .padding(top = 10.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Summary info & filter search
            Tactile3DCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF059669).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter table cells...", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("input_excel_search"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            focusedIndicatorColor = colors.primary,
                            unfocusedIndicatorColor = colors.surfaceBorder
                        )
                    )
                }
            }

            // Interactive Spreadsheet Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Table Title Tab (Excel Tab styling)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF047857))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Sheet1: ${excelTable.title}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Horizontally scrollable columns
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        Column {
                            // Column Letter Header Bar (A, B, C, D...)
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFFE2E8F0))
                                    .border(0.5.dp, Color(0xFFCBD5E1))
                            ) {
                                // Corner cell (index)
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("#", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                }

                                excelTable.headers.forEachIndexed { colIdx, _ ->
                                    val colLetter = ('A'.code + colIdx).toChar().toString()
                                    Box(
                                        modifier = Modifier
                                            .width(150.dp)
                                            .border(0.5.dp, Color(0xFFCBD5E1))
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(colLetter, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                                    }
                                }
                            }

                            // Named Column Headers Row
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFFF1F5F9))
                                    .border(0.5.dp, Color(0xFFCBD5E1))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("1", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                }

                                excelTable.headers.forEach { header ->
                                    Box(
                                        modifier = Modifier
                                            .width(150.dp)
                                            .border(0.5.dp, Color(0xFFCBD5E1))
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = header,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                }
                            }

                            // Data Rows
                            LazyColumn(
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                itemsIndexed(filteredRows) { rIdx, row ->
                                    val rowNum = rIdx + 2
                                    val isEven = rIdx % 2 == 0
                                    Row(
                                        modifier = Modifier
                                            .background(if (isEven) Color.White else Color(0xFFF8FAFC))
                                            .border(0.5.dp, Color(0xFFE2E8F0))
                                    ) {
                                        // Row index column
                                        Box(
                                            modifier = Modifier
                                                .width(42.dp)
                                                .background(Color(0xFFF1F5F9))
                                                .border(0.5.dp, Color(0xFFCBD5E1))
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$rowNum",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF64748B)
                                            )
                                        }

                                        // Row Cells
                                        row.forEach { cell ->
                                            val isNumber = cell.contains("$") || cell.replace(",", "").toDoubleOrNull() != null
                                            Box(
                                                modifier = Modifier
                                                    .width(150.dp)
                                                    .border(0.5.dp, Color(0xFFE2E8F0))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = cell,
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF1E293B),
                                                    fontFamily = if (isNumber) FontFamily.Monospace else FontFamily.Default,
                                                    textAlign = if (isNumber) TextAlign.End else TextAlign.Start,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }

                                // Summary row if present
                                if (excelTable.summaryValues != null) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .background(Color(0xFFECFDF5))
                                                .border(1.dp, Color(0xFF6EE7B7))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(42.dp)
                                                    .background(Color(0xFFD1FAE5))
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Σ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
                                            }

                                            excelTable.summaryValues.orEmpty().forEach { sumVal ->
                                                Box(
                                                    modifier = Modifier
                                                        .width(150.dp)
                                                        .border(0.5.dp, Color(0xFFA7F3D0))
                                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = sumVal,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF065F46),
                                                        textAlign = TextAlign.End,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
