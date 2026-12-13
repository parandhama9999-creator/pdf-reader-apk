package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ads.AdMobManager
import com.example.billing.AppProductItem
import com.example.billing.BillingManager
import com.example.theme.AppTheme
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DCard
import com.example.viewmodel.PdfStudioViewModel

@Composable
fun StoreScreen(
    viewModel: PdfStudioViewModel,
    onBackClick: () -> Unit
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val activity = context as? Activity

    val isPro by viewModel.billingManager.isPro.collectAsState()
    val isAdFree by viewModel.billingManager.isAdFree.collectAsState()
    val activePlan by viewModel.billingManager.activePlan.collectAsState()
    val ocrCredits by viewModel.billingManager.ocrCredits.collectAsState()
    val availableProducts by viewModel.billingManager.availableProducts.collectAsState()
    val billingMessage by viewModel.billingManager.billingStatusMessage.collectAsState()

    var selectedProduct by remember(availableProducts) {
        mutableStateOf(availableProducts.firstOrNull { it.productId == BillingManager.SUB_PRO_YEARLY }
            ?: availableProducts.firstOrNull())
    }

    var isWatchingRewarded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("store_screen_list"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("store_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pro Store & Upgrades",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }

                    // Plan Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isPro) Color(0xFFEAB308).copy(alpha = 0.25f) else colors.surfaceBorder.copy(alpha = 0.4f))
                            .border(
                                width = 1.dp,
                                color = if (isPro) Color(0xFFEAB308) else colors.surfaceBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isPro) Icons.Default.WorkspacePremium else Icons.Default.Star,
                                contentDescription = null,
                                tint = if (isPro) Color(0xFFEAB308) else colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = activePlan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPro) Color(0xFFEAB308) else colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Hero VIP 3D Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = if (isPro) Color(0xFFEAB308).copy(alpha = 0.4f) else colors.primaryShadow.copy(alpha = 0.4f),
                            spotColor = if (isPro) Color(0xFFEAB308).copy(alpha = 0.6f) else colors.primaryShadow.copy(alpha = 0.6f)
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                if (isPro) listOf(Color(0xFF2E2208), Color(0xFF140F04))
                                else listOf(colors.cardGradientStart, colors.cardGradientEnd)
                            )
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.verticalGradient(
                                if (isPro) listOf(Color(0xFFFFDF70), Color(0xFF997000))
                                else listOf(colors.primaryBevelTop, colors.primaryBevelBottom)
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // VIP Emblem
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        if (isPro) listOf(Color(0xFFFFDF70), Color(0xFFEAB308))
                                        else listOf(colors.primary, colors.primaryVariant)
                                    )
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPro) Icons.Default.WorkspacePremium else Icons.Default.Diamond,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (isPro) "VIP PRO ACTIVATED" else "PDF STUDIO PRO VIP",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = if (isPro) Color(0xFFFFDF70) else colors.primary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isPro)
                                "You have unlimited access to all document conversions, OCR features and zero ads forever."
                            else
                                "Unlock unlimited Word & Excel conversions, page-by-page OCR extraction and remove all AdMob advertisements.",
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Live Credits & Plan Stat Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "OCR CREDITS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = if (isPro) "UNLIMITED" else "$ocrCredits Left",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isPro) Color(0xFFEAB308) else colors.primary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(colors.surfaceBorder)
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "AD STATUS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = if (isAdFree) "NO ADS (VIP)" else "ADS ENABLED",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isAdFree) Color(0xFF10B981) else Color(0xFFF59E0B)
                                )
                            }
                        }
                    }
                }
            }

            // Plans Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Choose Your Pro Plan",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Cancel Anytime",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }

            // Subscriptions and In-App products
            val mainPlans = availableProducts.filter {
                it.productId == BillingManager.SUB_PRO_YEARLY ||
                it.productId == BillingManager.SUB_PRO_MONTHLY ||
                it.productId == BillingManager.INAPP_LIFETIME_PRO ||
                it.productId == BillingManager.INAPP_REMOVE_ADS
            }

            items(mainPlans) { product ->
                val isSelected = selectedProduct?.productId == product.productId
                val borderAnimColor by animateColorAsState(
                    targetValue = if (isSelected) colors.primary else colors.surfaceBorder.copy(alpha = 0.4f),
                    animationSpec = tween(250), label = "borderColor"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (isSelected) 8.dp else 2.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = if (isSelected) colors.primaryShadow.copy(alpha = 0.4f) else Color.Transparent
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSelected) colors.primary.copy(alpha = 0.08f)
                            else colors.surfaceElevated
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = borderAnimColor,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { selectedProduct = product }
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Radio / Selection Indicator
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (isSelected) colors.primary else colors.textSecondary.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .background(if (isSelected) colors.primary else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = product.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                product.badge?.let { badge ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (badge.contains("VALUE") || badge.contains("50%")) Color(0xFF10B981)
                                                else colors.primary
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = badge,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = product.description,
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                lineHeight = 15.sp
                            )

                            if (product.billingPeriod.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = product.billingPeriod,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = product.formattedPrice,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            // Primary Purchase Button
            item {
                val targetProduct = selectedProduct
                if (targetProduct != null) {
                    Tactile3DButton(
                        text = if (isPro && targetProduct.isSubscription) "Current Plan Active"
                        else "Purchase ${targetProduct.title} (${targetProduct.formattedPrice})",
                        onClick = {
                            if (activity != null) {
                                viewModel.billingManager.launchPurchase(activity, targetProduct)
                            } else {
                                viewModel.billingManager.simulatePurchase(targetProduct)
                            }
                        },
                        icon = Icons.Default.WorkspacePremium,
                        elevationDepth = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("purchase_primary_button")
                    )
                }
            }

            // Rewarded Ad Option: Earn Free OCR Credits
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = Color(0xFF10B981).copy(alpha = 0.3f)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF064E3B).copy(alpha = 0.6f), Color(0xFF022C22).copy(alpha = 0.8f))
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color(0xFF10B981).copy(alpha = 0.4f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "AdMob Rewarded Video",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Watch a short sponsored video for +5 free Photo to Text credits",
                                        fontSize = 11.sp,
                                        color = Color(0xFFA7F3D0)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Tactile3DButton(
                            text = if (isWatchingRewarded) "Showing Ad..." else "Watch Ad (+5 Free Credits)",
                            onClick = {
                                if (!isWatchingRewarded && activity != null) {
                                    isWatchingRewarded = true
                                    AdMobManager.showRewarded(
                                        activity = activity,
                                        onRewardEarned = { amount, _ ->
                                            viewModel.billingManager.addCredits(amount)
                                        },
                                        onAdDismissed = {
                                            isWatchingRewarded = false
                                        },
                                        onUnavailable = {
                                            Toast.makeText(context, "No ad available right now. Please try again shortly.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            icon = Icons.Default.AutoAwesome,
                            elevationDepth = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("watch_rewarded_ad_button")
                        )
                    }
                }
            }

            // Consumable Packs Section
            val consumablePlans = availableProducts.filter {
                it.productId == BillingManager.CONSUMABLE_OCR_50 ||
                it.productId == BillingManager.CONSUMABLE_OCR_200
            }

            item {
                Text(
                    text = "A La Carte OCR Credit Packs",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            items(consumablePlans) { consumable ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.surfaceBorder.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = consumable.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = consumable.description,
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Tactile3DButton(
                        text = consumable.formattedPrice,
                        onClick = {
                            if (activity != null) {
                                viewModel.billingManager.launchPurchase(activity, consumable)
                            } else {
                                viewModel.billingManager.simulatePurchase(consumable)
                            }
                        },
                        elevationDepth = 3.dp,
                        modifier = Modifier.height(38.dp)
                    )
                }
            }

            // Pro Features Breakdown Table
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.surfaceBorder.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Features Comparison",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Only list differences the app really enforces (ads and Photo to Text credits).
                    val features = listOf(
                        Triple("Banner ads", "Shown", "No ads"),
                        Triple("Photo to Text scans", "1 credit each", "Unlimited"),
                        Triple("PDF reader, editor & annotations", "Included", "Included"),
                        Triple("PDF to Word / Excel / Text", "Included", "Included"),
                        Triple("All 6 visual themes", "Included", "Included")
                    )

                    for ((feat, freeVal, proVal) in features) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = feat,
                                fontSize = 12.sp,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = freeVal,
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.primary.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = proVal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                        Divider(color = colors.surfaceBorder.copy(alpha = 0.3f), thickness = 0.5.dp)
                    }
                }
            }

            // Restore Purchases & Developer Sandbox Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Tactile3DButton(
                        text = "Restore Purchases",
                        onClick = { viewModel.billingManager.restorePurchases() },
                        icon = Icons.Default.Refresh,
                        elevationDepth = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    )

                    if (BuildConfig.DEBUG && (isPro || isAdFree)) {
                        Tactile3DButton(
                            text = "Reset to Free (debug)",
                            onClick = { viewModel.billingManager.resetToFreeTier() },
                            elevationDepth = 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        )
                    }
                }
            }
        }
    }
}
