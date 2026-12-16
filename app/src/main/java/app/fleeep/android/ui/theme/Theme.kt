package app.fleeep.android.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
    }
}

@Immutable
data class SoftPalette(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSurface: Color,
    val bgSecondary: Color,
    val bgSelected: Color,
    val floatingBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val iconMuted: Color,
    val border: Color,
    val borderStrong: Color,
    val divider: Color,
    val ink: Color,
    val onInk: Color,
    val accent: Color,
    val accentText: Color,
    val accentSoftBg: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val canvasDot: Color,
    val tileSurface: Color,
    val tileVoiceBg: Color,
    val tileVoiceIcon: Color,
)

val SoftLightPalette = SoftPalette(
    isDark = false,
    bgPrimary = Color(0xFFFAFAFA),
    bgSurface = Color(0xFFFFFFFF),
    bgSecondary = Color(0xFFF5F5F5),
    bgSelected = Color(0xFFEFEFEF),
    floatingBg = Color(0xF0FFFFFF),
    textPrimary = Color(0xFF141414),
    textSecondary = Color(0xFF666666),
    textTertiary = Color(0xFF757575),
    iconMuted = Color(0xFF999999),
    border = Color(0xFFE5E5E5),
    borderStrong = Color(0xFFD6D6D6),
    divider = Color(0xFFECECEC),
    ink = Color(0xFF141414),
    onInk = Color(0xFFFFFFFF),
    accent = Color(0xFF4389DF),
    accentText = Color(0xFF2166B5),
    accentSoftBg = Color(0xFFEBF3FC),
    success = Color(0xFF237A45),
    successBg = Color(0xFFE6F4EC),
    warning = Color(0xFF946200),
    warningBg = Color(0xFFFDF3DC),
    danger = Color(0xFFB42318),
    dangerBg = Color(0xFFFCE8E6),
    canvasDot = Color(0xFFDADADA),
    tileSurface = Color(0xFFF5F5F5),
    tileVoiceBg = Color(0xFF141414),
    tileVoiceIcon = Color(0xFFFFFFFF),
)

val SoftDarkPalette = SoftPalette(
    isDark = true,
    bgPrimary = Color(0xFF171717),
    bgSurface = Color(0xFF222222),
    bgSecondary = Color(0xFF292929),
    bgSelected = Color(0xFF333333),
    floatingBg = Color(0xF0222222),
    textPrimary = Color(0xFFF5F5F5),
    textSecondary = Color(0xFFB8B8B8),
    textTertiary = Color(0xFFA3A3A3),
    iconMuted = Color(0xFF858585),
    border = Color(0xFF3A3A3A),
    borderStrong = Color(0xFF4A4A4A),
    divider = Color(0xFF323232),
    ink = Color(0xFFF5F5F5),
    onInk = Color(0xFF141414),
    accent = Color(0xFF79B2FF),
    accentText = Color(0xFF79B2FF),
    accentSoftBg = Color(0xFF1F2D3D),
    success = Color(0xFF70D39A),
    successBg = Color(0xFF1C3628),
    warning = Color(0xFFF1C46D),
    warningBg = Color(0xFF382E18),
    danger = Color(0xFFFF8A80),
    dangerBg = Color(0xFF3E1F1E),
    canvasDot = Color(0xFF343434),
    tileSurface = Color(0xFF292929),
    tileVoiceBg = Color(0xFFF5F5F5),
    tileVoiceIcon = Color(0xFF141414),
)

val LocalSoftColors = staticCompositionLocalOf { SoftLightPalette }
val LocalReducedMotion = staticCompositionLocalOf { false }

val SoftStandardEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

object SoftTheme {
    val colors: SoftPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSoftColors.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

object FleeepColors {
    // Muted, refined quote card presets compatible with Soft Agent UI
    val QuotePresets = listOf(
        "#F3EAEB", // Soft porcelain rose
        "#F4F1E8", // Warm parchment
        "#EBF2EE", // Mist sage
        "#EBF1F7", // Cool cloud blue
        "#F0EEF6", // Soft iris grey
        "#EFEFEF", // Pure soft stone
    )

    // 11 Search color filter swatches (slightly softened saturation for harmony)
    val FilterSwatches = listOf(
        Pair("红", "#D4553B"),
        Pair("橙", "#E28E42"),
        Pair("黄", "#E5C453"),
        Pair("绿", "#5B9558"),
        Pair("青", "#338E79"),
        Pair("蓝", "#4389DF"),
        Pair("紫", "#7B5CA6"),
        Pair("粉", "#D488A9"),
        Pair("棕", "#885D3B"),
        Pair("米", "#CBC2B5"),
        Pair("黑", "#1F1F1F"),
    )
}

private fun buildColorScheme(p: SoftPalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.ink,
        onPrimary = p.onInk,
        secondary = p.accent,
        onSecondary = Color(0xFF141414),
        background = p.bgPrimary,
        onBackground = p.textPrimary,
        surface = p.bgSurface,
        onSurface = p.textPrimary,
        surfaceVariant = p.bgSecondary,
        onSurfaceVariant = p.textSecondary,
        outline = p.border,
    )
} else {
    lightColorScheme(
        primary = p.ink,
        onPrimary = p.onInk,
        secondary = p.accent,
        onSecondary = Color.White,
        background = p.bgPrimary,
        onBackground = p.textPrimary,
        surface = p.bgSurface,
        onSurface = p.textPrimary,
        surfaceVariant = p.bgSecondary,
        onSurfaceVariant = p.textSecondary,
        outline = p.border,
    )
}

private val SoftTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.5.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 21.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )
)

private val SoftShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FleeepTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (useDark) SoftDarkPalette else SoftLightPalette

    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    CompositionLocalProvider(
        LocalSoftColors provides palette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = buildColorScheme(palette),
            typography = SoftTypography,
            shapes = SoftShapes,
            content = content
        )
    }
}
