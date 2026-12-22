package io.github.pocketkitapps.minimal.ui

enum class LauncherTab {
    HOME,
    WEB,
    APPS,
}

/**
 * Maps visible launcher tabs to HorizontalPager pages.
 * When Web Apps is hidden the pager has two pages: Home, Apps.
 */
object TabPagerLogic {
    fun visibleTabs(showWebApps: Boolean): List<LauncherTab> {
        return if (showWebApps) {
            listOf(LauncherTab.HOME, LauncherTab.WEB, LauncherTab.APPS)
        } else {
            listOf(LauncherTab.HOME, LauncherTab.APPS)
        }
    }

    fun pageCount(showWebApps: Boolean): Int = visibleTabs(showWebApps).size

    fun pageIndex(tab: LauncherTab, showWebApps: Boolean): Int {
        val index = visibleTabs(showWebApps).indexOf(tab)
        return if (index >= 0) index else 0
    }

    fun tabAt(index: Int, showWebApps: Boolean): LauncherTab {
        val tabs = visibleTabs(showWebApps)
        if (tabs.isEmpty()) return LauncherTab.HOME
        return tabs[index.coerceIn(0, tabs.lastIndex)]
    }

    fun clampTab(tab: LauncherTab, showWebApps: Boolean): LauncherTab {
        val tabs = visibleTabs(showWebApps)
        return if (tab in tabs) tab else LauncherTab.HOME
    }

    fun clampPage(index: Int, showWebApps: Boolean): Int {
        val last = (pageCount(showWebApps) - 1).coerceAtLeast(0)
        return index.coerceIn(0, last)
    }

    /**
     * After the Web Apps tab is shown or hidden, keep the user on the same
     * logical tab when it still exists; otherwise return Home.
     */
    fun remapAfterToggle(currentTab: LauncherTab, showWebApps: Boolean): Pair<LauncherTab, Int> {
        val tab = clampTab(currentTab, showWebApps)
        return tab to pageIndex(tab, showWebApps)
    }
}
