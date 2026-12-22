package io.github.pocketkitapps.minimal.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TabPagerLogicTest {

    @Test
    fun visibleTabsIncludeWebAppsWhenEnabled() {
        assertEquals(
            listOf(LauncherTab.HOME, LauncherTab.WEB, LauncherTab.APPS),
            TabPagerLogic.visibleTabs(showWebApps = true),
        )
        assertEquals(3, TabPagerLogic.pageCount(showWebApps = true))
        assertEquals(0, TabPagerLogic.pageIndex(LauncherTab.HOME, true))
        assertEquals(1, TabPagerLogic.pageIndex(LauncherTab.WEB, true))
        assertEquals(2, TabPagerLogic.pageIndex(LauncherTab.APPS, true))
        assertEquals(LauncherTab.WEB, TabPagerLogic.tabAt(1, true))
    }

    @Test
    fun visibleTabsSkipWebAppsWhenDisabled() {
        assertEquals(
            listOf(LauncherTab.HOME, LauncherTab.APPS),
            TabPagerLogic.visibleTabs(showWebApps = false),
        )
        assertEquals(2, TabPagerLogic.pageCount(showWebApps = false))
        assertEquals(0, TabPagerLogic.pageIndex(LauncherTab.HOME, false))
        assertEquals(1, TabPagerLogic.pageIndex(LauncherTab.APPS, false))
        assertEquals(0, TabPagerLogic.pageIndex(LauncherTab.WEB, false))
        assertEquals(LauncherTab.APPS, TabPagerLogic.tabAt(1, false))
    }

    @Test
    fun hidingWebAppsKeepsAppsAndSendsWebHome() {
        assertEquals(
            LauncherTab.APPS to 1,
            TabPagerLogic.remapAfterToggle(LauncherTab.APPS, showWebApps = false),
        )
        assertEquals(
            LauncherTab.HOME to 0,
            TabPagerLogic.remapAfterToggle(LauncherTab.WEB, showWebApps = false),
        )
        assertEquals(
            LauncherTab.HOME to 0,
            TabPagerLogic.remapAfterToggle(LauncherTab.HOME, showWebApps = false),
        )
    }

    @Test
    fun showingWebAppsKeepsHomeAndAppsOnTheirLogicalTabs() {
        assertEquals(
            LauncherTab.HOME to 0,
            TabPagerLogic.remapAfterToggle(LauncherTab.HOME, showWebApps = true),
        )
        assertEquals(
            LauncherTab.APPS to 2,
            TabPagerLogic.remapAfterToggle(LauncherTab.APPS, showWebApps = true),
        )
    }

    @Test
    fun clampPageStaysInsideVisibleRange() {
        assertEquals(0, TabPagerLogic.clampPage(-3, showWebApps = true))
        assertEquals(2, TabPagerLogic.clampPage(9, showWebApps = true))
        assertEquals(1, TabPagerLogic.clampPage(9, showWebApps = false))
        assertEquals(LauncherTab.APPS, TabPagerLogic.tabAt(8, showWebApps = false))
    }
}
