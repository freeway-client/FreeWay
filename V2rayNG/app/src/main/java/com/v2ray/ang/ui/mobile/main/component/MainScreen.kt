package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.v2ray.ang.R
import com.v2ray.ang.extension.toast
import com.v2ray.ang.freeway.FreeWayAnnouncementDialog
import com.v2ray.ang.freeway.FreeWayFooter
import com.v2ray.ang.freeway.FreeWayPromoCard
import com.v2ray.ang.freeway.RemoteConfigViewModel
import com.v2ray.ang.util.Utils
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.vm.MainViewModel
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.main.MainAction
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
    onRequestServiceRestart: () -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val trafficState by mainViewModel.trafficState.collectAsStateWithLifecycle()
    val selectedGroupStateFlow = remember(uiState.selectedGroupId) {
        mainViewModel.serverGroupState(uiState.selectedGroupId)
    }
    val selectedGroupState by selectedGroupStateFlow.collectAsStateWithLifecycle()
    val selectedRow = selectedGroupState.rows.firstOrNull { it.guid == uiState.selectedGuid }
    val remoteViewModel: RemoteConfigViewModel = viewModel()
    val remoteState by remoteViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val groups = uiState.groups
    val selectedGroup = groups.firstOrNull { it.id == uiState.selectedGroupId }
    val isRunning = uiState.isRunning
    val displayText = mainViewModel.formatStatus(uiState.status)
    val selectedGuid = uiState.selectedGuid
    val doubleColumnDisplay = uiState.doubleColumnDisplay
    val confirmRemove = uiState.confirmRemove
    val shareQRCodeBitmap = uiState.shareQRCodeBitmap

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val searchQuery = uiState.searchQuery
    var showSelfCheck by remember { mutableStateOf(false) }
    var showSpeedTest by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    var showBatteryGuide by remember { mutableStateOf(false) }
    var showDelAllConfirm by remember { mutableStateOf(false) }
    var showDelDuplicateConfirm by remember { mutableStateOf(false) }
    var showDelInvalidConfirm by remember { mutableStateOf(false) }
    var showRemoveConfirm by rememberSaveable(stateSaver = ServerDeleteTarget.Saver) {
        mutableStateOf<ServerDeleteTarget?>(null)
    }
    var showUpdateSubDialog by remember { mutableStateOf(false) }

    var shareTarget by remember { mutableStateOf<Triple<String, ProfileItem, Boolean>?>(null) }
    val removeServer: (String, String) -> Unit = { guid, profileName ->
        if (confirmRemove) {
            showRemoveConfirm = ServerDeleteTarget(guid, profileName)
        } else {
            onAction(MainAction.RemoveServer(guid))
        }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { groups.size.coerceAtLeast(1) }
    )

    LaunchedEffect(groups, uiState.selectedGroupId) {
        if (groups.isEmpty()) return@LaunchedEffect
        val selectedIndex = groups.indexOfFirst { it.id == uiState.selectedGroupId }
            .takeIf { it >= 0 } ?: 0
        if (!pagerState.isScrollInProgress && pagerState.settledPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    val latestGroups by rememberUpdatedState(groups)
    // Height of the bottom overlay (remote footer), so the server lists can scroll clear of it.
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val currentGroups = latestGroups
                if (page in currentGroups.indices) {
                    onAction(MainAction.SelectGroup(currentGroups[page].id))
                }
            }
    }

    MainDialogs(
        showDelAllConfirm = showDelAllConfirm,
        onDismissDelAll = { showDelAllConfirm = false },
        onConfirmDelAll = { showDelAllConfirm = false; onAction(MainAction.RemoveAllServers) },
        showDelDuplicateConfirm = showDelDuplicateConfirm,
        onDismissDelDuplicate = { showDelDuplicateConfirm = false },
        onConfirmDelDuplicate = { showDelDuplicateConfirm = false; onAction(MainAction.RemoveDuplicateServers) },
        showDelInvalidConfirm = showDelInvalidConfirm,
        onDismissDelInvalid = { showDelInvalidConfirm = false },
        onConfirmDelInvalid = { showDelInvalidConfirm = false; onAction(MainAction.RemoveInvalidServers) },
        showRemoveConfirm = showRemoveConfirm,
        onDismissRemove = { showRemoveConfirm = null },
        onConfirmRemove = { guid -> showRemoveConfirm = null; onAction(MainAction.RemoveServer(guid)) }
    )

    if (shareTarget != null) {
        val (guid, profile, more) = shareTarget!!
        ShareMethodDialog(
            guid = guid,
            profile = profile,
            more = more,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }
    if (shareQRCodeBitmap != null) {
        QRCodeDialog(bitmap = shareQRCodeBitmap, onDismiss = { onAction(MainAction.DismissQRCodeDialog) })
    }

    if (remoteState.showAnnouncement) {
        FreeWayAnnouncementDialog(
            config = remoteState.config,
            onConfirm = { remoteViewModel.announcementShown() }
        )
    }

    if (showUpdateSubDialog) {
        SubscriptionUpdateDialog(
            subId = uiState.selectedGroupId,
            onLoadingStateChanged = { loading -> mainViewModel.setLoading(loading) },
            onUpdated = { onAction(MainAction.RefreshGroups) },
            onDismiss = { showUpdateSubDialog = false }
        )
    }

    if (showSelfCheck) {
        NetworkSelfCheckDialog(
            isRunning = isRunning,
            onDismiss = { showSelfCheck = false }
        )
    }
    if (showSpeedTest) {
        DownloadSpeedTestDialog(
            isRunning = isRunning,
            onDismiss = { showSpeedTest = false }
        )
    }
    if (showFaq) {
        FreeWayFaqDialog(onDismiss = { showFaq = false })
    }
    if (showBatteryGuide) {
        BatteryGuideDialog(
            onOpenSettings = {
                showBatteryGuide = false
                openBatteryOptimizationSettings(context)
            },
            onDismiss = { showBatteryGuide = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MainDrawerContent(
                drawerState = drawerState,
                isRunning = isRunning,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    onNavigate(route)
                },
                onAction = { action ->
                    scope.launch { drawerState.close() }
                    onAction(action)
                },
                onTool = { tool ->
                    scope.launch { drawerState.close() }
                    when (tool) {
                        DrawerTool.SelfCheck -> showSelfCheck = true
                        DrawerTool.SpeedTest -> showSpeedTest = true
                        DrawerTool.Faq -> showFaq = true
                    }
                },
                onBatteryGuide = {
                    scope.launch { drawerState.close() }
                    if (isIgnoringBatteryOptimizations(context)) {
                        context.toast(R.string.freeway_battery_already)
                    } else {
                        showBatteryGuide = true
                    }
                },
                onRequestServiceRestart = onRequestServiceRestart
            )
        }
    ) {
        Scaffold(
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            topBar = {
                val onMoreMenuAction: (MainMoreMenuAction) -> Unit = { action ->
                    when (action) {
                        MainMoreMenuAction.RestartService -> onAction(MainAction.RestartService)
                        MainMoreMenuAction.DeleteAll -> showDelAllConfirm = true
                        MainMoreMenuAction.DeleteDuplicate -> showDelDuplicateConfirm = true
                        MainMoreMenuAction.DeleteInvalid -> showDelInvalidConfirm = true
                        MainMoreMenuAction.ExportAll -> onAction(MainAction.ExportAll)
                        MainMoreMenuAction.LocateSelected -> onAction(MainAction.LocateSelectedServer)
                        MainMoreMenuAction.SortByTestResults -> onAction(MainAction.SortByTestResults)
                        MainMoreMenuAction.TestAll -> onAction(MainAction.TestAllServers)
                        MainMoreMenuAction.TestAllRealPing -> onAction(MainAction.TestRealAllServers)
                        MainMoreMenuAction.UpdateSubscriptions -> showUpdateSubDialog = true
                    }
                }
                FreeWayHomeHeader(
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onAction = onAction,
                    onMoreMenuAction = onMoreMenuAction
                )
            },
            floatingActionButton = {},
        ) { innerPadding ->
            val layoutDirection = LocalLayoutDirection.current
            val bottomBarHeight = with(LocalDensity.current) { bottomBarHeightPx.toDp() }

            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // No bottom padding: the lists run behind the floating connection bar.
                        .padding(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(layoutDirection)
                        )
                ) {
                    if (remoteState.showPromo) {
                        FreeWayPromoCard(
                            config = remoteState.config,
                            onOpen = { url -> Utils.openUri(context, url) },
                            onDismiss = { remoteViewModel.dismissPromo() }
                        )
                    }
                    FreeWayConnectCard(
                        displayText = displayText,
                        isRunning = isRunning,
                        selectedRow = selectedRow,
                        onToggle = { onAction(MainAction.ToggleService) },
                        onTestCurrent = { onAction(MainAction.TestCurrentServer) }
                    )
                    FreeWayTrafficCard(traffic = trafficState)
                    if (selectedGroup != null && selectedGroup.id.isNotEmpty()) {
                        FreeWaySubscriptionCard(
                            groupName = selectedGroup.remarks,
                            onUpdate = { showUpdateSubDialog = true }
                        )
                    }
                    if (groups.isEmpty()) {
                        FreeWayEmptyState(Modifier.weight(1f))
                    } else {
                    if (groups.size > 1) {
                        GroupTabBar(
                            groups = groups,
                            selectedTabIndex = pagerState.currentPage.coerceIn(0, groups.lastIndex),
                            mainViewModel = mainViewModel,
                            onTabClick = { targetIndex ->
                                scope.launch {
                                    pagerState.navigateToPageOptimized(
                                        targetPage = targetIndex,
                                        animateAdjacentPage = true
                                    )
                                }
                            }
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f),
                        userScrollEnabled = true,
                        beyondViewportPageCount = 1,
                        key = { page -> groups.getOrNull(page)?.id ?: "group-page-$page" }
                    ) { page ->
                        val group = groups.getOrNull(page) ?: return@HorizontalPager

                        GroupPagerPage(
                            groupId = group.id,
                            mainViewModel = mainViewModel,
                            selectedGuid = selectedGuid,
                            locateTarget = uiState.locateTarget,
                            doubleColumnDisplay = doubleColumnDisplay,
                            searchQuery = searchQuery,
                            onSelectServer = { guid -> onAction(MainAction.SelectServer(guid)) },
                            onEditServer = { guid, profile -> onAction(MainAction.EditServer(guid, profile)) },
                            onShareServer = { guid, profile ->
                                shareTarget = Triple(guid, profile, false)
                            },
                            onMoreServer = { guid, profile ->
                                shareTarget = Triple(guid, profile, true)
                            },
                            onRemoveServer = removeServer,
                            contentPadding = PaddingValues(
                                start = 0.dp,
                                top = 0.dp,
                                end = 0.dp,
                                bottom = bottomBarHeight + 8.dp
                            )
                        )
                    }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bottomBarHeightPx = it.height },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (remoteState.showFooter) {
                        FreeWayFooter(
                            config = remoteState.config,
                            onOpenUrl = { url -> Utils.openUri(context, url) },
                            onCopyContact = { contact ->
                                clipboardManager.setText(AnnotatedString(contact))
                                context.toast(R.string.freeway_copied)
                            }
                        )
                    }
                }
            }
        }
    }
}

/** FreeWay empty state: sparkle branding shown before the first server is added. */
@Composable
private fun FreeWayEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_freeway_sparkle),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(R.string.freeway_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
