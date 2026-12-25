package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppContainer
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.viewmodel.AttendanceViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.PaymentsViewModel
import com.example.ui.viewmodel.ReportsViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.WorkersViewModel

enum class MainTab {
    DASHBOARD,
    WORKERS,
    ATTENDANCE,
    PAYMENTS,
    REPORTS
}

sealed class SubScreen {
    data object None : SubScreen()
    data class WorkerForm(val workerId: Long?) : SubScreen()
    data class WorkerDetail(val workerId: Long) : SubScreen()
    data object Settings : SubScreen()
}

private data class NavItemSpec(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String,
    val testTag: String
)

@Composable
fun MainShell(
    container: AppContainer,
    onLogout: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dashboardVm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container.repository, container.preferences))
    val workersVm: WorkersViewModel = viewModel(factory = WorkersViewModel.factory(container.repository))
    val attendanceVm: AttendanceViewModel = viewModel(factory = AttendanceViewModel.factory(container.repository))
    val paymentsVm: PaymentsViewModel = viewModel(factory = PaymentsViewModel.factory(container.repository))
    val reportsVm: ReportsViewModel = viewModel(factory = ReportsViewModel.factory(container.repository, container.preferences))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container.repository, container.preferences))

    val stats by dashboardVm.stats.collectAsStateWithLifecycle()
    val settings by dashboardVm.companySettings.collectAsStateWithLifecycle()
    val workers by workersVm.workersWithBalance.collectAsStateWithLifecycle()
    val workerSearch by workersVm.searchQuery.collectAsStateWithLifecycle()
    val workerFilter by workersVm.filter.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
    var paymentPreselectWorkerId by remember { mutableStateOf<Long?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (subScreen == SubScreen.None && currentTab != MainTab.DASHBOARD) {
        BackHandler { currentTab = MainTab.DASHBOARD }
    }

    when (val sub = subScreen) {
        is SubScreen.WorkerForm -> {
            WorkerFormScreen(
                workerId = sub.workerId,
                defaultDailyWage = settings.defaultDailyWage,
                language = settings.language,
                viewModel = workersVm,
                onSaved = {
                    subScreen = if (sub.workerId != null) {
                        SubScreen.WorkerDetail(sub.workerId)
                    } else SubScreen.None
                },
                onBack = {
                    subScreen = if (sub.workerId != null) {
                        SubScreen.WorkerDetail(sub.workerId)
                    } else SubScreen.None
                }
            )
            return
        }

        is SubScreen.WorkerDetail -> {
            WorkerDetailScreen(
                workerId = sub.workerId,
                language = settings.language,
                currencySymbol = settings.currencySymbol,
                viewModel = workersVm,
                onEditWorker = { id -> subScreen = SubScreen.WorkerForm(id) },
                onRecordPaymentForWorker = { wid ->
                    paymentPreselectWorkerId = wid
                    subScreen = SubScreen.None
                    currentTab = MainTab.PAYMENTS
                },
                onDeleted = { subScreen = SubScreen.None },
                onBack = { subScreen = SubScreen.None }
            )
            return
        }

        SubScreen.Settings -> {
            SettingsScreen(
                viewModel = settingsVm,
                onRequestLogout = { showLogoutDialog = true },
                onBack = { subScreen = SubScreen.None }
            )
            if (showLogoutDialog) {
                ConfirmActionDialog(
                    title = strings.logoutConfirmTitle,
                    body = strings.logoutConfirmBody,
                    confirmText = strings.logout,
                    dismissText = strings.cancel,
                    isDestructive = true,
                    onConfirm = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    onDismiss = { showLogoutDialog = false }
                )
            }
            return
        }

        SubScreen.None -> Unit
    }

    val navItems = listOf(
        NavItemSpec(MainTab.DASHBOARD, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, strings.navDashboard, "nav_dashboard"),
        NavItemSpec(MainTab.WORKERS, Icons.Filled.Groups, Icons.Outlined.Groups, strings.navWorkers, "nav_workers"),
        NavItemSpec(MainTab.ATTENDANCE, Icons.Filled.FactCheck, Icons.Outlined.FactCheck, strings.navAttendance, "nav_attendance"),
        NavItemSpec(MainTab.PAYMENTS, Icons.Filled.Payments, Icons.Outlined.Payments, strings.navPayments, "nav_payments"),
        NavItemSpec(MainTab.REPORTS, Icons.Filled.Assessment, Icons.Outlined.Assessment, strings.navReports, "nav_reports")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = OrangeAccent,
                                    selectedTextColor = NavyDeep,
                                    indicatorColor = OrangeContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                    MainTabContent(
                        currentTab = currentTab,
                        stats = stats,
                        settings = settings,
                        workers = workers,
                        workerSearch = workerSearch,
                        workerFilter = workerFilter,
                        workersVm = workersVm,
                        attendanceVm = attendanceVm,
                        paymentsVm = paymentsVm,
                        reportsVm = reportsVm,
                        paymentPreselectWorkerId = paymentPreselectWorkerId,
                        onConsumePaymentWorker = { paymentPreselectWorkerId = null },
                        onNavigateTab = { currentTab = it },
                        onOpenWorkerForm = { subScreen = SubScreen.WorkerForm(it) },
                        onOpenWorkerDetail = { subScreen = SubScreen.WorkerDetail(it) },
                        onOpenSettings = { subScreen = SubScreen.Settings },
                        onRequestLogout = { showLogoutDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 4.dp,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OrangeAccent,
                                    selectedTextColor = NavyDeep,
                                    indicatorColor = OrangeContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                MainTabContent(
                    currentTab = currentTab,
                    stats = stats,
                    settings = settings,
                    workers = workers,
                    workerSearch = workerSearch,
                    workerFilter = workerFilter,
                    workersVm = workersVm,
                    attendanceVm = attendanceVm,
                    paymentsVm = paymentsVm,
                    reportsVm = reportsVm,
                    paymentPreselectWorkerId = paymentPreselectWorkerId,
                    onConsumePaymentWorker = { paymentPreselectWorkerId = null },
                    onNavigateTab = { currentTab = it },
                    onOpenWorkerForm = { subScreen = SubScreen.WorkerForm(it) },
                    onOpenWorkerDetail = { subScreen = SubScreen.WorkerDetail(it) },
                    onOpenSettings = { subScreen = SubScreen.Settings },
                    onRequestLogout = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                )
            }
        }
    }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = strings.logoutConfirmTitle,
            body = strings.logoutConfirmBody,
            confirmText = strings.logout,
            dismissText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun MainTabContent(
    currentTab: MainTab,
    stats: com.example.data.model.DashboardStats,
    settings: com.example.data.model.CompanySettings,
    workers: List<com.example.ui.viewmodel.WorkerListItemUi>,
    workerSearch: String,
    workerFilter: com.example.ui.viewmodel.WorkerFilter,
    workersVm: WorkersViewModel,
    attendanceVm: AttendanceViewModel,
    paymentsVm: PaymentsViewModel,
    reportsVm: ReportsViewModel,
    paymentPreselectWorkerId: Long?,
    onConsumePaymentWorker: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onOpenWorkerForm: (Long?) -> Unit,
    onOpenWorkerDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        when (currentTab) {
            MainTab.DASHBOARD -> DashboardScreen(
                stats = stats,
                companySettings = settings,
                onNavigateWorkers = { onNavigateTab(MainTab.WORKERS) },
                onAddWorker = { onOpenWorkerForm(null) },
                onNavigateAttendance = { onNavigateTab(MainTab.ATTENDANCE) },
                onNavigatePayments = { onNavigateTab(MainTab.PAYMENTS) },
                onNavigateReports = { onNavigateTab(MainTab.REPORTS) },
                onNavigateSettings = onOpenSettings,
                onRequestLogout = onRequestLogout
            )

            MainTab.WORKERS -> WorkersScreen(
                workers = workers,
                searchQuery = workerSearch,
                activeFilter = workerFilter,
                language = settings.language,
                currencySymbol = settings.currencySymbol,
                onSearchChange = workersVm::setSearchQuery,
                onFilterChange = workersVm::setFilter,
                onAddWorker = { onOpenWorkerForm(null) },
                onWorkerClick = onOpenWorkerDetail
            )

            MainTab.ATTENDANCE -> AttendanceScreen(
                language = settings.language,
                viewModel = attendanceVm,
                onAddWorker = { onOpenWorkerForm(null) }
            )

            MainTab.PAYMENTS -> PaymentsScreen(
                language = settings.language,
                currencySymbol = settings.currencySymbol,
                initialWorkerId = paymentPreselectWorkerId,
                onConsumeInitialWorker = onConsumePaymentWorker,
                viewModel = paymentsVm
            )

            MainTab.REPORTS -> ReportsScreen(viewModel = reportsVm)
        }
    }
}
