package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ReportType
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.MonthYearStepperDialog
import com.example.ui.components.WorkerPickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.ReportsViewModel
import com.example.util.DateUtils
import com.example.util.ReportExportManager
import kotlinx.coroutines.launch
import java.io.FileOutputStream

@Composable
fun ReportsScreen(viewModel: ReportsViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedWorkerId by viewModel.selectedWorkerId.collectAsStateWithLifecycle()
    val workers by viewModel.workers.collectAsStateWithLifecycle()
    val settings by viewModel.companySettings.collectAsStateWithLifecycle()
    val report by viewModel.reportData.collectAsStateWithLifecycle()

    var banner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var datePickerTarget by remember { mutableStateOf<String?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showWorkerPicker by remember { mutableStateOf(false) }

    val baseFileName = "DEBDAS_${selectedType.name}_${DateUtils.todayIso()}"

    val createPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        ReportExportManager.writePdf(context, os, report)
                    } ?: error("Cannot open stream")
                }.onSuccess {
                    banner = strings.exportSuccess to false
                }.onFailure {
                    banner = "${strings.exportFailed}: ${it.message}" to true
                }
            }
        }
    }

    val createXlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        ReportExportManager.writeXlsx(os, report)
                    } ?: error("Cannot open stream")
                }.onSuccess {
                    banner = strings.exportSuccess to false
                }.onFailure {
                    banner = "${strings.exportFailed}: ${it.message}" to true
                }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        ReportExportManager.writeCsv(os, report)
                    } ?: error("Cannot open stream")
                }.onSuccess {
                    banner = strings.exportSuccess to false
                }.onFailure {
                    banner = "${strings.exportFailed}: ${it.message}" to true
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = strings.reportsTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (banner != null) {
                item {
                    InlineMessageBanner(message = banner!!.first, isError = banner!!.second)
                }
            }

            // 6 Report Type Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportType.entries) { type ->
                        val selected = selectedType == type
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setReportType(type) },
                            label = { Text(strings.reportTitle(type)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("report_chip_${type.name}")
                        )
                    }
                }
            }

            // Contextual Date / Month / Worker Filters
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (selectedType) {
                            ReportType.DAILY_ATTENDANCE -> {
                                OutlinedTextField(
                                    value = DateUtils.formatDateDisplay(selectedDate, settings.language),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.date) },
                                    trailingIcon = { Icon(Icons.Default.CalendarMonth, null) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { datePickerTarget = "single" }
                                )
                            }
                            ReportType.MONTHLY_ATTENDANCE, ReportType.MONTHLY_SALARY -> {
                                OutlinedTextField(
                                    value = DateUtils.formatMonthYear(selectedMonth, settings.language),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.selectMonth) },
                                    trailingIcon = { Icon(Icons.Default.CalendarMonth, null) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showMonthPicker = true }
                                )
                            }
                            ReportType.INDIVIDUAL_WORKER, ReportType.PAYMENT_REPORT -> {
                                if (selectedType == ReportType.INDIVIDUAL_WORKER) {
                                    val w = workers.firstOrNull { it.id == selectedWorkerId } ?: workers.firstOrNull()
                                    OutlinedTextField(
                                        value = w?.let { "${it.fullName} (${it.workerCode})" } ?: strings.selectWorker,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(strings.worker) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showWorkerPicker = true }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = DateUtils.formatDateDisplay(startDate, settings.language),
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(strings.startDate) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { datePickerTarget = "start" }
                                    )
                                    OutlinedTextField(
                                        value = DateUtils.formatDateDisplay(endDate, settings.language),
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(strings.endDate) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { datePickerTarget = "end" }
                                    )
                                }
                            }
                            ReportType.OUTSTANDING_BALANCE -> {
                                Text(
                                    text = "${strings.generatedOn}: ${DateUtils.formatDateDisplay(DateUtils.todayIso(), settings.language)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        // Export Actions: PDF, XLSX, CSV, Share PDF
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { createPdfLauncher.launch("$baseFileName.pdf") },
                                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { createXlsxLauncher.launch("$baseFileName.xlsx") },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusPresent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_xlsx_button")
                            ) {
                                Icon(Icons.Default.TableChart, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("XLSX", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { createCsvLauncher.launch("$baseFileName.csv") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_csv_button")
                            ) {
                                Icon(Icons.Default.Description, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val file = ReportExportManager.getExportCacheFile(context, "$baseFileName.pdf")
                                        FileOutputStream(file).use { os ->
                                            ReportExportManager.writePdf(context, os, report)
                                        }
                                        ReportExportManager.shareExportFile(
                                            context, file, "application/pdf", report.title
                                        )
                                    }.onFailure {
                                        banner = "${strings.exportFailed}: ${it.message}" to true
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("share_report_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.share} PDF (${report.companyName})", maxLines = 1)
                        }
                    }
                }
            }

            // Summary Totals Card
            if (report.summaryItems.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusPresentBg,
                        border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            report.summaryItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    pair.forEach { (k, v) ->
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(k, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                            Text(v, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = NavyDeep))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Report Table Preview
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = report.companyName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = OrangeAccent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "${report.title} (${report.rows.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${strings.generatedOn}: ${report.generatedAt}",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        if (report.rows.isEmpty()) {
                            Text(
                                text = strings.noReportRows,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                Column {
                                    // Header Row
                                    Row(
                                        modifier = Modifier
                                            .background(NavyDeep, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .padding(vertical = 8.dp, horizontal = 8.dp)
                                    ) {
                                        report.headers.forEach { h ->
                                            Text(
                                                text = h,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier
                                                    .width(110.dp)
                                                    .padding(end = 6.dp)
                                            )
                                        }
                                    }
                                    // Rows
                                    report.rows.forEachIndexed { idx, row ->
                                        Row(
                                            modifier = Modifier
                                                .background(if (idx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.Transparent)
                                                .padding(vertical = 8.dp, horizontal = 8.dp)
                                        ) {
                                            row.forEach { cell ->
                                                Text(
                                                    text = cell,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier
                                                        .width(110.dp)
                                                        .padding(end = 6.dp)
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (datePickerTarget != null) {
        val initial = when (datePickerTarget) {
            "single" -> selectedDate
            "start" -> startDate
            else -> endDate
        }
        AppDatePickerDialog(
            initialDateIso = initial,
            onDateSelected = { picked ->
                when (datePickerTarget) {
                    "single" -> viewModel.setSelectedDate(picked)
                    "start" -> viewModel.setStartDate(picked)
                    "end" -> viewModel.setEndDate(picked)
                }
                datePickerTarget = null
            },
            onDismiss = { datePickerTarget = null }
        )
    }

    if (showMonthPicker) {
        MonthYearStepperDialog(
            initialMonth = selectedMonth,
            language = settings.language,
            onSelected = {
                viewModel.setSelectedMonth(it)
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false }
        )
    }

    if (showWorkerPicker) {
        WorkerPickerDialog(
            workers = workers,
            language = settings.language,
            onSelected = {
                viewModel.setSelectedWorkerId(it.id)
                showWorkerPicker = false
            },
            onDismiss = { showWorkerPicker = false }
        )
    }
}
