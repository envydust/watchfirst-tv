package com.nuvio.tv.ui.theme

import androidx.compose.ui.graphics.Color
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.CustomThemeColors

data class ThemeColorPalette(
    val secondary: Color,
    val secondaryVariant: Color,
    val onSecondary: Color = NuvioPrimitives.white,
    val onSecondaryVariant: Color = NuvioPrimitives.white,
    val accentGradient: List<Color> = listOf(secondary),
    val focusRing: Color,
    val focusRingGradient: List<Color> = listOf(focusRing),
    val focusBackground: Color,
    val background: Color = NuvioPrimitives.neutral950,
    val backgroundElevated: Color = NuvioPrimitives.neutral900,
    val backgroundCard: Color = NuvioPrimitives.neutral825,
    val surface: Color = NuvioPrimitives.neutral875,
    val surfaceVariant: Color = NuvioPrimitives.neutral800,
    val panel: Color = NuvioPrimitives.neutral900,
    val overlay: Color = Color(0xD9000000),
    val field: Color = NuvioPrimitives.neutral850,
    val menu: Color = NuvioPrimitives.neutral875,
    val modal: Color = NuvioPrimitives.neutral900,
    val playerOverlay: Color = Color(0xCC000000),
    /** Dark text over light surfaces (Frutiger Aero). */
    val light: Boolean = false,
    val textPrimary: Color = NuvioPrimitives.white,
    val textSecondary: Color = NuvioPrimitives.neutral400,
    val textMuted: Color = NuvioPrimitives.neutral600,
    val borderDefault: Color = NuvioPrimitives.neutral750
)

object ThemeColors {
    val Crimson = ThemeColorPalette(
        secondary = NuvioPrimitives.red500,
        secondaryVariant = NuvioPrimitives.red600,
        focusRing = NuvioPrimitives.red300,
        focusBackground = Color(0xFF3D1A1A),
        backgroundCard = Color(0xFF241A1A)
    )

    val Ocean = ThemeColorPalette(
        secondary = NuvioPrimitives.blue500,
        secondaryVariant = NuvioPrimitives.blue700,
        focusRing = NuvioPrimitives.blue300,
        focusBackground = Color(0xFF1A2D3D),
        background = Color(0xFF0D0D0F),
        backgroundElevated = Color(0xFF1A1A1E),
        backgroundCard = Color(0xFF1A1F24)
    )

    val Violet = ThemeColorPalette(
        secondary = NuvioPrimitives.violet500,
        secondaryVariant = NuvioPrimitives.violet700,
        focusRing = NuvioPrimitives.violet300,
        focusBackground = Color(0xFF2D1A3D),
        background = Color(0xFF0D0D0F),
        backgroundElevated = Color(0xFF1A1A1E),
        backgroundCard = Color(0xFF1F1A24)
    )

    val Emerald = ThemeColorPalette(
        secondary = NuvioPrimitives.green500,
        secondaryVariant = NuvioPrimitives.green700,
        focusRing = NuvioPrimitives.green300,
        focusBackground = Color(0xFF1A3D1E),
        backgroundCard = Color(0xFF1A241A)
    )

    val Amber = ThemeColorPalette(
        secondary = NuvioPrimitives.amber500,
        secondaryVariant = NuvioPrimitives.amber700,
        focusRing = NuvioPrimitives.amber300,
        focusBackground = Color(0xFF3D2D1A),
        background = Color(0xFF0F0D0D),
        backgroundElevated = Color(0xFF1E1A1A),
        backgroundCard = Color(0xFF24201A)
    )

    val Rose = ThemeColorPalette(
        secondary = NuvioPrimitives.rose500,
        secondaryVariant = NuvioPrimitives.rose700,
        focusRing = NuvioPrimitives.rose300,
        focusBackground = Color(0xFF3D1A2D),
        backgroundCard = Color(0xFF241A1F)
    )

    // WATCHFIRST: the PC app's palette (neon green signal over blue-black grounds), white focus frame for the remote.
    val White = ThemeColorPalette(
        secondary = Color(0xFF39FF14),
        secondaryVariant = Color(0xFF20C987),
        onSecondary = Color(0xFF071108),
        onSecondaryVariant = Color(0xFF071108),
        accentGradient = listOf(Color(0xFF39FF14), Color(0xFF20C987)),
        focusRing = NuvioPrimitives.white,
        focusBackground = Color(0xFF153523),
        background = Color(0xFF080C10),
        backgroundElevated = Color(0xFF111820),
        backgroundCard = Color(0xFF17212B),
        surface = Color(0xFF111820),
        surfaceVariant = Color(0xFF17212B),
        panel = Color(0xFF0D1319),
        field = Color(0xFF17212B),
        menu = Color(0xFF111820),
        modal = Color(0xFF111820)
    )

    val Neon = ThemeColorPalette(
        secondary = Color(0xFFFF6FDB),
        secondaryVariant = Color(0xFF29E0FF),
        accentGradient = listOf(Color(0xFFFF4FCE), Color(0xFF29E0FF)),
        onSecondary = Color(0xFF21021C),
        onSecondaryVariant = Color(0xFF04202A),
        focusRing = Color(0xFF29E0FF),
        focusBackground = Color(0xFF33155F),
        background = Color(0xFF0B0620),
        backgroundElevated = Color(0xFF150A31),
        backgroundCard = Color(0xFF1D0F42),
        textSecondary = Color(0xFFC9BFE8),
        textMuted = Color(0xFFA79BCB),
        borderDefault = Color(0xFF3A2770),
        surface = Color(0xFF150A31),
        surfaceVariant = Color(0xFF1D0F42),
        panel = Color(0xFF150A31),
        field = Color(0xFF1D0F42),
        menu = Color(0xFF150A31),
        modal = Color(0xFF150A31),
    )

    val Cinema = ThemeColorPalette(
        secondary = Color(0xFFF3CF7E),
        secondaryVariant = Color(0xFFC68F33),
        accentGradient = listOf(Color(0xFFFFE9B0), Color(0xFFC68F33)),
        onSecondary = Color(0xFF2A1402),
        onSecondaryVariant = Color(0xFF2A1402),
        focusRing = Color(0xFFFFE19A),
        focusBackground = Color(0xFF47141B),
        background = Color(0xFF120306),
        backgroundElevated = Color(0xFF1F060B),
        backgroundCard = Color(0xFF2A070D),
        textSecondary = Color(0xFFDCC4B4),
        textMuted = Color(0xFFB59A8B),
        borderDefault = Color(0xFF57262A),
        surface = Color(0xFF1F060B),
        surfaceVariant = Color(0xFF2A070D),
        panel = Color(0xFF1F060B),
        field = Color(0xFF2A070D),
        menu = Color(0xFF1F060B),
        modal = Color(0xFF1F060B),
    )

    val PretoPuro = ThemeColorPalette(
        secondary = Color(0xFF39FF14),
        secondaryVariant = Color(0xFF20C987),
        accentGradient = listOf(Color(0xFF39FF14), Color(0xFF20C987)),
        onSecondary = Color(0xFF071108),
        onSecondaryVariant = Color(0xFF071108),
        focusRing = Color.White,
        focusBackground = Color(0xFF1C1C1C),
        background = Color.Black,
        backgroundElevated = Color(0xFF0A0A0A),
        backgroundCard = Color(0xFF0C0C0C),
        borderDefault = Color(0xFF2A2A2A),
        surface = Color(0xFF0A0A0A),
        surfaceVariant = Color(0xFF0C0C0C),
        panel = Color(0xFF0A0A0A),
        field = Color(0xFF0C0C0C),
        menu = Color(0xFF0A0A0A),
        modal = Color(0xFF0A0A0A),
    )

    val VerdeOuro = ThemeColorPalette(
        secondary = Color(0xFF3DDC84),
        secondaryVariant = Color(0xFFE6BF68),
        accentGradient = listOf(Color(0xFF3DDC84), Color(0xFFE6BF68)),
        onSecondary = Color(0xFF04130A),
        onSecondaryVariant = Color(0xFF1C1302),
        focusRing = Color(0xFFF1D083),
        focusBackground = Color(0xFF123A25),
        background = Color(0xFF030806),
        backgroundElevated = Color(0xFF05110B),
        backgroundCard = Color(0xFF07180F),
        textSecondary = Color(0xFFC3D2C4),
        textMuted = Color(0xFF94A897),
        borderDefault = Color(0xFF2C4A33),
        surface = Color(0xFF05110B),
        surfaceVariant = Color(0xFF07180F),
        panel = Color(0xFF05110B),
        field = Color(0xFF07180F),
        menu = Color(0xFF05110B),
        modal = Color(0xFF05110B),
    )

    val FrutigerAero = ThemeColorPalette(
        secondary = Color(0xFF0A5F9E),
        secondaryVariant = Color(0xFF2F7D12),
        accentGradient = listOf(Color(0xFF1596E8), Color(0xFF54C11F)),
        focusRing = Color(0xFF0A7FD0),
        focusBackground = Color(0xFFC4E6F9),
        background = Color(0xFF8FD3F7),
        backgroundElevated = Color(0xFFE9F6FE),
        backgroundCard = Color(0xFFF4FBFF),
        light = true,
        textPrimary = Color(0xFF06304D),
        textSecondary = Color(0xFF1B4C69),
        textMuted = Color(0xFF214F6A),
        borderDefault = Color(0xFFA9D3EA),
        surface = Color(0xFFE9F6FE),
        surfaceVariant = Color(0xFFF4FBFF),
        panel = Color(0xFFE9F6FE),
        field = Color(0xFFF4FBFF),
        menu = Color(0xFFE9F6FE),
        modal = Color(0xFFE9F6FE),
    )

    fun getColorPalette(
        theme: AppTheme,
        customColors: CustomThemeColors = CustomThemeColors.Default
    ): ThemeColorPalette {
        return when (theme) {
            AppTheme.CUSTOM -> customColors.toColorPalette()
            AppTheme.GOLD -> SupporterThemeColors.Gold
            AppTheme.JADE -> SupporterThemeColors.Jade
            AppTheme.ROSE_GOLD -> SupporterThemeColors.RoseGold
            AppTheme.ARCTIC_BLUE -> SupporterThemeColors.ArcticBlue
            AppTheme.GRAPHITE -> SupporterThemeColors.Graphite
            AppTheme.CRIMSON -> Crimson
            AppTheme.OCEAN -> Ocean
            AppTheme.VIOLET -> Violet
            AppTheme.EMERALD -> Emerald
            AppTheme.AMBER -> Amber
            AppTheme.ROSE -> Rose
            AppTheme.WHITE -> White
            AppTheme.NEON -> Neon
            AppTheme.CINEMA -> Cinema
            AppTheme.PRETO_PURO -> PretoPuro
            AppTheme.VERDE_OURO -> VerdeOuro
            AppTheme.FRUTIGER_AERO -> FrutigerAero
        }
    }
}
