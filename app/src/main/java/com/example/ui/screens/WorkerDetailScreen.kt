package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceStatus
import com.example.data.model.JobType
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.components.statusColors
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusNeutralBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.WorkersViewModel
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDetailScreen(
    workerId: Long,
    language: AppLanguage,
    currencySymbol: String,
    viewModel: WorkersViewModel,
    onEditWorker: (Long) -> Unit,
    onRecordPaymentForWorker: (Long) -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val detailFlow = remember(workerId) { viewModel.observeWorkerDetail(workerId) }
    val detail by detailFlow.collectAsStateWithLifecycle()
    val worker = detail.worker
    val summary = detail.salarySummary

    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddOvertimeDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.workerDetailTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (worker != null) {
                        IconButton(
                            onClick = { onEditWorker(worker.id) },
                            modifier = Modifier.testTag("edit_worker_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = strings.edit)
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_worker_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyDeep,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        if (worker == null || summary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(strings.loading)
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Worker Profile Header Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                WorkerAvatar(
                                    photoPath = worker.photoPath,
                                    fullName = worker.fullName,
                                    size = 64.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = worker.fullName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${worker.workerCode} • ${JobType.fromKey(worker.jobType).label(language)}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill(
                                            text = if (worker.isActive) strings.active else strings.inactive,
                                            textColor = if (worker.isActive) StatusPresent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            bgColor = if (worker.isActive) StatusPresentBg else StatusNeutralBg
                                        )
                                        StatusPill(
                                            text = "${DateUtils.formatCurrency(worker.dailyWage, currencySymbol)}/d",
                                            textColor = NavyDeep,
                                            bgColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    }
                                }
                            }
                            if (worker.mobileNumber.isNotBlank() || worker.address.isNotBlank() || worker.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(10.dp))
                                if (worker.mobileNumber.isNotBlank()) {
                                    InfoLine(strings.mobileNumber, worker.mobileNumber)
                                }
                                if (worker.address.isNotBlank()) {
                                    InfoLine(strings.address, worker.address)
                                }
                                InfoLine(strings.joiningDate, DateUtils.formatDateDisplay(worker.joiningDate, language))
                                if (worker.notes.isNotBlank()) {
                                    InfoLine(strings.notes, worker.notes)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onRecordPaymentForWorker(worker.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.recordPaymentAction, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { showAddOvertimeDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_overtime_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.addOvertime, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Individual Worker Salary Statement Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.salaryStatement,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MiniCountChip(strings.present, summary.presentDays.toString(), StatusPresent)
                                MiniCountChip(strings.halfDay, summary.halfDays.toString(), OrangeAccent)
                                MiniCountChip(strings.absent, summary.absentDays.toString(), StatusAbsent)
                                MiniCountChip(strings.leave, summary.leaveDays.toString(), NavyDeep)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            StatementRow(strings.payableDays, DateUtils.formatDays(summary.payableDays))
                            StatementRow(strings.baseEarned, DateUtils.formatCurrency(summary.baseEarned, currencySymbol))
                            StatementRow(
                                "${strings.overtimeAmount} (${DateUtils.formatNumber(summary.overtimeHours)}h)",
                                DateUtils.formatCurrency(summary.overtimeAmount, currencySymbol)
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            StatementRow(
                                strings.totalEarned,
                                DateUtils.formatCurrency(summary.totalEarned, currencySymbol),
                                isBold = true
                            )
                            StatementRow(strings.advancePaid, DateUtils.formatCurrency(summary.advancePaid, currencySymbol))
                            StatementRow(strings.salaryPaid, DateUtils.formatCurrency(summary.salaryPaid, currencySymbol))
                            StatementRow(strings.otherPaid, DateUtils.formatCurrency(summary.otherPaid, currencySymbol))
                            StatementRow(
                                strings.totalPaid,
                                DateUtils.formatCurrency(summary.totalPaid, currencySymbol),
                                valueColor = StatusPresent,
                                isBold = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (summary.outstandingBalance > 0) OrangeContainer else StatusPresentBg
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.outstandingBalance,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = DateUtils.formatCurrency(summary.outstandingBalance, currencySymbol),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (summary.outstandingBalance > 0) StatusAbsent else StatusPresent
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.neverCountAbsentNote,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }

                // Tabs: Attendance / Payments / Overtime
                item {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(strings.attendanceHistory, maxLines = 1) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(strings.paymentHistory, maxLines = 1) }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text(strings.overtimeEntries, maxLines = 1) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (detail.attendanceHistory.isEmpty()) {
                            item {
                                Text(
                                    strings.noAttendanceHistory,
                                    modifier = Modifier.padding(24.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(detail.attendanceHistory, key = { it.id }) { record ->
                                val status = AttendanceStatus.fromKey(record.status)
                                val (fg, bg) = statusColors(status)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                DateUtils.formatDateDisplay(record.date, language),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            val timeText = listOfNotNull(
                                                record.checkInTime?.let { "${strings.checkIn}: $it" },
                                                record.checkOutTime?.let { "${strings.checkOut}: $it" }
                                            ).joinToString(" • ")
                                            if (timeText.isNotBlank()) {
                                                Text(
                                                    timeText,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }
                                            if (record.latitude != null && record.longitude != null) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.LocationOn, null, Modifier.size(12.dp), tint = StatusPresent)
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(
                                                        "%.4f, %.4f (±%.0fm)".format(record.latitude, record.longitude, record.locationAccuracy ?: 0f),
                                                        style = MaterialTheme.typography.labelSmall.copy(color = StatusPresent)
                                                    )
                                                }
                                            }
                                        }
                                        StatusPill(strings.statusLabel(status), fg, bg)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (detail.paymentHistory.isEmpty()) {
                            item {
                                Text(
                                    strings.noPaymentsTitle,
                                    modifier = Modifier.padding(24.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(detail.paymentHistory, key = { it.id }) { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                DateUtils.formatDateDisplay(p.paymentDate, language),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                "${strings.categoryLabel(PaymentCategory.fromKey(p.category))} • ${strings.methodLabel(PaymentMethod.fromKey(p.method))}",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                            if (p.description.isNotBlank()) {
                                                Text(
                                                    p.description,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }
                                        }
                                        Text(
                                            DateUtils.formatCurrency(p.amount, currencySymbol),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = StatusPresent
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (detail.overtimeEntries.isEmpty()) {
                            item {
                                Text(
                                    "—",
                                    modifier = Modifier.padding(24.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(detail.overtimeEntries, key = { it.id }) { ot ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                DateUtils.formatDateDisplay(ot.date, language),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                "${DateUtils.formatNumber(ot.hours)} hrs • ${ot.notes}",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                        Text(
                                            DateUtils.formatCurrency(ot.amount, currencySymbol),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = OrangeAccent
                                            )
                                        )
                                        IconButton(onClick = { viewModel.deleteOvertime(ot) }) {
                                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StatusAbsent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && worker != null) {
        ConfirmActionDialog(
            title = strings.deleteWorkerTitle,
            body = strings.deleteWorkerBody,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteWorker(worker, onDeleted)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showAddOvertimeDialog && worker != null) {
        AddOvertimeDialog(
            onSave = { date, hours, amount, notes ->
                viewModel.addOvertime(worker.id, date, hours, amount, notes) {
                    showAddOvertimeDialog = false
                }
            },
            onDismiss = { showAddOvertimeDialog = false }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun StatementRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
                color = valueColor
            )
        )
    }
}

@Composable
private fun MiniCountChip(label: String, count: String, color: Color) {
    Column(
        modifier = Modifier
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            count,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = color)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(color = color)
        )
    }
}

@Composable
private fun AddOvertimeDialog(
    onSave: (String, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var hoursText by remember { mutableStateOf("2") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addOvertime, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text(strings.overtimeHours) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        error = null
                    },
                    label = { Text(strings.overtimeAmount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notes) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hrs = hoursText.toDoubleOrNull() ?: 0.0
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        error = strings.invalidAmount
                    } else {
                        onSave(DateUtils.todayIso(), hrs.coerceAtLeast(0.0), amt, notes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent)
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
