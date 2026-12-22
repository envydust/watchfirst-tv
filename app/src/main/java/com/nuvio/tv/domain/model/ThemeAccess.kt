package com.nuvio.tv.domain.model

private val supporterThemes = linkedMapOf(
    AppTheme.GOLD to CosmeticEntitlement.GOLD_THEME,
    AppTheme.JADE to CosmeticEntitlement.JADE_THEME,
    AppTheme.ROSE_GOLD to CosmeticEntitlement.ROSE_GOLD_THEME,
    AppTheme.ARCTIC_BLUE to CosmeticEntitlement.ARCTIC_BLUE_THEME,
    AppTheme.GRAPHITE to CosmeticEntitlement.GRAPHITE_THEME
)

/** Complete themes: scene, cards, buttons and light. Part of the MAX plan. */
val watchfirstThemes = listOf(
    AppTheme.NEON,
    AppTheme.CINEMA,
    AppTheme.PRETO_PURO,
    AppTheme.VERDE_OURO,
    AppTheme.FRUTIGER_AERO
)

private val buttonColors = AppTheme.entries.filterNot {
    it == AppTheme.WHITE || it == AppTheme.CUSTOM || it in supporterThemes || it in watchfirstThemes
}

/** Only the MAX plan ([max]) leaves the WATCHFIRST theme. */
fun availableAppThemes(entitlements: CosmeticEntitlements, max: Boolean): List<AppTheme> {
    if (!max) return listOf(AppTheme.WHITE)
    val unlockedSupporterThemes = supporterThemes
        .filterValues(entitlements::includes)
        .keys
        .toList()
    return listOf(AppTheme.WHITE) + watchfirstThemes + unlockedSupporterThemes + AppTheme.CUSTOM + buttonColors
}

fun resolveAppTheme(
    selectedTheme: AppTheme?,
    entitlements: CosmeticEntitlements,
    max: Boolean
): AppTheme = selectedTheme?.takeIf { it in availableAppThemes(entitlements, max) } ?: AppTheme.WHITE

fun resolveCustomThemeColors(colors: CustomThemeColors, memberTier: MemberTier?): CustomThemeColors =
    if (memberTier == null) CustomThemeColors.solid(colors.second) else colors
