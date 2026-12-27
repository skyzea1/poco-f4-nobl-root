package com.rootmypoco.munch

import com.rootmypoco.munch.ui.DiagnosticsTab
import com.rootmypoco.munch.ui.M3Destination
import com.rootmypoco.munch.ui.M3SearchEngine
import com.rootmypoco.munch.ui.NavChromeKind
import com.rootmypoco.munch.ui.PlayIntegrityServerConfig
import com.rootmypoco.munch.ui.WindowWidthClass
import com.rootmypoco.munch.ui.navChromeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3NavigationTest {
    @Test
    fun destinationsAreConsolidatedToFourCanonicalEntries() {
        assertEquals(4, M3Destination.entries.size)
        assertEquals(
            listOf(M3Destination.SESSION, M3Destination.DIAGNOSTICS, M3Destination.HISTORY, M3Destination.SETTINGS),
            M3Destination.entries.toList(),
        )
    }

    @Test
    fun windowSizeClassMatchesOfficialM3Breakpoints() {
        assertEquals(WindowWidthClass.COMPACT, WindowWidthClass.fromWidthDp(360))
        assertEquals(WindowWidthClass.COMPACT, WindowWidthClass.fromWidthDp(599))
        assertEquals(WindowWidthClass.MEDIUM, WindowWidthClass.fromWidthDp(600))
        assertEquals(WindowWidthClass.MEDIUM, WindowWidthClass.fromWidthDp(839))
        assertEquals(WindowWidthClass.EXPANDED, WindowWidthClass.fromWidthDp(840))
        assertEquals(WindowWidthClass.EXPANDED, WindowWidthClass.fromWidthDp(1440))
    }

    @Test
    fun singleNavigationChromeNeverMountsBarAndRailTogether() {
        assertEquals(NavChromeKind.BOTTOM_BAR, navChromeFor(WindowWidthClass.COMPACT, railExpanded = true))
        assertEquals(NavChromeKind.COLLAPSED_RAIL, navChromeFor(WindowWidthClass.MEDIUM, railExpanded = true))
        assertEquals(NavChromeKind.EXPANDED_RAIL, navChromeFor(WindowWidthClass.EXPANDED, railExpanded = true))
        assertEquals(NavChromeKind.COLLAPSED_RAIL, navChromeFor(WindowWidthClass.EXPANDED, railExpanded = false))
    }

    @Test
    fun unifiedSearchCoversActionsChecksIntegrityRunsAndSettings() {
        val checks = listOf(OfflineCheck("selinux", "SELinux mode", "Enforcing.", CheckTone.GOOD, raw = "getenforce -> Enforcing"))
        val runs = listOf(RunRecord(1L, 1000L, 26000L, true, "Root session verified", "uid 0 clean gid", 0, "0.4.0-alpha.1", "2a934e5", "ROOT_APP_OK"))

        val selinuxHits = M3SearchEngine.search("selinux", checks, runs)
        assertTrue(selinuxHits.any { it.destination == M3Destination.SESSION && it.id == "action:context" })
        assertTrue(selinuxHits.any { it.destination == M3Destination.DIAGNOSTICS && it.diagnosticsTab == DiagnosticsTab.CHECKS })

        val playHits = M3SearchEngine.search("play integrity", checks, runs)
        assertTrue(playHits.any { it.destination == M3Destination.DIAGNOSTICS && it.diagnosticsTab == DiagnosticsTab.INTEGRITY })

        val runHits = M3SearchEngine.search("ROOT_APP_OK", checks, runs)
        assertTrue(runHits.any { it.destination == M3Destination.HISTORY && it.runId == 1L })

        val settingsHits = M3SearchEngine.search("dynamic color", checks, runs)
        assertTrue(settingsHits.any { it.destination == M3Destination.SETTINGS })
    }

    @Test
    fun playIntegrityServerUrlValidationEnforcesHttpsAndNoEmbeddedCredentials() {
        assertNull(PlayIntegrityServerConfig.validateServerUrl(""))
        assertNull(PlayIntegrityServerConfig.validateServerUrl("https://integrity.example.com/verify"))
        assertNotNull(PlayIntegrityServerConfig.validateServerUrl("http://integrity.example.com/verify"))
        assertNotNull(PlayIntegrityServerConfig.validateServerUrl("https://user:pass@integrity.example.com/verify"))
        assertNotNull(PlayIntegrityServerConfig.validateServerUrl("https://localhost"))
    }

    @Test
    fun playIntegrityCloudProjectValidationRequiresNumericDigits() {
        assertNull(PlayIntegrityServerConfig.validateCloudProject(""))
        assertNull(PlayIntegrityServerConfig.validateCloudProject("123456789012"))
        assertNotNull(PlayIntegrityServerConfig.validateCloudProject("abc123"))
        assertNotNull(PlayIntegrityServerConfig.validateCloudProject("12345"))
    }
}
