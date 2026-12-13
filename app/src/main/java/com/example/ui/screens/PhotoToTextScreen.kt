package com.example.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdMobManager
import com.example.model.SamplePhotoItem
import com.example.theme.AppTheme
import com.example.ui.components.AdMobBanner
import com.example.ui.components.Button3DStyle
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DCard
import com.example.ui.components.Tactile3DIconButton
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhotoToTextScreen(
    viewModel: PdfStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()

    val samplePhotos by viewModel.samplePhotos.collectAsState()
    val isConverting by viewModel.isConverting.collectAsState()
    val conversionMessage by viewModel.conversionMessage.collectAsState()

    val isPro by viewModel.billingManager.isPro.collectAsState()
    val isAdFree by viewModel.billingManager.isAdFree.collectAsState()
    val ocrCredits by viewModel.billingManager.ocrCredits.collectAsState()
    var showOutOfCreditsDialog by remember { mutableStateOf(false) }

    val checkCreditAndExecute: (() -> Unit) -> Unit = { action ->
        if (viewModel.billingManager.hasOcrCredit()) {   // spent in processPhotoToText once text is found
            action()
        } else {
            showOutOfCreditsDialog = true
        }
    }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { capturedBitmap: Bitmap? ->
        if (capturedBitmap != null) {
            viewModel.processPhotoToText(context, capturedBitmap, "Captured Photo")
        }
    }

    // Gallery picker launcher (Zero permissions required with modern Photo Picker)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            scope.launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val source = ImageDecoder.createSource(context.contentResolver, selectedUri)
                            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                                decoder.isMutableRequired = true
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Media.getBitmap(context.contentResolver, selectedUri)
                        }
                    }
                    viewModel.processPhotoToText(context, bitmap, "Gallery Document")
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(context, "Failed to load photo: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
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
                        size = 42.dp,
                        iconSize = 20.dp,
                        testTag = "btn_back_home"
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "Photo to Text (OCR)",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Scan receipts, documents, whiteboard & photos",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                // Credits / VIP Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.navigateTo(AppScreen.Store) }
                        .background(if (isPro) Color(0xFFEAB308).copy(alpha = 0.2f) else colors.primary.copy(alpha = 0.15f))
                        .border(
                            1.dp,
                            if (isPro) Color(0xFFEAB308) else colors.primary.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isPro) Icons.Default.WorkspacePremium else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isPro) Color(0xFFEAB308) else colors.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPro) "VIP UNLIMITED" else "$ocrCredits CREDITS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPro) Color(0xFFEAB308) else colors.primary
                        )
                    }
                }
            }
        }

        // Out of Credits Dialog
        if (showOutOfCreditsDialog) {
            val activity = context as? Activity
            AlertDialog(
                onDismissRequest = { showOutOfCreditsDialog = false },
                title = {
                    Text(
                        text = "Out of OCR Credits",
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "You need 1 credit to extract text. Watch a quick sponsored video ad for +5 Free Credits or Upgrade to Pro VIP for Unlimited OCR!",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Tactile3DButton(
                            text = "Watch Ad (+5 Free Credits)",
                            icon = Icons.Default.PlayCircleOutline,
                            onClick = {
                                showOutOfCreditsDialog = false
                                if (activity != null) {
                                    AdMobManager.showRewarded(
                                        activity = activity,
                                        onRewardEarned = { amount, _ ->
                                            viewModel.billingManager.addCredits(amount)
                                        },
                                        onAdDismissed = {},
                                        onUnavailable = {
                                            Toast.makeText(context, "No ad available right now. Please try again shortly.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            style = Button3DStyle.ACCENT,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Tactile3DButton(
                            text = "Upgrade to VIP Pro",
                            icon = Icons.Default.WorkspacePremium,
                            onClick = {
                                showOutOfCreditsDialog = false
                                viewModel.navigateTo(AppScreen.Store)
                            },
                            style = Button3DStyle.PRIMARY,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    Tactile3DButton(
                        text = "Cancel",
                        onClick = { showOutOfCreditsDialog = false },
                        style = Button3DStyle.SECONDARY,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                },
                containerColor = colors.surface,
                shape = RoundedCornerShape(18.dp)
            )
        }

        // Loading scanner indicator
        AnimatedVisibility(visible = isConverting) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primary.copy(alpha = 0.12f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary
                    )
                    Text(
                        text = conversionMessage.ifBlank { "Scanning text with Google ML Kit..." },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Capture Cards
            item {
                Column {
                    Text(
                        text = "CAPTURE OR UPLOAD",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Take Photo Camera Card
                        CaptureActionCard(
                            title = "Take Photo",
                            subtitle = "Capture via Camera",
                            icon = Icons.Default.CameraAlt,
                            accentColor = Color(0xFFEF4444),
                            modifier = Modifier.weight(1f),
                            testTag = "btn_capture_camera",
                            onClick = {
                                checkCreditAndExecute {
                                    cameraLauncher.launch(null)
                                }
                            }
                        )

                        // Pick Gallery Card
                        CaptureActionCard(
                            title = "Choose Photo",
                            subtitle = "Pick from Gallery",
                            icon = Icons.Default.PhotoLibrary,
                            accentColor = Color(0xFF3B82F6),
                            modifier = Modifier.weight(1f),
                            testTag = "btn_pick_gallery",
                            onClick = {
                                checkCreditAndExecute {
                                    galleryLauncher.launch(
                                        androidx.activity.result.PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }

            // Info feature highlight
            item {
                Tactile3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Scanner,
                                contentDescription = "OCR Engine",
                                tint = colors.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "On-Device Neural OCR",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Instant offline text recognition. Export to .txt, Word .docx, PDF & Markdown.",
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Preloaded Sample Document Photos (For Instant Testing)
            item {
                Text(
                    text = "SAMPLE DOCUMENT PHOTOS (INSTANT DEMO)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = colors.textSecondary
                )
            }

            items(samplePhotos) { sample ->
                SamplePhotoCard(
                    sample = sample,
                    onClick = {
                        checkCreditAndExecute {
                            scope.launch {
                                try {
                                    val bmp = withContext(Dispatchers.IO) {
                                        BitmapFactory.decodeFile(sample.filePath)
                                    }
                                    if (bmp != null) {
                                        viewModel.processPhotoToText(context, bmp, sample.title)
                                    } else {
                                        Toast.makeText(context, "Could not load sample image", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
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

@Composable
private fun CaptureActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val colors = AppTheme.colors

    Tactile3DCard(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SamplePhotoCard(
    sample: SamplePhotoItem,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors

    Tactile3DCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sample_photo_${sample.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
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
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = sample.title,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = sample.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = sample.description,
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Tactile3DButton(
                text = "Extract Text",
                icon = Icons.Default.TextFields,
                onClick = onClick,
                style = Button3DStyle.PRIMARY,
                cornerRad = 10.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                testTag = "btn_scan_${sample.id}"
            )
        }
    }
}
