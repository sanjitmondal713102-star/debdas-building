package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CompanySettings
import com.example.data.model.DashboardStats
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.StatMetricCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusHalfDay
import com.example.ui.theme.StatusHalfDayBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    companySettings: CompanySettings,
    onNavigateWorkers: () -> Unit,
    onAddWorker: () -> Unit,
    onNavigateAttendance: () -> Unit,
    onNavigatePayments: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateSettings: () -> Unit,
    onRequestLogout: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sym = companySettings.currencySymbol
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_construction_banner)
    } else null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Branded Construction Hero Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavyDeep)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_construction_banner,
                            contentDescription = null,
                            placeholder = previewBanner,
                            error = previewBanner,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            NavyDeep.copy(alpha = 0.90f),
                                            NavyDeep.copy(alpha = 0.65f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanyLogoBadge(size = 52.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = companySettings.companyName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.dashboardSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    )
                                }
                                IconButton(
                                    onClick = onNavigateSettings,
                                    modifier = Modifier.testTag("dashboard_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = strings.navSettings,
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = onRequestLogout,
                                    modifier = Modifier.testTag("dashboard_logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Logout,
                                        contentDescription = strings.logout,
                                        tint = OrangeAccent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = strings.outstandingBalance,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White.copy(alpha = 0.82f)
                                        )
                                    )
                                    Text(
                                        text = DateUtils.formatCurrency(stats.totalOutstandingBalance, sym),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.testTag("dashboard_outstanding_value")
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = OrangeAccent
                                ) {
                                    Text(
                                        text = DateUtils.formatDateDisplay(stats.todayDate, companySettings.language),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Today Attendance Progress Summary
            item {
                val marked = stats.activeWorkers - stats.notMarkedToday
                val progress = if (stats.activeWorkers > 0) {
                    (marked.toFloat() / stats.activeWorkers.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateAttendance),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.todaySummaryTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "$marked / ${stats.activeWorkers} ${strings.ofWorkersMarked}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = OrangeAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = StatusPresent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        if (stats.halfDayToday > 0 || stats.leaveToday > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "${strings.halfDayToday}: ${stats.halfDayToday}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = StatusHalfDay)
                                )
                                Text(
                                    text = "${strings.leaveToday}: ${stats.leaveToday}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = StatusLeave)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Section
            item {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = strings.markAttendanceAction,
                        icon = Icons.Default.FactCheck,
                        containerColor = NavyDeep,
                        contentColor = Color.White,
                        onClick = onNavigateAttendance,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_attendance")
                    )
                    QuickActionTile(
                        label = strings.addWorkerAction,
                        icon = Icons.Default.PersonAdd,
                        containerColor = OrangeAccent,
                        contentColor = Color.White,
                        onClick = onAddWorker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_add_worker")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = strings.recordPaymentAction,
                        icon = Icons.Default.Payments,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = NavyDeep,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        onClick = onNavigatePayments,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_payment")
                    )
                    QuickActionTile(
                        label = strings.viewReportsAction,
                        icon = Icons.Default.Assessment,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = NavyDeep,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        onClick = onNavigateReports,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_reports")
                    )
                }
            }

            // 8 Required KPI Cards (2-column balanced grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            title = strings.totalWorkers,
                            value = stats.totalWorkers.toString(),
                            subtitle = "${strings.activeWorkersLabel}: ${stats.activeWorkers}",
                            icon = Icons.Default.Groups,
                            accentColor = NavyDeep,
                            iconBgColor = NavyContainer,
                            onClick = onNavigateWorkers,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_total_workers")
                        )
                        StatMetricCard(
                            title = strings.presentToday,
                            value = stats.presentToday.toString(),
                            subtitle = "${strings.halfDayToday}: ${stats.halfDayToday}",
                            icon = Icons.Default.CheckCircle,
                            accentColor = StatusPresent,
                            iconBgColor = StatusPresentBg,
                            onClick = onNavigateAttendance,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_present_today")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            title = strings.absentToday,
                            value = stats.absentToday.toString(),
                            subtitle = "${strings.leaveToday}: ${stats.leaveToday}",
                            icon = Icons.Default.Cancel,
                            accentColor = StatusAbsent,
                            iconBgColor = StatusAbsentBg,
                            onClick = onNavigateAttendance,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_absent_today")
                        )
                        StatMetricCard(
                            title = strings.notMarkedToday,
                            value = stats.notMarkedToday.toString(),
                            icon = Icons.Default.PendingActions,
                            accentColor = StatusHalfDay,
                            iconBgColor = StatusHalfDayBg,
                            onClick = onNavigateAttendance,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_not_marked")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            title = strings.totalDailyWage,
                            value = DateUtils.formatCurrency(stats.totalDailyWageBudget, sym),
                            icon = Icons.Default.Today,
                            accentColor = NavyDeep,
                            iconBgColor = StatusLeaveBg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_daily_wage")
                        )
                        StatMetricCard(
                            title = strings.monthlyWageTotal,
                            value = DateUtils.formatCurrency(stats.monthlyWageTotal, sym),
                            icon = Icons.Default.TrendingUp,
                            accentColor = OrangeAccent,
                            iconBgColor = OrangeContainer,
                            onClick = onNavigateReports,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_monthly_wage")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMetricCard(
                            title = strings.totalPaid,
                            value = DateUtils.formatCurrency(stats.totalPaidAllTime, sym),
                            subtitle = "${strings.monthlyPaid}: ${DateUtils.formatCurrency(stats.monthlyPaidTotal, sym)}",
                            icon = Icons.Default.AccountBalanceWallet,
                            accentColor = StatusPresent,
                            iconBgColor = StatusPresentBg,
                            onClick = onNavigatePayments,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_total_paid")
                        )
                        StatMetricCard(
                            title = strings.outstandingBalance,
                            value = DateUtils.formatCurrency(stats.totalOutstandingBalance, sym),
                            icon = Icons.Default.WarningAmber,
                            accentColor = if (stats.totalOutstandingBalance > 0) StatusAbsent else StatusPresent,
                            iconBgColor = if (stats.totalOutstandingBalance > 0) StatusAbsentBg else StatusPresentBg,
                            onClick = onNavigatePayments,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_outstanding")
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(60.dp),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shadowElevation = if (borderColor == null) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (borderColor != null) OrangeAccent else contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
