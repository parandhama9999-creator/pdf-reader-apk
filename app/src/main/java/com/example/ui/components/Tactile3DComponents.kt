package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theme.AppTheme

enum class Button3DStyle {
    PRIMARY,
    SECONDARY,
    ACCENT,
    DANGER,
    OUTLINE
}

@Composable
fun Tactile3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: Button3DStyle = Button3DStyle.PRIMARY,
    enabled: Boolean = true,
    testTag: String = "tactile_button_${text.lowercase().replace(" ", "_")}",
    cornerRad: Dp = 14.dp,
    elevationDepth: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 13.dp)
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val colors = AppTheme.colors

    val currentOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) elevationDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "button_press_offset"
    )

    val (faceBrush, bevelTop, bevelBottom, shadowColor, textColor) = when (style) {
        Button3DStyle.PRIMARY -> ButtonColorsConfig(
            brush = colors.primary3DBrush,
            bevelTop = colors.primaryBevelTop.copy(alpha = 0.8f),
            bevelBottom = colors.primaryBevelBottom,
            shadow = colors.primaryShadow,
            textColor = colors.textOnPrimary
        )
        Button3DStyle.SECONDARY -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(colors.surfaceElevated, colors.surface)
            ),
            bevelTop = colors.secondaryBevelTop.copy(alpha = 0.4f),
            bevelBottom = colors.secondaryBevelBottom,
            shadow = Color.Black.copy(alpha = 0.35f),
            textColor = colors.textPrimary
        )
        Button3DStyle.ACCENT -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(colors.accent.copy(alpha = 0.9f), colors.accent)
            ),
            bevelTop = Color.White.copy(alpha = 0.6f),
            bevelBottom = colors.accent.copy(alpha = 0.6f),
            shadow = Color.Black.copy(alpha = 0.4f),
            textColor = Color.White
        )
        Button3DStyle.DANGER -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFF87171), Color(0xFFDC2626))
            ),
            bevelTop = Color(0xFFFCA5A5),
            bevelBottom = Color(0xFF991B1B),
            shadow = Color(0xFF450A0A),
            textColor = Color.White
        )
        Button3DStyle.OUTLINE -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(colors.surface.copy(alpha = 0.7f), colors.surface.copy(alpha = 0.9f))
            ),
            bevelTop = colors.primary.copy(alpha = 0.6f),
            bevelBottom = colors.primaryVariant.copy(alpha = 0.4f),
            shadow = Color.Black.copy(alpha = 0.2f),
            textColor = colors.primary
        )
    }

    val shape = RoundedCornerShape(cornerRad)

    Box(
        modifier = modifier
            .testTag(testTag)
            .defaultMinSize(minHeight = 48.dp)
            .drawBehind {
                if (enabled) {
                    val cornerPx = cornerRad.toPx()
                    val depthPx = elevationDepth.toPx()
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(0f, depthPx),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    drawRoundRect(
                        color = bevelBottom,
                        topLeft = Offset(0f, depthPx * 0.7f),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                }
            }
            .offset(y = currentOffset)
            .clip(shape)
            .background(if (enabled) faceBrush else Brush.linearGradient(listOf(Color.Gray, Color.DarkGray)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (enabled) bevelTop else Color.Transparent,
                        if (enabled) bevelBottom.copy(alpha = 0.3f) else Color.Transparent
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) textColor else Color.LightGray,
                    modifier = Modifier
                        .size(20.dp)
                        .padding(end = 8.dp)
                )
            }
            Text(
                text = text,
                color = if (enabled) textColor else Color.LightGray,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
        }
    }
}

private data class ButtonColorsConfig(
    val brush: Brush,
    val bevelTop: Color,
    val bevelBottom: Color,
    val shadow: Color,
    val textColor: Color
)

@Composable
fun Tactile3DIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    style: Button3DStyle = Button3DStyle.SECONDARY,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    testTag: String = "tactile_icon_button"
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colors = AppTheme.colors

    val elevationDepth = 3.dp
    val currentOffset by animateDpAsState(
        targetValue = if (isPressed) elevationDepth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "icon_press_offset"
    )

    val (faceBrush, bevelTop, bevelBottom, shadowColor, tintColor) = when (style) {
        Button3DStyle.PRIMARY -> ButtonColorsConfig(
            brush = colors.primary3DBrush,
            bevelTop = colors.primaryBevelTop.copy(alpha = 0.8f),
            bevelBottom = colors.primaryBevelBottom,
            shadow = colors.primaryShadow,
            textColor = colors.textOnPrimary
        )
        Button3DStyle.SECONDARY -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(colors.surfaceElevated, colors.surface)
            ),
            bevelTop = colors.secondaryBevelTop.copy(alpha = 0.4f),
            bevelBottom = colors.secondaryBevelBottom,
            shadow = Color.Black.copy(alpha = 0.4f),
            textColor = colors.textPrimary
        )
        Button3DStyle.ACCENT -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(colors.accent.copy(alpha = 0.9f), colors.accent)
            ),
            bevelTop = Color.White.copy(alpha = 0.7f),
            bevelBottom = colors.accent.copy(alpha = 0.6f),
            shadow = Color.Black.copy(alpha = 0.4f),
            textColor = Color.White
        )
        Button3DStyle.DANGER -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFF87171), Color(0xFFDC2626))
            ),
            bevelTop = Color(0xFFFCA5A5),
            bevelBottom = Color(0xFF991B1B),
            shadow = Color(0xFF450A0A),
            textColor = Color.White
        )
        Button3DStyle.OUTLINE -> ButtonColorsConfig(
            brush = Brush.verticalGradient(
                listOf(colors.surface, colors.surfaceElevated)
            ),
            bevelTop = colors.primary.copy(alpha = 0.5f),
            bevelBottom = colors.surfaceBorder,
            shadow = Color.Black.copy(alpha = 0.3f),
            textColor = colors.primary
        )
    }

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .testTag(testTag)
            .size(size)
            .drawBehind {
                val cornerPx = 14.dp.toPx()
                val depthPx = elevationDepth.toPx()
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(0f, depthPx),
                    size = Size(this.size.width, this.size.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )
                drawRoundRect(
                    color = bevelBottom,
                    topLeft = Offset(0f, depthPx * 0.7f),
                    size = Size(this.size.width, this.size.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )
            }
            .offset(y = currentOffset)
            .clip(shape)
            .background(faceBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(bevelTop, bevelBottom.copy(alpha = 0.3f))
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tintColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun Tactile3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderHighlight: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = AppTheme.colors

    Box(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(colors.card3DBrush)
            .then(
                if (borderHighlight) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                colors.surfaceBorder.copy(alpha = 0.8f),
                                colors.surfaceBorder.copy(alpha = 0.2f)
                            )
                        ),
                        shape = shape
                    )
                } else Modifier
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun Tactile3DSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "tactile_segmented_control"
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                val currentOffset by animateDpAsState(
                    targetValue = if (isSelected) 0.dp else 2.dp,
                    label = "seg_offset"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 42.dp)
                        .offset(y = currentOffset)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(colors.primary3DBrush)
                                    .border(
                                        1.dp,
                                        colors.primaryBevelTop.copy(alpha = 0.6f),
                                        RoundedCornerShape(12.dp)
                                    )
                            } else {
                                Modifier.background(Color.Transparent)
                            }
                        )
                        .clickable {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onItemSelected(index)
                            }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) colors.textOnPrimary else colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun Tactile3DStamp(
    text: String,
    color: Color,
    rotation: Float = -12f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .rotate(rotation)
            .border(
                width = 3.dp,
                color = color.copy(alpha = 0.9f),
                shape = RoundedCornerShape(8.dp)
            )
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
