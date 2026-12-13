package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.DocumentContentExtractor
import com.example.model.ConvertedFileItem
import com.example.model.DocSection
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
fun WordViewerScreen(
    doc: PdfDocumentItem,
    convertedFile: ConvertedFileItem?,
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    // Sample PDFs are instant; user PDFs show a placeholder until their text has been read
    val wordModel by produceState(DocumentContentExtractor.loadingWordModel(doc), doc) {
        value = DocumentContentExtractor.extractWordModel(doc)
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
                        testTag = "word_viewer_back_button"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "Word Document (.docx)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = convertedFile?.fileName ?: "${doc.title}.docx",
                            fontSize = 11.sp,
                            color = Color(0xFF38BDF8),
                            maxLines = 1,
                            modifier = Modifier.width(140.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Copy Text Button
                    Tactile3DIconButton(
                        icon = Icons.Default.ContentCopy,
                        onClick = {
                            val fullText = buildString {
                                appendLine(wordModel.title)
                                appendLine(wordModel.subtitle)
                                appendLine()
                                for (section in wordModel.sections) {
                                    when (section) {
                                        is DocSection.Header -> appendLine(section.text)
                                        is DocSection.Paragraph -> appendLine(section.text)
                                        is DocSection.BulletList -> section.items.forEach { appendLine("• $it") }
                                        is DocSection.Callout -> appendLine("${section.title}: ${section.message}")
                                        is DocSection.Table -> {
                                            appendLine(section.headers.joinToString(" | "))
                                            section.rows.forEach { appendLine(it.joinToString(" | ")) }
                                        }
                                    }
                                    appendLine()
                                }
                            }
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Word Content", fullText))
                            Toast.makeText(context, "Document text copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        size = 38.dp,
                        iconSize = 18.dp,
                        testTag = "btn_copy_word_text"
                    )

                    // Share .docx Button
                    Tactile3DButton(
                        text = "Share .docx",
                        icon = Icons.Default.Share,
                        onClick = {
                            if (convertedFile != null) {
                                viewModel.shareFile(context, File(convertedFile.filePath), convertedFile.format.mimeType)
                            } else {
                                viewModel.convertToWord(context, doc, openImmediately = false)
                            }
                        },
                        style = Button3DStyle.PRIMARY,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        testTag = "btn_share_word_file"
                    )
                }
            }
        }

        // Main Document Content (Word Document Sheet Style)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Conversion metadata card
            item {
                Tactile3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2563EB).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = Color(0xFF3B82F6),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Standard OpenXML Word Document (.docx)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Preserved typography, headings, tables & bullet lists. Fully compatible with MS Word, Google Docs & Apple Pages.",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // The Rendered Word Document Page Sheet (White paper background with drop shadow)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Document Title
                        Text(
                            text = wordModel.title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            fontFamily = FontFamily.Serif
                        )

                        // Subtitle
                        if (wordModel.subtitle.isNotBlank()) {
                            Text(
                                text = wordModel.subtitle,
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }

                        // Divider line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFE2E8F0))
                        )

                        // Sections
                        for (section in wordModel.sections) {
                            when (section) {
                                is DocSection.Header -> {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = section.text,
                                        fontSize = if (section.level == 1) 15.sp else 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (section.level == 1) Color(0xFF0F172A) else Color(0xFF0369A1)
                                    )
                                }

                                is DocSection.Paragraph -> {
                                    Text(
                                        text = section.text,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF334155),
                                        lineHeight = 18.sp,
                                        fontWeight = if (section.isBold) FontWeight.Bold else FontWeight.Normal
                                    )
                                }

                                is DocSection.BulletList -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        for (item in section.items) {
                                            Row(modifier = Modifier.padding(start = 8.dp)) {
                                                Text("• ", color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = item,
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF334155),
                                                    lineHeight = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                is DocSection.Callout -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFF0F9FF))
                                            .border(1.dp, Color(0xFFBAE6FD), RoundedCornerShape(6.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = section.title,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0369A1)
                                            )
                                            Text(
                                                text = section.message,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF0C4A6E)
                                            )
                                        }
                                    }
                                }

                                is DocSection.Table -> {
                                    // Word Table View
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(6.dp))
                                    ) {
                                        // Header row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFFF1F5F9))
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            section.headers.forEach { header ->
                                                Text(
                                                    text = header,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F172A),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        // Data rows
                                        section.rows.forEachIndexed { rIdx, row ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(if (rIdx % 2 == 1) Color(0xFFF8FAFC) else Color.White)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Row(modifier = Modifier.fillMaxWidth()) {
                                                    row.forEach { cell ->
                                                        Text(
                                                            text = cell,
                                                            fontSize = 10.5.sp,
                                                            color = Color(0xFF334155),
                                                            modifier = Modifier.weight(1f)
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
}
