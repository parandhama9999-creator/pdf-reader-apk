package com.example.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class ThemeType(val displayName: String, val subtitle: String) {
    CYBER_NEON("Cyber Neon", "Deep obsidian with vibrant cyan & violet 3D glow"),
    NEUMORPHIC_CLAY("Neumorphic Clay", "Tactile soft-pressed bone with slate accents"),
    EXECUTIVE_EMERALD("Executive Emerald", "Royal forest green with brushed gold 3D bevels"),
    CRIMSON_RUBY("Crimson Ruby", "Dark graphite with glossy ruby red 3D depth"),
    COBALT_GLACIER("Cobalt Glacier", "Arctic midnight navy with electric blue 3D bevels"),
    SUNSET_AMBER("Sunset Amber", "Espresso bronze with radiant amber 3D tactile buttons")
}

data class App3DColors(
    val type: ThemeType,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val primary: Color,
    val primaryVariant: Color,
    val primaryBevelTop: Color,
    val primaryBevelBottom: Color,
    val primaryShadow: Color,
    val secondary: Color,
    val secondaryBevelTop: Color,
    val secondaryBevelBottom: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textOnPrimary: Color,
    val cardGradientStart: Color,
    val cardGradientEnd: Color,
    val buttonGradientStart: Color,
    val buttonGradientEnd: Color
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(
            listOf(background, surface.copy(alpha = 0.95f))
        )

    val primary3DBrush: Brush
        get() = Brush.verticalGradient(
            listOf(buttonGradientStart, buttonGradientEnd)
        )

    val card3DBrush: Brush
        get() = Brush.verticalGradient(
            listOf(cardGradientStart, cardGradientEnd)
        )
}

val CyberNeonColors = App3DColors(
    type = ThemeType.CYBER_NEON,
    isDark = true,
    background = Color(0xFF080C14),
    surface = Color(0xFF0F172A),
    surfaceElevated = Color(0xFF1E293B),
    surfaceBorder = Color(0xFF334155),
    primary = Color(0xFF00F0FF),
    primaryVariant = Color(0xFF7928CA),
    primaryBevelTop = Color(0xFF80FAFF),
    primaryBevelBottom = Color(0xFF0090AA),
    primaryShadow = Color(0xFF003040),
    secondary = Color(0xFF243048),
    secondaryBevelTop = Color(0xFF3B4D72),
    secondaryBevelBottom = Color(0xFF141C2C),
    accent = Color(0xFFFF007A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textOnPrimary = Color(0xFF030712),
    cardGradientStart = Color(0xFF131D31),
    cardGradientEnd = Color(0xFF0C1322),
    buttonGradientStart = Color(0xFF22D3EE),
    buttonGradientEnd = Color(0xFF0891B2)
)

val NeumorphicClayColors = App3DColors(
    type = ThemeType.NEUMORPHIC_CLAY,
    isDark = false,
    background = Color(0xFFE8EDF2),
    surface = Color(0xFFEEF2F6),
    surfaceElevated = Color(0xFFF5F7FA),
    surfaceBorder = Color(0xFFD4DCE5),
    primary = Color(0xFF3B82F6),
    primaryVariant = Color(0xFF1D4ED8),
    primaryBevelTop = Color(0xFF93C5FD),
    primaryBevelBottom = Color(0xFF1E40AF),
    primaryShadow = Color(0xFF94A3B8),
    secondary = Color(0xFFE2E8F0),
    secondaryBevelTop = Color(0xFFFFFFFF),
    secondaryBevelBottom = Color(0xFFCBD5E1),
    accent = Color(0xFF10B981),
    textPrimary = Color(0xFF1E293B),
    textSecondary = Color(0xFF64748B),
    textOnPrimary = Color(0xFFFFFFFF),
    cardGradientStart = Color(0xFFF9FAFB),
    cardGradientEnd = Color(0xFFE5E9F0),
    buttonGradientStart = Color(0xFF60A5FA),
    buttonGradientEnd = Color(0xFF2563EB)
)

val ExecutiveEmeraldColors = App3DColors(
    type = ThemeType.EXECUTIVE_EMERALD,
    isDark = true,
    background = Color(0xFF051D15),
    surface = Color(0xFF0B2B20),
    surfaceElevated = Color(0xFF133E30),
    surfaceBorder = Color(0xFF1C5240),
    primary = Color(0xFFD4AF37),
    primaryVariant = Color(0xFFAA8012),
    primaryBevelTop = Color(0xFFF6E27A),
    primaryBevelBottom = Color(0xFF8B6508),
    primaryShadow = Color(0xFF3A2B03),
    secondary = Color(0xFF154133),
    secondaryBevelTop = Color(0xFF215B48),
    secondaryBevelBottom = Color(0xFF0B261D),
    accent = Color(0xFF10B981),
    textPrimary = Color(0xFFF7FDF9),
    textSecondary = Color(0xFFA7C4B7),
    textOnPrimary = Color(0xFF1A1303),
    cardGradientStart = Color(0xFF11382A),
    cardGradientEnd = Color(0xFF09241B),
    buttonGradientStart = Color(0xFFECC94B),
    buttonGradientEnd = Color(0xFFB7791F)
)

val CrimsonRubyColors = App3DColors(
    type = ThemeType.CRIMSON_RUBY,
    isDark = true,
    background = Color(0xFF111114),
    surface = Color(0xFF1B1B20),
    surfaceElevated = Color(0xFF26262D),
    surfaceBorder = Color(0xFF3D3D47),
    primary = Color(0xFFEF4444),
    primaryVariant = Color(0xFFB91C1C),
    primaryBevelTop = Color(0xFFF87171),
    primaryBevelBottom = Color(0xFF991B1B),
    primaryShadow = Color(0xFF450A0A),
    secondary = Color(0xFF2B2B33),
    secondaryBevelTop = Color(0xFF3B3B46),
    secondaryBevelBottom = Color(0xFF1E1E24),
    accent = Color(0xFFF59E0B),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFA1A1AA),
    textOnPrimary = Color(0xFFFFFFFF),
    cardGradientStart = Color(0xFF23232A),
    cardGradientEnd = Color(0xFF16161A),
    buttonGradientStart = Color(0xFFF87171),
    buttonGradientEnd = Color(0xFFDC2626)
)

val CobaltGlacierColors = App3DColors(
    type = ThemeType.COBALT_GLACIER,
    isDark = true,
    background = Color(0xFF091224),
    surface = Color(0xFF0F1F3D),
    surfaceElevated = Color(0xFF182E59),
    surfaceBorder = Color(0xFF294880),
    primary = Color(0xFF38BDF8),
    primaryVariant = Color(0xFF0284C7),
    primaryBevelTop = Color(0xFF7DD3FC),
    primaryBevelBottom = Color(0xFF0369A1),
    primaryShadow = Color(0xFF082F49),
    secondary = Color(0xFF1D3563),
    secondaryBevelTop = Color(0xFF294B8A),
    secondaryBevelBottom = Color(0xFF112242),
    accent = Color(0xFF818CF8),
    textPrimary = Color(0xFFF0F9FF),
    textSecondary = Color(0xFF94A3B8),
    textOnPrimary = Color(0xFF082F49),
    cardGradientStart = Color(0xFF172C54),
    cardGradientEnd = Color(0xFF0D1B36),
    buttonGradientStart = Color(0xFF38BDF8),
    buttonGradientEnd = Color(0xFF0284C7)
)

val SunsetAmberColors = App3DColors(
    type = ThemeType.SUNSET_AMBER,
    isDark = true,
    background = Color(0xFF18120E),
    surface = Color(0xFF261D17),
    surfaceElevated = Color(0xFF382B22),
    surfaceBorder = Color(0xFF523F32),
    primary = Color(0xFFF59E0B),
    primaryVariant = Color(0xFFD97706),
    primaryBevelTop = Color(0xFFFBBF24),
    primaryBevelBottom = Color(0xFFB45309),
    primaryShadow = Color(0xFF451A03),
    secondary = Color(0xFF362820),
    secondaryBevelTop = Color(0xFF4B392F),
    secondaryBevelBottom = Color(0xFF221914),
    accent = Color(0xFFFB923C),
    textPrimary = Color(0xFFFFFBEB),
    textSecondary = Color(0xFFD6C5B5),
    textOnPrimary = Color(0xFF291500),
    cardGradientStart = Color(0xFF34261E),
    cardGradientEnd = Color(0xFF1E1510),
    buttonGradientStart = Color(0xFFFBBF24),
    buttonGradientEnd = Color(0xFFD97706)
)

fun getColorsForTheme(type: ThemeType): App3DColors = when (type) {
    ThemeType.CYBER_NEON -> CyberNeonColors
    ThemeType.NEUMORPHIC_CLAY -> NeumorphicClayColors
    ThemeType.EXECUTIVE_EMERALD -> ExecutiveEmeraldColors
    ThemeType.CRIMSON_RUBY -> CrimsonRubyColors
    ThemeType.COBALT_GLACIER -> CobaltGlacierColors
    ThemeType.SUNSET_AMBER -> SunsetAmberColors
}

val LocalApp3DColors = compositionLocalOf { CrimsonRubyColors }

object AppTheme {
    val colors: App3DColors
        @Composable
        @ReadOnlyComposable
        get() = LocalApp3DColors.current
}

@Composable
fun AppTheme(
    themeType: ThemeType = ThemeType.CRIMSON_RUBY,
    content: @Composable () -> Unit
) {
    val colors = getColorsForTheme(themeType)
    androidx.compose.runtime.CompositionLocalProvider(
        LocalApp3DColors provides colors,
        content = content
    )
}
