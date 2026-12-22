package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.runtime.staticCompositionLocalOf
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.ui.theme.ThemeColorPalette

/** The rendered places behind the app, one per complete theme. */
enum class WfScene { PADRAO, NEON, CINEMA, VERDE, AERO }

/** What a complete WATCHFIRST theme changes beyond the palette: scene, buttons, cards and the brand line. */
@Immutable
data class WfLook(
    /** Null keeps a plain background (Preto puro and the older button colours). */
    val scene: WfScene?,
    /** Frutiger Aero: dark text over light glass. */
    val light: Boolean = false,
    /** Primary button, top to bottom. */
    val button: List<Color>,
    val onButton: Color,
    val buttonBorder: Color = Color.Transparent,
    /** Brand line: slanted markers, progress, focus and the light that crosses the screen. */
    val line: List<Color>,
    val secondaryButton: Color,
    val secondaryBorder: Color,
    val posterBorder: Color,
    val posterBorderWidth: Dp = 1.dp,
    /** How much of the film's own colour reaches the background. */
    val ambient: Float = 0f,
    val wordmark: Color,
    val wordmarkAccent: Color,
    /** Small highlighted text, such as the chosen tab. */
    val accentText: Color = wordmarkAccent,
) {
    val lineBrush: Brush get() = Brush.linearGradient(line, start = Offset.Zero, end = Offset.Infinite)
    val buttonBrush: Brush get() = Brush.verticalGradient(button)
}

private val Padrao = WfLook(
    scene = WfScene.PADRAO,
    button = listOf(Color(0xFF39FF14), Color(0xFF39FF14)),
    onButton = Color(0xFF071108),
    line = listOf(Color(0xFF39FF14), Color(0xFF20C987)),
    secondaryButton = Color(0xE617212B),
    secondaryBorder = Color(0x24FFFFFF),
    posterBorder = Color(0x14FFFFFF),
    ambient = 0.14f,
    wordmark = Color(0xFFF5F8FA),
    wordmarkAccent = Color(0xFF39FF14),
)

private val Neon = WfLook(
    scene = WfScene.NEON,
    button = listOf(Color(0xFFFF9BE8), Color(0xFFFF4FCE), Color(0xFFE23CD6)),
    onButton = Color(0xFF21021C),
    line = listOf(Color(0xFFFF4FCE), Color(0xFF29E0FF)),
    secondaryButton = Color(0xE61D0F42),
    secondaryBorder = Color(0x668F6BFF),
    posterBorder = Color(0x558F6BFF),
    ambient = 0.30f,
    wordmark = Color.White,
    wordmarkAccent = Color(0xFFFF6FDB),
)

private val Cinema = WfLook(
    scene = WfScene.CINEMA,
    button = listOf(Color(0xFFFFF0C2), Color(0xFFEEC469), Color(0xFFC68F33)),
    onButton = Color(0xFF2A1402),
    line = listOf(Color(0xFFFFE9B0), Color(0xFFC68F33)),
    secondaryButton = Color(0xE82A070D),
    secondaryBorder = Color(0x70D9A94C),
    posterBorder = Color(0xFFC99A45),
    posterBorderWidth = 1.5.dp,
    wordmark = Color(0xFFFFF6E6),
    wordmarkAccent = Color(0xFFEEC469),
    accentText = Color(0xFFF3CF7E),
)

private val PretoPuro = WfLook(
    scene = null,
    button = listOf(Color.White, Color.White),
    onButton = Color.Black,
    line = listOf(Color(0xFF39FF14), Color(0xFF20C987)),
    secondaryButton = Color(0xFF0C0C0C),
    secondaryBorder = Color(0x2BFFFFFF),
    posterBorder = Color(0x14FFFFFF),
    wordmark = Color.White,
    wordmarkAccent = Color(0xFF39FF14),
)

private val VerdeOuro = WfLook(
    scene = WfScene.VERDE,
    button = listOf(Color(0xFF5FE39A), Color(0xFF21A863), Color(0xFF168A4E)),
    onButton = Color(0xFF04130A),
    buttonBorder = Color(0xFFE6BF68),
    line = listOf(Color(0xFF3DDC84), Color(0xFFE6BF68)),
    secondaryButton = Color(0xEE07180F),
    secondaryBorder = Color(0x73D9B25F),
    posterBorder = Color(0x66D9B25F),
    ambient = 0.28f,
    wordmark = Color(0xFFF3F7EE),
    wordmarkAccent = Color(0xFF4FE092),
    accentText = Color(0xFFECCA7A),
)

private val Aero = WfLook(
    scene = WfScene.AERO,
    light = true,
    button = listOf(Color(0xFFEAFFD0), Color(0xFFB4F26D), Color(0xFF7BDC2C), Color(0xFFA9F35C)),
    onButton = Color(0xFF042B14),
    buttonBorder = Color(0x994C9A18),
    line = listOf(Color(0xFF1596E8), Color(0xFF54C11F)),
    secondaryButton = Color(0xF2EFF9FF),
    secondaryBorder = Color.White,
    posterBorder = Color.White,
    posterBorderWidth = 2.dp,
    wordmark = Color(0xFF06304D),
    wordmarkAccent = Color(0xFF0B6FB8),
    accentText = Color(0xFF0A5F9E),
)

/** The older button colours keep the plain dark background and only recolour the new shapes. */
private fun plain(palette: ThemeColorPalette) = WfLook(
    scene = null,
    button = listOf(palette.secondary, palette.secondary),
    onButton = palette.onSecondary,
    line = palette.accentGradient.takeIf { it.size >= 2 } ?: listOf(palette.secondary, palette.secondaryVariant),
    secondaryButton = palette.backgroundCard,
    secondaryBorder = Color(0x24FFFFFF),
    posterBorder = Color(0x14FFFFFF),
    wordmark = Color(0xFFF5F8FA),
    wordmarkAccent = palette.secondary,
)

fun wfLook(theme: AppTheme, palette: ThemeColorPalette): WfLook = when (theme) {
    AppTheme.WHITE -> Padrao
    AppTheme.NEON -> Neon
    AppTheme.CINEMA -> Cinema
    AppTheme.PRETO_PURO -> PretoPuro
    AppTheme.VERDE_OURO -> VerdeOuro
    AppTheme.FRUTIGER_AERO -> Aero
    else -> plain(palette)
}

val NuvioTheme.wfLook: WfLook
    @Composable
    @ReadOnlyComposable
    get() = LocalWfLook.current

internal val LocalWfLook = staticCompositionLocalOf { Padrao }
