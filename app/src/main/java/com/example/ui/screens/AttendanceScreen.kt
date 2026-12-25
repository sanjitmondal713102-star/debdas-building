package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AttendanceEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceStatus
import com.example.data.model.JobType
import com.example.data.repository.AttendanceSaveResult
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.AppTimePickerDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.components.statusColors
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusHalfDay
import com.example.ui.theme.StatusHalfDayBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusNeutralBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.AttendanceViewModel
import com.example.util.DateUtils
import com.example.util.LocationHelper
import kotlinx.coroutines.launch

@Composable
fun AttendanceScreen(
    language: AppLanguage,
    viewModel: AttendanceViewModel,
    onAddWorker: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val dailyRows by viewModel.dailyRows.collectAsStateWithLifecycle()
    val summary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val historyRows by viewModel.historyRows.collectAsStateWithLifecycle()
    val currentGps by viewModel.currentGps.collectAsStateWithLifecycle()
    val gpsUnavailable by viewModel.gpsUnavailableNotice.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var bannerMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Correction / detail dialog state
    var editingRow by remember { mutableStateOf<Pair<Long, AttendanceEntity?>?>(null) }
    var editingWorkerName by remember { mutableStateOf("") }
    var pendingDuplicate by remember { mutableStateOf<Triple<Long, AttendanceStatus, AttendanceEntity>?>(null) }
    var deleteConfirmRecord by remember { mutableStateOf<AttendanceEntity?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = LocationHelper.getCurrentLocationOrNull(context)
                viewModel.setGpsSnapshot(loc)
                bannerMessage = if (loc != null) {
                    "${strings.gpsActive}: %.4f, %.4f".format(loc.latitude, loc.longitude) to false
                } else {
                    strings.gpsUnavailableManual to true
                }
            }
        } else {
            viewModel.setGpsSnapshot(null)
            bannerMessage = strings.gpsPermissionNeeded to true
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.attendanceTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(strings.dailyAttendanceTab, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("attendance_tab_daily")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(strings.historyTab, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("attendance_tab_history")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (bannerMessage != null) {
                InlineMessageBanner(
                    message = bannerMessage!!.first,
                    isError = bannerMessage!!.second,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (activeTab == 0) {
                DateNavigatorBar(
                    dateIso = selectedDate,
                    language = language,
                    onPrevDay = { viewModel.stepDate(-1) },
                    onNextDay = { viewModel.stepDate(1) },
                    onPickDate = { showDatePicker = true }
                )
                Spacer(modifier = Modifier.height(10.dp))

                // GPS Status & Bulk Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) {
                                scope.launch {
                                    val loc = LocationHelper.getCurrentLocationOrNull(context)
                                    viewModel.setGpsSnapshot(loc)
                                    bannerMessage = if (loc != null) {
                                        "${strings.gpsActive}: %.4f, %.4f (±%.0fm)".format(loc.latitude, loc.longitude, loc.accuracyMeters) to false
                                    } else {
                                        strings.gpsUnavailableManual to true
                                    }
                                }
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (currentGps != null) StatusPresent else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("capture_gps_button")
                    ) {
                        Icon(
                            imageVector = if (currentGps != null) Icons.Default.GpsFixed else Icons.Default.GpsOff,
                            contentDescription = strings.captureGps,
                            tint = if (currentGps != null) StatusPresent else OrangeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                currentGps != null -> "${strings.gpsActive} (±${currentGps!!.accuracyMeters.toInt()}m)"
                                gpsUnavailable -> strings.manualEntryBadge
                                else -> strings.captureGps
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    if (summary.notMarked > 0) {
                        Button(
                            onClick = {
                                viewModel.markAllUnmarkedPresent { count ->
                                    bannerMessage = "$count • ${strings.attendanceSavedMsg}" to false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mark_all_present_button")
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.markAllPresent, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Daily Summary Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryBadge(strings.present, summary.present, StatusPresent)
                        SummaryBadge(strings.halfDay, summary.halfDay, StatusHalfDay)
                        SummaryBadge(strings.leave, summary.leave, StatusLeave)
                        SummaryBadge(strings.absent, summary.absent, StatusAbsent)
                        SummaryBadge(strings.notMarkedToday, summary.notMarked, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (dailyRows.isEmpty()) {
                    EmptyStateView(
                        title = strings.noActiveWorkersMsg,
                        body = strings.noWorkersBody,
                        actionLabel = strings.addWorkerAction,
                        onAction = onAddWorker
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(dailyRows, key = { it.worker.id }) { row ->
                            val w = row.worker
                            val rec = row.record
                            val currentStatus = rec?.let { AttendanceStatus.fromKey(it.status) }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_card_${w.workerCode}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        WorkerAvatar(w.photoPath, w.fullName, size = 44.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = w.fullName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${w.workerCode} • ${JobType.fromKey(w.jobType).label(language)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                        if (rec != null) {
                                            IconButton(
                                                onClick = {
                                                    editingWorkerName = w.fullName
                                                    editingRow = w.id to rec
                                                },
                                                modifier = Modifier.testTag("edit_attendance_${w.workerCode}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.editAttendance, tint = NavyDeep)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceStatus.entries.forEach { st ->
                                            val isSelected = currentStatus == st
                                            val (fg, bg) = statusColors(st)
                                            Surface(
                                                onClick = {
                                                    viewModel.markAttendance(
                                                        workerId = w.id,
                                                        date = selectedDate,
                                                        status = st,
                                                        allowCorrection = false
                                                    ) { result ->
                                                        when (result) {
                                                            is AttendanceSaveResult.Success -> {
                                                                bannerMessage = (if (result.wasCorrection) strings.attendanceCorrectedMsg else strings.attendanceSavedMsg) to false
                                                            }
                                                            is AttendanceSaveResult.DuplicateFound -> {
                                                                if (result.existing.status != st.storageKey) {
                                                                    pendingDuplicate = Triple(w.id, st, result.existing)
                                                                } else {
                                                                    bannerMessage = strings.duplicateAttendanceTitle to true
                                                                }
                                                            }
                                                            is AttendanceSaveResult.Error -> {
                                                                bannerMessage = result.message to true
                                                            }
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSelected) fg else bg,
                                                border = BorderStroke(1.dp, if (isSelected) fg else fg.copy(alpha = 0.25f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("att_btn_${w.workerCode}_${st.storageKey}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                                                    Text(
                                                        text = strings.statusLabel(st),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = if (isSelected) Color.White else fg,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (rec != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (!rec.checkInTime.isNullOrBlank()) {
                                                    Text(
                                                        text = "${strings.checkIn}: ${rec.checkInTime}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    )
                                                }
                                                if (!rec.checkOutTime.isNullOrBlank()) {
                                                    Text(
                                                        text = "${strings.checkOut}: ${rec.checkOutTime}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    )
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (rec.isCorrected) {
                                                    StatusPill(strings.correctedBadge, StatusHalfDay, StatusHalfDayBg)
                                                }
                                                if (rec.latitude != null && rec.longitude != null) {
                                                    StatusPill("GPS", StatusPresent, StatusPresentBg)
                                                } else {
                                                    StatusPill(strings.manualEntryBadge, NavyDeep, StatusNeutralBg)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // History Tab
                if (historyRows.isEmpty()) {
                    EmptyStateView(
                        title = strings.noAttendanceHistory,
                        body = strings.dailyAttendanceTab,
                        showIllustration = false
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(historyRows, key = { it.attendance.id }) { item ->
                            val rec = item.attendance
                            val st = AttendanceStatus.fromKey(rec.status)
                            val (fg, bg) = statusColors(st)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.workerName} (${item.workerCode})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = DateUtils.formatDateDisplay(rec.date, language),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        if (rec.latitude != null && rec.longitude != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.LocationOn, null, Modifier.size(12.dp), tint = StatusPresent)
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    "%.4f, %.4f (±%.0fm)".format(rec.latitude, rec.longitude, rec.locationAccuracy ?: 0f),
                                                    style = MaterialTheme.typography.labelSmall.copy(color = StatusPresent)
                                                )
                                            }
                                        } else {
                                            Text(
                                                strings.manualEntryBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusPill(strings.statusLabel(st), fg, bg)
                                        Row {
                                            IconButton(onClick = {
                                                editingWorkerName = item.workerName
                                                editingRow = rec.workerId to rec
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { deleteConfirmRecord = rec }) {
                                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StatusAbsent, modifier = Modifier.size(18.dp))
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
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDateIso = selectedDate,
            onDateSelected = {
                viewModel.selectDate(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    pendingDuplicate?.let { (workerId, newStatus, existing) ->
        ConfirmActionDialog(
            title = strings.duplicateAttendanceTitle,
            body = strings.duplicateAttendanceBody,
            confirmText = strings.correctExisting,
            dismissText = strings.cancel,
            isDestructive = false,
            onConfirm = {
                pendingDuplicate = null
                viewModel.markAttendance(
                    workerId = workerId,
                    date = existing.date,
                    status = newStatus,
                    checkInTime = existing.checkInTime,
                    checkOutTime = existing.checkOutTime,
                    overtimeHours = existing.overtimeHours,
                    overtimeAmount = existing.overtimeAmount,
                    notes = existing.notes,
                    allowCorrection = true
                ) { res ->
                    if (res is AttendanceSaveResult.Success) {
                        bannerMessage = strings.attendanceCorrectedMsg to false
                    }
                }
            },
            onDismiss = { pendingDuplicate = null }
        )
    }

    editingRow?.let { (workerId, existing) ->
        if (existing != null) {
            AttendanceCorrectionDialog(
                workerName = editingWorkerName,
                existing = existing,
                onSave = { status, inTime, outTime, otHrs, otAmt, note ->
                    viewModel.markAttendance(
                        workerId = workerId,
                        date = existing.date,
                        status = status,
                        checkInTime = inTime,
                        checkOutTime = outTime,
                        overtimeHours = otHrs,
                        overtimeAmount = otAmt,
                        notes = note,
                        allowCorrection = true
                    ) { res ->
                        editingRow = null
                        if (res is AttendanceSaveResult.Success) {
                            bannerMessage = strings.attendanceCorrectedMsg to false
                        }
                    }
                },
                onDismiss = { editingRow = null }
            )
        }
    }

    deleteConfirmRecord?.let { rec ->
        ConfirmActionDialog(
            title = strings.deleteAttendanceTitle,
            body = strings.deleteAttendanceBody,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                viewModel.deleteAttendance(rec)
                deleteConfirmRecord = null
            },
            onDismiss = { deleteConfirmRecord = null }
        )
    }
}

@Composable
private fun SummaryBadge(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1
        )
    }
}

@Composable
private fun AttendanceCorrectionDialog(
    workerName: String,
    existing: AttendanceEntity,
    onSave: (AttendanceStatus, String?, String?, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var status by remember { mutableStateOf(AttendanceStatus.fromKey(existing.status)) }
    var checkIn by remember { mutableStateOf(existing.checkInTime ?: "") }
    var checkOut by remember { mutableStateOf(existing.checkOutTime ?: "") }
    var otHours by remember { mutableStateOf(if (existing.overtimeHours > 0) DateUtils.formatNumber(existing.overtimeHours) else "") }
    var otAmount by remember { mutableStateOf(if (existing.overtimeAmount > 0) DateUtils.formatNumber(existing.overtimeAmount) else "") }
    var notes by remember { mutableStateOf(existing.notes) }
    var pickTimeFor by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(strings.editAttendance, fontWeight = FontWeight.Bold)
                Text(workerName, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AttendanceStatus.entries.forEach { st ->
                        val selected = status == st
                        val (fg, bg) = statusColors(st)
                        Surface(
                            onClick = { status = st },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) fg else bg,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    strings.statusLabel(st),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) Color.White else fg,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = checkIn,
                        onValueChange = { checkIn = it },
                        label = { Text(strings.checkIn) },
                        trailingIcon = {
                            IconButton(onClick = { pickTimeFor = "in" }) {
                                Icon(Icons.Default.AccessTime, null, Modifier.size(18.dp))
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = checkOut,
                        onValueChange = { checkOut = it },
                        label = { Text(strings.checkOut) },
                        trailingIcon = {
                            IconButton(onClick = { pickTimeFor = "out" }) {
                                Icon(Icons.Default.AccessTime, null, Modifier.size(18.dp))
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = otHours,
                        onValueChange = { otHours = it },
                        label = { Text(strings.overtimeHours) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = otAmount,
                        onValueChange = { otAmount = it },
                        label = { Text(strings.overtimeAmount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notes) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        status,
                        checkIn.ifBlank { null },
                        checkOut.ifBlank { null },
                        otHours.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        otAmount.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        notes
                    )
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

    if (pickTimeFor != null) {
        AppTimePickerDialog(
            initialTime = if (pickTimeFor == "in") checkIn else checkOut,
            title = if (pickTimeFor == "in") strings.checkIn else strings.checkOut,
            onTimeSelected = { time ->
                if (pickTimeFor == "in") checkIn = time else checkOut = time
                pickTimeFor = null
            },
            onDismiss = { pickTimeFor = null }
        )
    }
}
