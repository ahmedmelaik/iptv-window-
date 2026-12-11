package com.badboda.iptv.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The brand purple. */
val Accent = Color(0xFF8B6CFF)
val AccentLight = Color(0xFFB9A6FF)
val WatchedGreen = Color(0xFF4CD38A)
val ResumeAmber = Color(0xFFFFB648)

/** Dark: "Afterglow" — deep violet night with lavender accents and glass cards. */
val DarkColors = darkColorScheme(
    primary = Color(0xFFC3B2FF),
    onPrimary = Color(0xFF1B1340),
    primaryContainer = Color(0xFF3A2C78),
    onPrimaryContainer = Color(0xFFE9E2FF),
    secondary = Color(0xFFE2A9FF),
    onSecondary = Color(0xFF2A0F3A),
    secondaryContainer = Color(0xFFDCD0FF),
    onSecondaryContainer = Color(0xFF1E1640),
    background = Color(0xFF0D0A19),
    onBackground = Color(0xFFF2EEFF),
    surface = Color(0xFF1B1630),
    onSurface = Color(0xFFF2EEFF),
    surfaceVariant = Color(0xFF2A2342),
    onSurfaceVariant = Color(0xFFA9A1C8),
    surfaceContainer = Color(0xFF1E1835),
    surfaceContainerHigh = Color(0xFF241D3E),
    surfaceContainerHighest = Color(0xFF2A2347),
    outline = Color(0x2EFFFFFF),
    outlineVariant = Color(0x1FFFFFFF),
    error = Color(0xFFFF8A9A),
)

/** AMOLED: true black. */
val AmoledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color(0xFF0B0B0F),
    surfaceVariant = Color(0xFF16161C),
    surfaceContainer = Color(0xFF0B0B0F),
    surfaceContainerHigh = Color(0xFF111116),
    surfaceContainerHighest = Color(0xFF17171D),
    surfaceContainerLow = Color(0xFF060608),
    surfaceContainerLowest = Color.Black,
)

/** Light: soft neumorphic lavender-white. */
val LightColors = lightColorScheme(
    primary = Color(0xFF8C7AF2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4DEFF),
    onPrimaryContainer = Color(0xFF2B1F6B),
    secondary = Color(0xFFA46CF0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF8C7AF2),
    onSecondaryContainer = Color.White,
    background = Color(0xFFECEEF6),
    onBackground = Color(0xFF1E2036),
    surface = Color(0xFFF1F2F9),
    onSurface = Color(0xFF1E2036),
    surfaceVariant = Color(0xFFE3E5F0),
    onSurfaceVariant = Color(0xFF777B95),
    surfaceContainer = Color(0xFFF1F2F9),
    surfaceContainerHigh = Color(0xFFF3F4FA),
    surfaceContainerHighest = Color(0xFFF6F7FC),
    outline = Color(0xFFD3D6E6),
    outlineVariant = Color(0xFFE0E2EE),
    error = Color(0xFFE5484D),
)

@Immutable
data class AppStyle(
    val dark: Boolean,
    val base: Color,
    val glowA: Color,
    val glowB: Color,
    val card: Color,
    val cardEdgeTop: Color,
    val cardEdgeBottom: Color,
    val shadowLight: Color,
    val shadowDark: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val bar: Color,
    /** Rose glow at the bottom right. */
    val glowC: Color = Color(0xFFB0466E),
    /** The big floating panel. */
    val panel: Color = Color(0x12FFFFFF),
    /** Thin light edge on glass. */
    val glassEdge: Color = Color(0x29FFFFFF),
) {
    val accent: Brush get() = Brush.linearGradient(listOf(accentStart, accentEnd))
}

val DarkStyle = AppStyle(
    dark = true,
    base = Color(0xFF0D0A19),
    glowA = Color(0xFF6B3FD6),
    glowB = Color(0xFF3C1F86),
    card = Color(0x0FFFFFFF),
    cardEdgeTop = Color(0x29FFFFFF),
    cardEdgeBottom = Color(0x0FFFFFFF),
    shadowLight = Color.Transparent,
    shadowDark = Color(0x66000000),
    accentStart = Color(0xFFEDE6FF),
    accentEnd = Color(0xFFB59CFF),
    bar = Color(0xCC1A1530),
)

val AmoledStyle = DarkStyle.copy(
    base = Color.Black,
    glowA = Color.Transparent,
    glowB = Color.Transparent,
    card = Color(0x10FFFFFF),
    cardEdgeTop = Color(0x22FFFFFF),
    cardEdgeBottom = Color(0x08FFFFFF),
    bar = Color(0xF0000000),
    glowC = Color.Transparent,
    panel = Color(0x0DFFFFFF),
    glassEdge = Color(0x1FFFFFFF),
)

val LightStyle = AppStyle(
    dark = false,
    base = Color(0xFFECEEF6),
    glowA = Color(0xFFDCD4FF),
    glowB = Color(0xFFE9F0FF),
    card = Color(0x99FFFFFF),
    cardEdgeTop = Color(0xCCFFFFFF),
    cardEdgeBottom = Color(0x14000000),
    shadowLight = Color(0xFFFFFFFF),
    shadowDark = Color(0x33A3A9C7),
    accentStart = Color(0xFFB4A7FF),
    accentEnd = Color(0xFF8C7AF2),
    bar = Color(0xFFF1F2F9),
    glowC = Color(0xFFF6D3E6),
    panel = Color(0x8CFFFFFF),
    glassEdge = Color(0xE6FFFFFF),
)

val LocalAppStyle = staticCompositionLocalOf { DarkStyle }

/** True when shadows and glows are off (faster on slow PCs). */
val LocalLightEffects = staticCompositionLocalOf { false }

/**
 * App fonts: Ubuntu for Latin text, Noto Kufi Arabic for Arabic. Both are in one family, so a
 * mixed title such as "MBC مصر HD" can take each letter from the font that has it.
 */
object AppFonts {
    private fun f(name: String, weight: FontWeight) = Font("fonts/$name.ttf", weight)

    val family: FontFamily by lazy {
        FontFamily(
            f("ubuntu_regular", FontWeight.Normal),
            f("ubuntu_medium", FontWeight.Medium),
            f("ubuntu_bold", FontWeight.Bold),
            f("noto_kufi_arabic_regular", FontWeight.Normal),
            f("noto_kufi_arabic_medium", FontWeight.Medium),
            f("noto_kufi_arabic_bold", FontWeight.Bold),
        )
    }

    /** Arabic-first family for Arabic UI text. */
    val arabic: FontFamily by lazy {
        FontFamily(
            f("noto_kufi_arabic_regular", FontWeight.Normal),
            f("noto_kufi_arabic_medium", FontWeight.Medium),
            f("noto_kufi_arabic_bold", FontWeight.Bold),
            f("ubuntu_regular", FontWeight.Normal),
            f("ubuntu_medium", FontWeight.Medium),
            f("ubuntu_bold", FontWeight.Bold),
        )
    }
}

private fun appTypography(family: FontFamily): Typography {
    val d = Typography()
    val r = FontWeight.Normal
    val m = FontWeight.Medium
    val b = FontWeight.Bold
    return Typography(
        displayLarge = d.displayLarge.copy(fontFamily = family, fontWeight = b),
        displayMedium = d.displayMedium.copy(fontFamily = family, fontWeight = b),
        displaySmall = d.displaySmall.copy(fontFamily = family, fontWeight = b),
        headlineLarge = d.headlineLarge.copy(fontFamily = family, fontWeight = b),
        headlineMedium = d.headlineMedium.copy(fontFamily = family, fontWeight = b),
        headlineSmall = d.headlineSmall.copy(fontFamily = family, fontWeight = b),
        titleLarge = d.titleLarge.copy(fontFamily = family, fontWeight = b),
        titleMedium = d.titleMedium.copy(fontFamily = family, fontWeight = m),
        titleSmall = d.titleSmall.copy(fontFamily = family, fontWeight = m),
        bodyLarge = d.bodyLarge.copy(fontFamily = family, fontWeight = r),
        bodyMedium = d.bodyMedium.copy(fontFamily = family, fontWeight = r),
        bodySmall = d.bodySmall.copy(fontFamily = family, fontWeight = r),
        labelLarge = d.labelLarge.copy(fontFamily = family, fontWeight = m),
        labelMedium = d.labelMedium.copy(fontFamily = family, fontWeight = m),
        labelSmall = d.labelSmall.copy(fontFamily = family, fontWeight = m),
    )
}

private val typographyLatin by lazy { appTypography(AppFonts.family) }
private val typographyArabic by lazy { appTypography(AppFonts.arabic) }

@Composable
fun BadbodaTheme(dark: Boolean, amoled: Boolean, arabic: Boolean, lightEffects: Boolean, content: @Composable () -> Unit) {
    val typography = if (arabic) typographyArabic else typographyLatin
    val black = dark && amoled
    val colors = if (black) AmoledColors else if (dark) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(
            LocalAppStyle provides if (black) AmoledStyle else if (dark) DarkStyle else LightStyle,
            LocalLightEffects provides lightEffects,
            LocalContentColor provides colors.onBackground,
            LocalTextStyle provides typography.bodyMedium,
            content = content,
        )
    }
}

/** Full-screen background: big soft colour blobs (violet, rose) behind the floating glass. */
@Composable
fun Modifier.appBackground(): Modifier {
    val s = LocalAppStyle.current
    if (LocalLightEffects.current) return this.drawBehind { drawRect(s.base) }
    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val m = maxOf(w, h)
        fun blob(color: Color, alpha: Float, x: Float, y: Float, r: Float) =
            Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = Offset(w * x, h * y), radius = m * r)
        val a = blob(s.glowA, if (s.dark) 0.75f else 0.8f, 0.18f, 0.18f, 0.42f)
        val b = blob(s.glowC, if (s.dark) 0.55f else 0.6f, 0.88f, 0.85f, 0.45f)
        val c = blob(s.glowB, if (s.dark) 0.7f else 0.8f, 0.82f, 0.12f, 0.3f)
        onDrawBehind {
            drawRect(s.base)
            drawRect(a)
            drawRect(b)
            drawRect(c)
            if (s.dark) drawRect(Color(0x590A0714))
        }
    }
}

/** A sheet of frosted glass: the floating panel, side rail and the cards inside them. */
@Composable
fun Modifier.glass(shape: Shape, level: Int = 1): Modifier {
    val s = LocalAppStyle.current
    val fill = when (level) {
        0 -> s.panel
        else -> s.card
    }
    return this
        .then(if (!s.dark && !LocalLightEffects.current) Modifier.neuShadow(s, 28.dp, distance = 8.dp, blur = 24.dp) else Modifier)
        .clip(shape)
        .background(fill)
        .border(1.dp, s.glassEdge, shape)
}

/** Two soft shadows (light up-left, dark down-right): the neumorphic "lifted" look. */
fun Modifier.neuShadow(style: AppStyle, corner: Dp, distance: Dp = 6.dp, blur: Dp = 14.dp): Modifier =
    if (style.dark) this else this.drawBehind {
        val r = corner.toPx()
        val d = distance.toPx()
        val sigma = blur.toPx() / 2f
        drawIntoCanvas { canvas ->
            val rect = org.jetbrains.skia.RRect.makeXYWH(0f, 0f, size.width, size.height, r)
            fun shadow(dx: Float, dy: Float, color: Color) {
                val paint = org.jetbrains.skia.Paint().apply {
                    isAntiAlias = true
                    this.color = style.card.toArgb()
                    imageFilter = org.jetbrains.skia.ImageFilter.makeDropShadowOnly(dx, dy, sigma, sigma, color.toArgb())
                }
                canvas.nativeCanvas.drawRRect(rect, paint)
            }
            shadow(d, d, style.shadowDark)
            shadow(-d, -d, style.shadowLight)
        }
    }

/** A card: glass with a thin light edge (dark) or neumorphic (light). */
@Composable
fun Modifier.softCard(shape: Shape, corner: Dp, fill: Color? = null): Modifier {
    val s = LocalAppStyle.current
    if (LocalLightEffects.current) return this.clip(shape).background(fill ?: s.card)
    return this
        .neuShadow(s, corner)
        .clip(shape)
        .background(fill ?: s.card)
        .border(1.dp, Brush.verticalGradient(listOf(s.cardEdgeTop, s.cardEdgeBottom)), shape)
}
