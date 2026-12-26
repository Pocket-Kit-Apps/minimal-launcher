package io.github.pocketkitapps.minimal.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pocketkitapps.minimal.R
import io.github.pocketkitapps.minimal.data.HomeTileId
import io.github.pocketkitapps.minimal.data.HomeTileLogic
import io.github.pocketkitapps.minimal.data.LandscapeDockLogic
import io.github.pocketkitapps.minimal.data.NotificationBadgeLogic
import io.github.pocketkitapps.minimal.data.NotificationBadgeMode
import kotlinx.coroutines.flow.distinctUntilChanged

private val OledBlack = Color(0xFF000000)
private val TextPrimary = Color(0xFFFFFFFF)
private val TextSecondary = Color(0xFF888888)

@Composable
fun LauncherScreen(
    state: LauncherUiState,
    onTabSelected: (LauncherTab) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onShowWebAppsChanged: (Boolean) -> Unit,
    onOpenWebAppsInWebViewChanged: (Boolean) -> Unit,
    onBackupWebAppData: () -> Unit,
    onHideStatusBarChanged: (Boolean) -> Unit,
    onShowHeaderChanged: (Boolean) -> Unit,
    onShowHeaderBatteryChanged: (Boolean) -> Unit,
    onNotificationBadgeModeChanged: (NotificationBadgeMode) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onHubUrlChanged: (String) -> Unit,
    onUseHubPreset: () -> Unit,
    onSaveHubUrl: () -> Unit,
    onUnhideWebApp: (String) -> Unit,
    onRestoreHiddenWebApps: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onRefreshWeb: () -> Unit,
    onAddWebApp: () -> Unit,
    onRowClick: (LauncherTab, AppRow) -> Unit,
    onRowLongClick: (LauncherTab, AppRow) -> Unit,
    onAllowLandscapeChanged: (Boolean) -> Unit,
    onKeepScreenOnWhileChargingLandscapeChanged: (Boolean) -> Unit,
    onHomeTileEnabledChanged: (HomeTileId, Boolean) -> Unit,
    onHomeTileMoved: (HomeTileId, Boolean) -> Unit,
    homeTileActions: HomeTileActions,
) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = OledBlack,
            surface = OledBlack,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            primary = TextPrimary,
            onPrimary = OledBlack,
        ),
    ) {
        val safeInsets = WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .union(WindowInsets.statusBars)
            .union(WindowInsets.navigationBars)
        val burnIn = if (LandscapeDockLogic.shouldKeepScreenOn(
                state.keepScreenOnWhileChargingLandscape,
                state.charging,
                state.landscape,
            )
        ) {
            LandscapeDockLogic.burnInOffset(state.burnInTick)
        } else {
            0 to 0
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack)
                .windowInsetsPadding(safeInsets)
                .padding(top = if (state.hideStatusBar) 28.dp else 0.dp)
                .offset(burnIn.first.dp, burnIn.second.dp)
                .imePadding(),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                TabPager(
                    state = state,
                    onTabSelected = onTabSelected,
                    onSearchChanged = onSearchChanged,
                    onRefreshWeb = onRefreshWeb,
                    onAddWebApp = onAddWebApp,
                    onRowClick = onRowClick,
                    onRowLongClick = onRowLongClick,
                    homeTileActions = homeTileActions,
                )
                if (state.settingsOpen) {
                    SettingsPage(
                        state = state,
                        onShowWebAppsChanged = onShowWebAppsChanged,
                        onOpenWebAppsInWebViewChanged = onOpenWebAppsInWebViewChanged,
                        onBackupWebAppData = onBackupWebAppData,
                        onHideStatusBarChanged = onHideStatusBarChanged,
                        onShowHeaderChanged = onShowHeaderChanged,
                        onShowHeaderBatteryChanged = onShowHeaderBatteryChanged,
                        onAllowLandscapeChanged = onAllowLandscapeChanged,
                        onKeepScreenOnWhileChargingLandscapeChanged = onKeepScreenOnWhileChargingLandscapeChanged,
                        onHomeTileEnabledChanged = onHomeTileEnabledChanged,
                        onHomeTileMoved = onHomeTileMoved,
                        onNotificationBadgeModeChanged = onNotificationBadgeModeChanged,
                        onOpenNotificationAccess = onOpenNotificationAccess,
                        onOpenOwnAppInfo = onOpenOwnAppInfo,
                        onHubUrlChanged = onHubUrlChanged,
                        onUseHubPreset = onUseHubPreset,
                        onSaveHubUrl = onSaveHubUrl,
                        onUnhideWebApp = onUnhideWebApp,
                        onRestoreHiddenWebApps = onRestoreHiddenWebApps,
                        onCloseSettings = onCloseSettings,
                    )
                }
            }
            HorizontalDivider(color = TextSecondary.copy(alpha = 0.25f), thickness = 1.dp)
            TabBar(
                state = state,
                onTabSelected = onTabSelected,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabPager(
    state: LauncherUiState,
    onTabSelected: (LauncherTab) -> Unit,
    onSearchChanged: (String) -> Unit,
    onRefreshWeb: () -> Unit,
    onAddWebApp: () -> Unit,
    onRowClick: (LauncherTab, AppRow) -> Unit,
    onRowLongClick: (LauncherTab, AppRow) -> Unit,
    homeTileActions: HomeTileActions,
) {
    val showWebApps = state.showWebApps
    val pagerState = rememberPagerState(
        initialPage = TabPagerLogic.pageIndex(state.currentTab, showWebApps),
        pageCount = { TabPagerLogic.pageCount(state.showWebApps) },
    )
    val latestShowWebApps by rememberUpdatedState(state.showWebApps)
    val latestTab by rememberUpdatedState(state.currentTab)
    val latestSettingsOpen by rememberUpdatedState(state.settingsOpen)
    val latestOnTabSelected by rememberUpdatedState(onTabSelected)

    LaunchedEffect(showWebApps) {
        val (tab, index) = TabPagerLogic.remapAfterToggle(latestTab, showWebApps)
        val safeIndex = TabPagerLogic.clampPage(index, showWebApps)
        val lastPage = (pagerState.pageCount - 1).coerceAtLeast(0)
        val target = safeIndex.coerceIn(0, lastPage)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
        if (tab != latestTab) latestOnTabSelected(tab)
    }

    LaunchedEffect(state.currentTab, showWebApps) {
        val index = TabPagerLogic.pageIndex(state.currentTab, showWebApps)
        val lastPage = (pagerState.pageCount - 1).coerceAtLeast(0)
        val target = index.coerceIn(0, lastPage)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(target)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.targetPage }
            .distinctUntilChanged()
            .collect { page ->
                if (latestSettingsOpen) return@collect
                val tab = TabPagerLogic.tabAt(page, latestShowWebApps)
                if (tab != latestTab) latestOnTabSelected(tab)
            }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 1,
        userScrollEnabled = !state.settingsOpen,
        key = { page -> TabPagerLogic.tabAt(page, showWebApps) },
    ) { page ->
        when (TabPagerLogic.tabAt(page, showWebApps)) {
            LauncherTab.HOME -> HomePage(
                state = state,
                onRowClick = { onRowClick(LauncherTab.HOME, it) },
                onRowLongClick = { onRowLongClick(LauncherTab.HOME, it) },
                homeTileActions = homeTileActions,
            )
            LauncherTab.WEB -> WebAppsPage(
                state = state,
                onRefreshWeb = onRefreshWeb,
                onAddWebApp = onAddWebApp,
                onRowClick = { onRowClick(LauncherTab.WEB, it) },
                onRowLongClick = { onRowLongClick(LauncherTab.WEB, it) },
            )
            LauncherTab.APPS -> AppsPage(
                state = state,
                onSearchChanged = onSearchChanged,
                onRowClick = { onRowClick(LauncherTab.APPS, it) },
                onRowLongClick = { onRowLongClick(LauncherTab.APPS, it) },
            )
        }
    }
}

@Composable
private fun TabBar(
    state: LauncherUiState,
    onTabSelected: (LauncherTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val tabs = TabPagerLogic.visibleTabs(state.showWebApps)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val label = when (tab) {
                LauncherTab.HOME -> stringResource(R.string.tab_home)
                LauncherTab.WEB -> stringResource(R.string.tab_web_apps)
                LauncherTab.APPS -> stringResource(R.string.tab_apps)
            }
            val selected = !state.settingsOpen && state.currentTab == tab
            Text(
                text = label,
                color = if (selected) TextPrimary else TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onTabSelected(tab)
                    }
                    .padding(vertical = 16.dp),
            )
        }
        Image(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.settings),
            colorFilter = ColorFilter.tint(if (state.settingsOpen) TextPrimary else TextSecondary),
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onOpenSettings)
                .padding(12.dp),
        )
    }
}

@Composable
private fun CompactHomeHeader(state: LauncherUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, top = 18.dp, end = 24.dp, bottom = 14.dp),
    ) {
        Text(
            text = state.time,
            color = TextPrimary,
            fontSize = 42.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.04.em,
        )
        Text(
            text = state.date,
            color = Color(0xFFB3B3B3),
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (state.showHeaderBattery) {
            Text(
                text = state.battery,
                color = Color(0xFFB3B3B3),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun CenteredHomeHeader(state: LauncherUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, top = 8.dp, end = 24.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = state.time,
            style = TextStyle(
                color = TextPrimary,
                fontSize = 58.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 0.02.em,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = state.date,
            color = Color(0xFFE6E6E6),
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )
        if (state.showHeaderBattery) {
            Text(
                text = state.battery,
                color = Color(0xFFE6E6E6),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun HomePage(
    state: LauncherUiState,
    onRowClick: (AppRow) -> Unit,
    onRowLongClick: (AppRow) -> Unit,
    homeTileActions: HomeTileActions,
) {
    if (state.landscape) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (state.showHeader) {
                    CenteredHomeHeader(state)
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
            ) {
                HomeAppsSection(
                    state = state,
                    onRowClick = onRowClick,
                    onRowLongClick = onRowLongClick,
                    modifier = Modifier.weight(1f),
                )
                if (state.homeTiles.isNotEmpty()) {
                    HomeTilesCard(
                        state = state,
                        actions = homeTileActions,
                        compact = true,
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
                    )
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            if (state.showHeader) {
                if (state.hideStatusBar) {
                    CenteredHomeHeader(state)
                } else {
                    CompactHomeHeader(state)
                }
                HorizontalDivider(
                    color = TextSecondary.copy(alpha = 0.35f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            HomeAppsSection(
                state = state,
                onRowClick = onRowClick,
                onRowLongClick = onRowLongClick,
                modifier = Modifier.weight(1f),
            )
            if (state.homeTiles.isNotEmpty()) {
                HomeTilesCard(
                    state = state,
                    actions = homeTileActions,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeAppsSection(
    state: LauncherUiState,
    onRowClick: (AppRow) -> Unit,
    onRowLongClick: (AppRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.homeRows.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = state.homeEmptyText,
                color = TextSecondary,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 40.dp),
            )
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            AppList(
                rows = state.homeRows,
                badgeMode = state.notificationBadgeMode,
                onRowClick = onRowClick,
                onRowLongClick = onRowLongClick,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WebAppsPage(
    state: LauncherUiState,
    onRefreshWeb: () -> Unit,
    onAddWebApp: () -> Unit,
    onRowClick: (AppRow) -> Unit,
    onRowLongClick: (AppRow) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, top = 18.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.web_apps_header),
                color = TextPrimary,
                fontSize = 22.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.refresh),
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable(onClick = onRefreshWeb)
                    .padding(8.dp),
            )
        }
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefreshWeb,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            if (state.webRows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.web_apps_empty),
                        color = TextSecondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 40.dp),
                    )
                }
            } else {
                AppList(
                    rows = state.webRows,
                    badgeMode = NotificationBadgeMode.OFF,
                    onRowClick = onRowClick,
                    onRowLongClick = onRowLongClick,
                )
            }
        }
        Text(
            text = stringResource(R.string.add_web_app),
            color = TextSecondary,
            fontSize = 15.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAddWebApp)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun AppsPage(
    state: LauncherUiState,
    onSearchChanged: (String) -> Unit,
    onRowClick: (AppRow) -> Unit,
    onRowLongClick: (AppRow) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BasicTextField(
            value = state.searchQuery,
            onValueChange = onSearchChanged,
            singleLine = true,
            cursorBrush = SolidColor(TextPrimary),
            textStyle = TextStyle(color = TextPrimary, fontSize = 17.sp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp),
            decorationBox = { inner ->
                Box {
                    if (state.searchQuery.isEmpty()) {
                        Text(text = stringResource(R.string.search_apps), color = TextSecondary, fontSize = 17.sp)
                    }
                    inner()
                }
            },
        )
        HorizontalDivider(
            color = TextSecondary.copy(alpha = 0.35f),
            thickness = 1.dp,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        AppList(
            rows = state.appRows,
            badgeMode = state.notificationBadgeMode,
            onRowClick = onRowClick,
            onRowLongClick = onRowLongClick,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppList(
    rows: List<AppRow>,
    badgeMode: NotificationBadgeMode,
    onRowClick: (AppRow) -> Unit,
    onRowLongClick: (AppRow) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
    ) {
        items(rows, key = { it.id }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onRowClick(row) },
                        onLongClick = { onRowLongClick(row) },
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val icon = row.icon
                if (icon != null) {
                    Image(
                        bitmap = icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                } else {
                    Spacer(modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                if (badgeMode == NotificationBadgeMode.DOT && row.badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(6.dp)
                            .background(TextPrimary, CircleShape),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.title,
                        color = TextPrimary,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!row.subtitle.isNullOrBlank()) {
                        Text(
                            text = row.subtitle,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (badgeMode == NotificationBadgeMode.COUNT && row.badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .background(OledBlack, RoundedCornerShape(6.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.60f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = NotificationBadgeLogic.displayCount(row.badgeCount),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    state: LauncherUiState,
    onShowWebAppsChanged: (Boolean) -> Unit,
    onOpenWebAppsInWebViewChanged: (Boolean) -> Unit,
    onBackupWebAppData: () -> Unit,
    onHideStatusBarChanged: (Boolean) -> Unit,
    onShowHeaderChanged: (Boolean) -> Unit,
    onShowHeaderBatteryChanged: (Boolean) -> Unit,
    onAllowLandscapeChanged: (Boolean) -> Unit,
    onKeepScreenOnWhileChargingLandscapeChanged: (Boolean) -> Unit,
    onHomeTileEnabledChanged: (HomeTileId, Boolean) -> Unit,
    onHomeTileMoved: (HomeTileId, Boolean) -> Unit,
    onNotificationBadgeModeChanged: (NotificationBadgeMode) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onHubUrlChanged: (String) -> Unit,
    onUseHubPreset: () -> Unit,
    onSaveHubUrl: () -> Unit,
    onUnhideWebApp: (String) -> Unit,
    onRestoreHiddenWebApps: () -> Unit,
    onCloseSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Text(text = stringResource(R.string.settings), color = TextPrimary, fontSize = 22.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.settings_show_web_apps),
                color = TextPrimary,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = state.showWebApps,
                onCheckedChange = onShowWebAppsChanged,
                colors = settingsSwitchColors(),
            )
        }
        SettingsToggleRow(
            label = stringResource(R.string.settings_open_web_apps_fullscreen),
            checked = state.openWebAppsInWebView,
            enabled = state.showWebApps,
            onCheckedChange = onOpenWebAppsInWebViewChanged,
        )
        Text(
            text = stringResource(R.string.settings_web_apps_storage_note),
            color = TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (state.openWebAppsInWebView && state.configuredHubUrl.isNotBlank()) {
            Text(
                text = stringResource(R.string.settings_backup_web_app_data),
                color = TextPrimary,
                fontSize = 15.sp,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .border(1.dp, TextSecondary, RoundedCornerShape(4.dp))
                    .clickable(onClick = onBackupWebAppData)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
        SettingsToggleRow(
            label = stringResource(R.string.settings_hide_status_bar),
            checked = state.hideStatusBar,
            onCheckedChange = onHideStatusBarChanged,
        )
        SettingsToggleRow(
            label = stringResource(R.string.settings_show_header),
            checked = state.showHeader,
            onCheckedChange = onShowHeaderChanged,
        )
        SettingsToggleRow(
            label = stringResource(R.string.settings_show_header_battery),
            checked = state.showHeaderBattery,
            enabled = state.showHeader,
            onCheckedChange = onShowHeaderBatteryChanged,
        )
        SettingsToggleRow(
            label = stringResource(R.string.settings_allow_landscape),
            checked = state.allowLandscape,
            onCheckedChange = onAllowLandscapeChanged,
        )
        SettingsToggleRow(
            label = stringResource(R.string.settings_keep_screen_on_landscape),
            checked = state.keepScreenOnWhileChargingLandscape,
            onCheckedChange = onKeepScreenOnWhileChargingLandscapeChanged,
        )
        Text(
            text = stringResource(R.string.settings_home_tiles),
            color = TextPrimary,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            text = stringResource(R.string.settings_home_tiles_hint),
            color = TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        val enabledTiles = state.homeTiles
        val disabledTiles = HomeTileId.defaultOrder.filterNot { it in enabledTiles }
        (enabledTiles + disabledTiles).forEach { tile ->
            val enabled = tile in enabledTiles
            val index = enabledTiles.indexOf(tile)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = homeTileLabel(tile),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                )
                if (enabled && index > 0) {
                    Text(
                        text = stringResource(R.string.tile_move_up),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable { onHomeTileMoved(tile, true) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                if (enabled && index >= 0 && index < enabledTiles.lastIndex) {
                    Text(
                        text = stringResource(R.string.tile_move_down),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable { onHomeTileMoved(tile, false) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { onHomeTileEnabledChanged(tile, it) },
                    colors = settingsSwitchColors(),
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_notification_badges),
            color = TextPrimary,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 28.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BadgeModeChip(
                label = stringResource(R.string.settings_badge_off),
                selected = state.notificationBadgeMode == NotificationBadgeMode.OFF,
                onClick = { onNotificationBadgeModeChanged(NotificationBadgeMode.OFF) },
                modifier = Modifier.weight(1f),
            )
            BadgeModeChip(
                label = stringResource(R.string.settings_badge_dot),
                selected = state.notificationBadgeMode == NotificationBadgeMode.DOT,
                onClick = { onNotificationBadgeModeChanged(NotificationBadgeMode.DOT) },
                modifier = Modifier.weight(1f),
            )
            BadgeModeChip(
                label = stringResource(R.string.settings_badge_count),
                selected = state.notificationBadgeMode == NotificationBadgeMode.COUNT,
                onClick = { onNotificationBadgeModeChanged(NotificationBadgeMode.COUNT) },
                modifier = Modifier.weight(1f),
            )
        }
        if (state.notificationBadgeMode != NotificationBadgeMode.OFF) {
            Text(
                text = stringResource(
                    if (state.notificationAccessGranted) {
                        R.string.settings_notification_access_active
                    } else {
                        R.string.settings_notification_access_needed
                    },
                ),
                color = if (state.notificationAccessGranted) TextPrimary else TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                text = stringResource(R.string.settings_open_notification_access),
                color = TextPrimary,
                fontSize = 15.sp,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable(onClick = onOpenNotificationAccess)
                    .padding(vertical = 8.dp),
            )
            if (!state.notificationAccessGranted) {
                Text(
                    text = stringResource(R.string.settings_restricted_settings_tip),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = stringResource(R.string.settings_open_app_info),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clickable(onClick = onOpenOwnAppInfo)
                        .padding(vertical = 8.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_hub_url),
            color = TextPrimary,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            text = stringResource(R.string.settings_hub_hint),
            color = TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        BasicTextField(
            value = state.hubUrl,
            onValueChange = onHubUrlChanged,
            cursorBrush = SolidColor(TextPrimary),
            textStyle = TextStyle(color = TextPrimary, fontSize = 16.sp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (state.hubUrl.isEmpty()) {
                        Text(text = "https://", color = TextSecondary, fontSize = 16.sp)
                    }
                    inner()
                }
            },
        )
        Text(
            text = stringResource(R.string.settings_hub_preset),
            color = TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier
                .padding(top = 12.dp)
                .clickable(onClick = onUseHubPreset)
                .padding(vertical = 8.dp),
        )
        Text(
            text = stringResource(R.string.save),
            color = TextPrimary,
            fontSize = 16.sp,
            modifier = Modifier
                .padding(top = 20.dp)
                .clickable(onClick = onSaveHubUrl)
                .padding(vertical = 8.dp),
        )
        Text(
            text = stringResource(R.string.settings_hidden_web_apps),
            color = TextPrimary,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 28.dp),
        )
        if (state.hiddenWebApps.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_hidden_web_apps_empty),
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            state.hiddenWebApps.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.unhide),
                        color = TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable { onUnhideWebApp(item.url) }
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.restore_all),
                color = TextPrimary,
                fontSize = 15.sp,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable(onClick = onRestoreHiddenWebApps)
                    .padding(vertical = 8.dp),
            )
        }
        Text(
            text = stringResource(R.string.close),
            color = TextSecondary,
            fontSize = 16.sp,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable(onClick = onCloseSettings)
                .padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun homeTileLabel(tile: HomeTileId): String = stringResource(
    when (tile) {
        HomeTileId.POMODORO -> R.string.tile_pomodoro
        HomeTileId.QUICK_TIMER -> R.string.tile_quick_timer
        HomeTileId.TODAY_TASKS -> R.string.tile_today_tasks
        HomeTileId.SCRATCHPAD -> R.string.tile_scratchpad
    },
)

@Composable
private fun BadgeModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        color = if (selected) OledBlack else TextPrimary,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .background(if (selected) TextPrimary else OledBlack, RoundedCornerShape(4.dp))
            .border(1.dp, if (selected) TextPrimary else TextSecondary, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = if (enabled) TextPrimary else TextSecondary,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = settingsSwitchColors(),
        )
    }
}

@Composable
private fun settingsSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = OledBlack,
    checkedTrackColor = TextPrimary,
    uncheckedThumbColor = TextSecondary,
    uncheckedTrackColor = Color(0xFF222222),
    disabledCheckedThumbColor = Color(0xFF444444),
    disabledCheckedTrackColor = Color(0xFF222222),
    disabledUncheckedThumbColor = Color(0xFF444444),
    disabledUncheckedTrackColor = Color(0xFF1A1A1A),
)
