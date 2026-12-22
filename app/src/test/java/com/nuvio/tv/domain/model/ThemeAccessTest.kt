package com.nuvio.tv.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAccessTest {
    @Test
    fun customThemesAreAvailableWithoutMembership() {
        val themes = availableAppThemes(CosmeticEntitlements.None, max = true)

        assertTrue(AppTheme.CUSTOM in themes)
        assertEquals(AppTheme.WHITE, themes.first())
        assertEquals(AppTheme.CUSTOM, resolveAppTheme(AppTheme.CUSTOM, CosmeticEntitlements.None, max = true))
        assertEquals(AppTheme.WHITE, resolveAppTheme(null, CosmeticEntitlements.None, max = true))
        assertEquals(themes.size, themes.distinct().size)
    }

    @Test
    fun onlyMembersCanApplyMultipleCustomColors() {
        val gradient = CustomThemeColors(0xFF0000, 0x00FF00, 0x0000FF)
        val solid = CustomThemeColors.solid(0x00FF00)

        assertEquals(solid, resolveCustomThemeColors(gradient, null))
        assertEquals(solid, resolveCustomThemeColors(solid, null))
        MemberTier.entries.forEach { tier ->
            assertEquals(gradient, resolveCustomThemeColors(gradient, tier))
            assertEquals(solid, resolveCustomThemeColors(solid, tier))
        }
    }

    @Test
    fun standardUsersCannotAccessSupporterThemes() {
        val availableThemes = availableAppThemes(CosmeticEntitlements.None, max = true)

        assertFalse(AppTheme.GOLD in availableThemes)
        assertFalse(AppTheme.JADE in availableThemes)
        assertFalse(AppTheme.ROSE_GOLD in availableThemes)
        assertFalse(AppTheme.ARCTIC_BLUE in availableThemes)
        assertFalse(AppTheme.GRAPHITE in availableThemes)
        assertEquals(AppTheme.WHITE, resolveAppTheme(AppTheme.GOLD, CosmeticEntitlements.None, max = true))
    }

    @Test
    fun supporterAccessUnlocksItsColorsWithoutLeavingPadrao() {
        val entitlements = CosmeticEntitlements.SupporterPreview
        val availableThemes = availableAppThemes(entitlements, max = true)

        assertTrue(AppTheme.GOLD in availableThemes)
        assertTrue(AppTheme.JADE in availableThemes)
        assertTrue(AppTheme.ROSE_GOLD in availableThemes)
        assertTrue(AppTheme.ARCTIC_BLUE in availableThemes)
        assertTrue(AppTheme.GRAPHITE in availableThemes)
        assertEquals(AppTheme.WHITE, resolveAppTheme(null, entitlements, max = true))
    }

    @Test
    fun individualThemeEntitlementsCanBeGrantedSeparately() {
        val entitlements = CosmeticEntitlements(
            unlocked = setOf(CosmeticEntitlement.ARCTIC_BLUE_THEME)
        )

        assertTrue(AppTheme.ARCTIC_BLUE in availableAppThemes(entitlements, max = true))
        assertFalse(AppTheme.GOLD in availableAppThemes(entitlements, max = true))
        assertEquals(AppTheme.ARCTIC_BLUE, resolveAppTheme(AppTheme.ARCTIC_BLUE, entitlements, max = true))
    }

    @Test
    fun explicitThemeSelectionIsPreservedForSupporters() {
        assertEquals(
            AppTheme.OCEAN,
            resolveAppTheme(AppTheme.OCEAN, CosmeticEntitlements.SupporterPreview, max = true)
        )
    }

    @Test
    fun basicoKeepsPadraoAndMaxChoosesCompleteThemes() {
        val none = CosmeticEntitlements.None
        watchfirstThemes.forEach { theme ->
            assertFalse(theme in availableAppThemes(none, max = false))
            assertTrue(theme in availableAppThemes(none, max = true))
            assertEquals(AppTheme.WHITE, resolveAppTheme(theme, none, max = false))
            assertEquals(theme, resolveAppTheme(theme, none, max = true))
        }
    }
}
