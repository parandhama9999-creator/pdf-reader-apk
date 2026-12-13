package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PageAnnotation
import com.example.model.PdfDocumentItem
import com.example.theme.AppTheme
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DIconButton
import com.example.ui.components.Tactile3DStamp
import com.example.viewmodel.AppScreen
import com.example.viewmodel.EditorTool
import com.example.viewmodel.PdfStudioViewModel

@Composable
fun PdfEditorScreen(
    doc: PdfDocumentItem,
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors

    val currentPageIndex by viewModel.currentPageIndex.collectAsState()
    val pageBitmap by viewModel.currentPageBitmap.collectAsState()
    val isLoadingPage by viewModel.isLoadingPage.collectAsState()

    val activeTool by viewModel.activeTool.collectAsState()
    val selectedColorHex by viewModel.selectedColor.collectAsState()
    val strokeWidth by viewModel.strokeWidth.collectAsState()
    val pageAnnotationsMap by viewModel.pageAnnotations.collectAsState()

    // Current page annotations
    val currentAnnotations = pageAnnotationsMap[currentPageIndex] ?: emptyList()

    // Active in-progress stroke while finger is dragging
    val livePoints = remember { mutableStateListOf<Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Dialog states
    var showTextDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }

    var showStampDialog by remember { mutableStateOf(false) }
    var showSignatureDialog by remember { mutableStateOf(false) }

    // Available colors for markup
    val colorPalette = listOf(
        0xFFEF4444, // Red
        0xFF3B82F6, // Blue
        0xFF10B981, // Green
        0xFFF59E0B, // Amber
        0xFF8B5CF6, // Purple
        0xFF0F172A  // Dark slate
    )

    // Text Annotation Dialog
    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Add Text Annotation", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Enter text to place onto document page:",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("e.g., Reviewed and Verified by Legal") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_text_annotation")
                    )
                }
            },
            confirmButton = {
                Tactile3DButton(
                    text = "Place Text",
                    onClick = {
                        if (textInput.isNotBlank()) {
                            // Place near upper-center
                            viewModel.addTextAnnotation(textInput, Offset(0.25f, 0.4f))
                            textInput = ""
                        }
                        showTextDialog = false
                    },
                    style = Button3DStyle.PRIMARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp,
                    testTag = "btn_confirm_text_annotation"
                )
            },
            dismissButton = {
                Tactile3DButton(
                    text = "Cancel",
                    onClick = { showTextDialog = false },
                    style = Button3DStyle.SECONDARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp
                )
            },
            containerColor = colors.surface
        )
    }

    // Stamp Selection Dialog
    if (showStampDialog) {
        AlertDialog(
            onDismissRequest = { showStampDialog = false },
            title = { Text("Select Document Stamp", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val stamps = listOf(
                        Triple("APPROVED", 0xFF16A34A, -12f),
                        Triple("CONFIDENTIAL", 0xFFDC2626, -14f),
                        Triple("REVIEWED", 0xFF2563EB, -10f),
                        Triple("PAID", 0xFF059669, -15f),
                        Triple("DRAFT", 0xFFD97706, -8f)
                    )
                    stamps.forEach { (label, colorHex, rotation) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.addStamp(label, colorHex, Offset(0.5f, 0.45f))
                                    showStampDialog = false
                                }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Tactile3DStamp(
                                text = label,
                                color = Color(colorHex),
                                rotation = rotation
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                Tactile3DButton(
                    text = "Close",
                    onClick = { showStampDialog = false },
                    style = Button3DStyle.SECONDARY,
                    cornerRad = 10.dp,
                    elevationDepth = 3.dp
                )
            },
            containerColor = colors.surface
        )
    }

    // Digital Signature Pad Dialog
    if (showSignatureDialog) {
        SignaturePadDialog(
            colors = colors,
            onDismiss = { showSignatureDialog = false },
            onSignatureConfirmed = { signatureStrokes ->
                if (signatureStrokes.isNotEmpty()) {
                    viewModel.addSignature(signatureStrokes, Offset(0.3f, 0.7f), canvasSize.width.toFloat())
                }
                showSignatureDialog = false
            }
        )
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
                        onClick = { viewModel.navigateTo(AppScreen.Reader(doc)) },
                        size = 40.dp,
                        iconSize = 20.dp,
                        testTag = "editor_back_button"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "PDF Editor",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Page ${currentPageIndex + 1} of ${doc.pageCount}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Undo Button
                    Tactile3DIconButton(
                        icon = Icons.AutoMirrored.Filled.Undo,
                        onClick = { viewModel.undoLastAnnotation() },
                        size = 38.dp,
                        iconSize = 18.dp,
                        testTag = "editor_undo_button"
                    )

                    // Clear Page Button
                    Tactile3DIconButton(
                        icon = Icons.Default.DeleteSweep,
                        onClick = { viewModel.clearAnnotationsForCurrentPage() },
                        size = 38.dp,
                        iconSize = 18.dp,
                        style = Button3DStyle.DANGER,
                        testTag = "editor_clear_button"
                    )

                    // Save & Export 3D Button
                    Tactile3DButton(
                        text = "Save",
                        icon = Icons.Default.Save,
                        onClick = {
                            viewModel.saveEditedPdf(context) { exportedFile ->
                                viewModel.shareFile(context, exportedFile, "application/pdf")
                            }
                        },
                        style = Button3DStyle.PRIMARY,
                        cornerRad = 10.dp,
                        elevationDepth = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        testTag = "editor_save_export_button"
                    )
                }
            }
        }

        // Main Editing Canvas with PDF Bitmap underneath
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoadingPage) {
                CircularProgressIndicator(color = colors.primary)
            } else if (pageBitmap != null) {
                Box(
                    modifier = Modifier
                        .shadow(12.dp, RoundedCornerShape(8.dp), spotColor = Color.Black.copy(alpha = 0.5f))
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                        .onSizeChanged { canvasSize = it }
                ) {
                    // 1. Rendered PDF Page
                    Image(
                        bitmap = pageBitmap!!.asImageBitmap(),
                        contentDescription = "PDF Page Canvas",
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    )

                    // 2. Interactive Drawing & Annotation Overlay Canvas
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .testTag("pdf_editor_interactive_canvas")
                            .pointerInput(activeTool) {
                                if (activeTool == EditorTool.PEN || activeTool == EditorTool.HIGHLIGHTER) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            if (canvasSize.width > 0 && canvasSize.height > 0) {
                                                livePoints.clear()
                                                livePoints.add(
                                                    Offset(
                                                        offset.x / canvasSize.width,
                                                        offset.y / canvasSize.height
                                                    )
                                                )
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            if (canvasSize.width > 0 && canvasSize.height > 0) {
                                                livePoints.add(
                                                    Offset(
                                                        change.position.x / canvasSize.width,
                                                        change.position.y / canvasSize.height
                                                    )
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            if (livePoints.size >= 2) {
                                                viewModel.addStroke(
                                                    livePoints.toList(),
                                                    isHighlighter = (activeTool == EditorTool.HIGHLIGHTER),
                                                    canvasWidthPx = canvasSize.width.toFloat()
                                                )
                                            }
                                            livePoints.clear()
                                        },
                                        onDragCancel = {
                                            livePoints.clear()
                                        }
                                    )
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height

                        // Draw already committed annotations
                        for (ann in currentAnnotations) {
                            when (ann) {
                                is PageAnnotation.Stroke -> {
                                    if (ann.points.size >= 2) {
                                        val path = Path().apply {
                                            moveTo(ann.points[0].x * w, ann.points[0].y * h)
                                            for (i in 1 until ann.points.size) {
                                                lineTo(ann.points[i].x * w, ann.points[i].y * h)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = Color(ann.colorHex).copy(
                                                alpha = if (ann.isHighlighter) 0.45f else 1.0f
                                            ),
                                            style = Stroke(
                                                width = ann.strokeWidth * w,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }

                                is PageAnnotation.Text -> {
                                    // Render text bounding badge
                                    drawCircle(
                                        color = Color(ann.colorHex),
                                        radius = 5f,
                                        center = Offset(ann.position.x * w, ann.position.y * h)
                                    )
                                }

                                is PageAnnotation.Signature -> {
                                    for (stroke in ann.strokes) {
                                        if (stroke.size >= 2) {
                                            val startX = ann.position.x * w
                                            val startY = ann.position.y * h
                                            val path = Path().apply {
                                                val k = ann.scale * w   // scale is relative to page width
                                                moveTo(startX + (stroke[0].x * k), startY + (stroke[0].y * k))
                                                for (i in 1 until stroke.size) {
                                                    lineTo(startX + (stroke[i].x * k), startY + (stroke[i].y * k))
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color(ann.colorHex),
                                                style = Stroke(
                                                    width = 2.5f * ann.scale * w,
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                }

                                is PageAnnotation.Stamp -> {}
                            }
                        }

                        // Draw live in-progress stroke
                        if (livePoints.size >= 2) {
                            val livePath = Path().apply {
                                moveTo(livePoints[0].x * w, livePoints[0].y * h)
                                for (i in 1 until livePoints.size) {
                                    lineTo(livePoints[i].x * w, livePoints[i].y * h)
                                }
                            }
                            val isHighlighter = activeTool == EditorTool.HIGHLIGHTER
                            drawPath(
                                path = livePath,
                                color = Color(selectedColorHex).copy(
                                    alpha = if (isHighlighter) 0.45f else 1.0f
                                ),
                                style = Stroke(
                                    width = if (isHighlighter) 14f else strokeWidth,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // Render Composited Text and Stamp Badges over canvas
                    for (ann in currentAnnotations) {
                        when (ann) {
                            is PageAnnotation.Text -> {
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (ann.position.x * canvasSize.width).roundToInt(),
                                                (ann.position.y * canvasSize.height).roundToInt()
                                            )
                                        }
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.9f))
                                        .border(1.dp, Color(ann.colorHex), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = ann.content,
                                        color = Color(ann.colorHex),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            is PageAnnotation.Stamp -> {
                                Box(
                                    modifier = Modifier
                                        .layout { measurable, constraints ->
                                            // centred on its position, like the exported PDF
                                            val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                                            layout(p.width, p.height) {
                                                p.place(
                                                    (ann.position.x * canvasSize.width).roundToInt() - p.width / 2,
                                                    (ann.position.y * canvasSize.height).roundToInt() - p.height / 2
                                                )
                                            }
                                        }
                                ) {
                                    Tactile3DStamp(
                                        text = ann.label,
                                        color = Color(ann.colorHex),
                                        rotation = ann.rotation
                                    )
                                }
                            }

                            else -> {}
                        }
                    }
                }
            }
        }

        // Bottom 3D Floating Tool Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(1.dp, colors.surfaceBorder)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Tool Category Buttons (Pen, Highlighter, Text, Stamp, Sign)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Pen
                    Tactile3DIconButton(
                        icon = Icons.Default.Draw,
                        onClick = { viewModel.setEditorTool(EditorTool.PEN) },
                        style = if (activeTool == EditorTool.PEN) Button3DStyle.PRIMARY else Button3DStyle.SECONDARY,
                        modifier = Modifier.weight(1f),
                        testTag = "tool_pen"
                    )

                    // Highlighter
                    Tactile3DIconButton(
                        icon = Icons.Default.BorderColor,
                        onClick = { viewModel.setEditorTool(EditorTool.HIGHLIGHTER) },
                        style = if (activeTool == EditorTool.HIGHLIGHTER) Button3DStyle.PRIMARY else Button3DStyle.SECONDARY,
                        modifier = Modifier.weight(1f),
                        testTag = "tool_highlighter"
                    )

                    // Text Annotation
                    Tactile3DIconButton(
                        icon = Icons.Default.TextFields,
                        onClick = {
                            viewModel.setEditorTool(EditorTool.TEXT)
                            showTextDialog = true
                        },
                        style = if (activeTool == EditorTool.TEXT) Button3DStyle.PRIMARY else Button3DStyle.SECONDARY,
                        modifier = Modifier.weight(1f),
                        testTag = "tool_text"
                    )

                    // Quick Stamps
                    Tactile3DIconButton(
                        icon = Icons.Default.Approval,
                        onClick = {
                            viewModel.setEditorTool(EditorTool.STAMP)
                            showStampDialog = true
                        },
                        style = if (activeTool == EditorTool.STAMP) Button3DStyle.PRIMARY else Button3DStyle.SECONDARY,
                        modifier = Modifier.weight(1f),
                        testTag = "tool_stamp"
                    )

                    // Digital Signature
                    Tactile3DIconButton(
                        icon = Icons.Default.Gesture,
                        onClick = {
                            viewModel.setEditorTool(EditorTool.SIGNATURE)
                            showSignatureDialog = true
                        },
                        style = if (activeTool == EditorTool.SIGNATURE) Button3DStyle.PRIMARY else Button3DStyle.SECONDARY,
                        modifier = Modifier.weight(1f),
                        testTag = "tool_signature"
                    )
                }

                // Color Palette & Stroke Width Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Color swatches
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        colorPalette.forEach { hex ->
                            val isSelected = selectedColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.3f),
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.setEditorColor(hex) }
                            )
                        }
                    }

                    // Stroke width selectors
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2f to "Fine", 5f to "Med", 10f to "Bold").forEach { (w, label) ->
                            val isSelected = strokeWidth == w
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) colors.primary else colors.surfaceElevated)
                                    .clickable { viewModel.setStrokeWidth(w) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) colors.textOnPrimary else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SignaturePadDialog(
    colors: com.example.theme.App3DColors,
    onDismiss: () -> Unit,
    onSignatureConfirmed: (List<List<Offset>>) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val currentStroke = remember { mutableStateListOf<Offset>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Draw Digital Signature", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Tactile3DIconButton(
                    icon = Icons.Default.Close,
                    onClick = onDismiss,
                    size = 32.dp,
                    iconSize = 16.dp
                )
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Sign your legal autograph inside the box below:",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentStroke.clear()
                                    currentStroke.add(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke.add(change.position)
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        strokes.add(currentStroke.toList())
                                    }
                                    currentStroke.clear()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Baselines
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(20f, size.height * 0.75f),
                            end = Offset(size.width - 20f, size.height * 0.75f),
                            strokeWidth = 1.5f
                        )

                        // Completed strokes
                        for (stroke in strokes) {
                            if (stroke.size >= 2) {
                                val p = Path().apply {
                                    moveTo(stroke[0].x, stroke[0].y)
                                    for (i in 1 until stroke.size) {
                                        lineTo(stroke[i].x, stroke[i].y)
                                    }
                                }
                                drawPath(
                                    path = p,
                                    color = Color(0xFF0F172A),
                                    style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        // Live stroke
                        if (currentStroke.size >= 2) {
                            val liveP = Path().apply {
                                moveTo(currentStroke[0].x, currentStroke[0].y)
                                for (i in 1 until currentStroke.size) {
                                    lineTo(currentStroke[i].x, currentStroke[i].y)
                                }
                            }
                            drawPath(
                                path = liveP,
                                color = Color(0xFF0F172A),
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Tactile3DButton(
                text = "Apply Signature",
                onClick = {
                    onSignatureConfirmed(strokes.toList())
                },
                enabled = strokes.isNotEmpty(),
                style = Button3DStyle.PRIMARY,
                cornerRad = 10.dp,
                elevationDepth = 3.dp,
                testTag = "btn_apply_signature"
            )
        },
        dismissButton = {
            Tactile3DButton(
                text = "Clear",
                onClick = {
                    strokes.clear()
                    currentStroke.clear()
                },
                style = Button3DStyle.SECONDARY,
                cornerRad = 10.dp,
                elevationDepth = 3.dp
            )
        },
        containerColor = colors.surface
    )
}
