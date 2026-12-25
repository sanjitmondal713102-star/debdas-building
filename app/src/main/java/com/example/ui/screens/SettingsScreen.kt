package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.model.AppLanguage
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InlineMessageBanner
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.StatusAbsent
import com.example.ui.viewmodel.PinErrorType
import com.example.ui.viewmodel.SettingsViewModel
import com.example.util.DateUtils
import com.example.util.ParsedBackupData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onRequestLogout: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.companySettings.collectAsStateWithLifecycle()

    var companyName by remember { mutableStateOf(settings.companyName) }
    var companyAddress by remember { mutableStateOf(settings.companyAddress) }
    var defaultWageText by remember { mutableStateOf(DateUtils.formatNumber(settings.defaultDailyWage)) }

    LaunchedEffect(settings.companyName, settings.companyAddress, settings.defaultDailyWage) {
        companyName = settings.companyName
        companyAddress = settings.companyAddress
        defaultWageText = DateUtils.formatNumber(settings.defaultDailyWage)
    }

    var banner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pendingRestoreBackup by remember { mutableStateOf<ParsedBackupData?>(null) }
    var pendingCsvImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        viewModel.exportBackupJson(os)
                    } ?: error("Cannot open file")
                }.onSuccess {
                    banner = strings.backupExportedMsg to false
                }.onFailure {
                    banner = "${strings.backupErrorMsg} ${it.message ?: ""}" to true
                }
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Cannot read file")
                    viewModel.parseBackup(json)
                }.onSuccess { parsed ->
                    pendingRestoreBackup = parsed
                }.onFailure {
                    banner = "${strings.backupErrorMsg} ${it.message ?: ""}" to true
                }
            }
        }
    }

    val exportWorkersCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        viewModel.exportWorkersCsv(os)
                    } ?: error("Cannot open file")
                }.onSuccess {
                    banner = strings.csvExportedMsg to false
                }.onFailure {
                    banner = strings.backupErrorMsg to true
                }
            }
        }
    }

    val importWorkersCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingCsvImportUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyDeep,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (banner != null) {
                    item {
                        InlineMessageBanner(message = banner!!.first, isError = banner!!.second)
                    }
                }

                // Language Selection
                item {
                    SettingsSectionCard(title = strings.languageSetting, icon = Icons.Default.Language) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                Surface(
                                    onClick = { viewModel.setLanguage(lang) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) NavyDeep else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("settings_lang_${lang.code}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Admin PIN Security
                item {
                    SettingsSectionCard(title = strings.changePinSetting, icon = Icons.Default.Lock) {
                        Button(
                            onClick = { showChangePinDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_change_pin_button")
                        ) {
                            Icon(Icons.Default.Lock, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.changePinSetting, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Company Profile
                item {
                    SettingsSectionCard(title = strings.companyProfileSection, icon = Icons.Default.Business) {
                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it },
                            label = { Text(strings.companyNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = companyAddress,
                            onValueChange = { companyAddress = it },
                            label = { Text(strings.companyAddressLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = "INR (₹)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.currencyLabel) },
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = defaultWageText,
                                onValueChange = { defaultWageText = it },
                                label = { Text(strings.defaultDailyWageLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val wage = defaultWageText.toDoubleOrNull()
                                if (companyName.isBlank()) {
                                    banner = strings.requiredField to true
                                } else if (wage == null || wage <= 0.0) {
                                    banner = strings.invalidWageError to true
                                } else {
                                    viewModel.updateCompanyProfile(companyName, companyAddress, wage) { res ->
                                        banner = if (res.isSuccess) {
                                            strings.profileSavedMsg to false
                                        } else {
                                            (res.exceptionOrNull()?.message ?: strings.errorPrefix) to true
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_company_profile_button")
                        ) {
                            Icon(Icons.Default.Save, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.save, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Backup & Restore
                item {
                    SettingsSectionCard(title = strings.backupRestoreSection, icon = Icons.Default.Backup) {
                        Button(
                            onClick = { exportJsonLauncher.launch("DEBDAS_BACKUP_${DateUtils.todayIso()}.json") },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_json_backup_button")
                        ) {
                            Icon(Icons.Default.FileDownload, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportJsonBackup)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { restoreJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("restore_json_backup_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.restoreJsonBackup)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { exportWorkersCsvLauncher.launch("DEBDAS_WORKERS_${DateUtils.todayIso()}.csv") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.FileDownload, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Workers CSV", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { importWorkersCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.FileUpload, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Import CSV", maxLines = 1)
                            }
                        }
                    }
                }

                // About App
                item {
                    SettingsSectionCard(title = strings.aboutApp, icon = Icons.Default.Info) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CompanyLogoBadge(size = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    settings.companyName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "${strings.appVersionLabel} ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            strings.aboutAppBody,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                // Logout Button
                item {
                    Button(
                        onClick = onRequestLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusAbsent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_logout_button")
                    ) {
                        Icon(Icons.Default.Logout, null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.logout, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onSubmit = { current, newPin, confirm, cb ->
                viewModel.changePin(current, newPin, confirm) { err ->
                    if (err == PinErrorType.NONE) {
                        showChangePinDialog = false
                        banner = strings.pinChangedSuccess to false
                    }
                    cb(err)
                }
            },
            onDismiss = { showChangePinDialog = false }
        )
    }

    pendingRestoreBackup?.let { parsed ->
        val summaryText = "${strings.restoreConfirmBody}\n\n" +
            "${strings.totalWorkers}: ${parsed.summary.workerCount}\n" +
            "${strings.navAttendance}: ${parsed.summary.attendanceCount}\n" +
            "${strings.navPayments}: ${parsed.summary.paymentCount}\n" +
            "${strings.overtimeEntries}: ${parsed.summary.overtimeCount}"
        ConfirmActionDialog(
            title = strings.restoreConfirmTitle,
            body = summaryText,
            confirmText = strings.confirm,
            dismissText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                pendingRestoreBackup = null
                scope.launch {
                    runCatching { viewModel.applyRestoredBackup(parsed) }
                        .onSuccess { banner = strings.backupRestoredMsg to false }
                        .onFailure { banner = strings.backupErrorMsg to true }
                }
            },
            onDismiss = { pendingRestoreBackup = null }
        )
    }

    pendingCsvImportUri?.let { uri ->
        ConfirmActionDialog(
            title = strings.importConfirmTitle,
            body = strings.importConfirmBody,
            confirmText = strings.confirm,
            dismissText = strings.cancel,
            isDestructive = false,
            onConfirm = {
                pendingCsvImportUri = null
                scope.launch {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            viewModel.importWorkersFromCsv(stream)
                        } ?: error("Cannot read CSV")
                    }.onSuccess { (imported, skipped) ->
                        banner = "${strings.csvImportedMsg}: +$imported ($skipped skipped)" to false
                    }.onFailure {
                        banner = strings.backupErrorMsg to true
                    }
                }
            },
            onDismiss = { pendingCsvImportUri = null }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = OrangeAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ChangePinDialog(
    onSubmit: (String, String, String, (PinErrorType) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorType by remember { mutableStateOf(PinErrorType.NONE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.changePinSetting, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) currentPin = it },
                    label = { Text(strings.currentPin) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text(strings.newPin) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text(strings.confirmNewPin) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorType != PinErrorType.NONE) {
                    val msg = when (errorType) {
                        PinErrorType.WRONG_CURRENT_PIN -> strings.currentPinWrong
                        PinErrorType.MISMATCH -> strings.pinMismatchError
                        PinErrorType.INVALID_FORMAT -> strings.pinMustBe4Digits
                        else -> strings.wrongPinError
                    }
                    Text(msg, color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(currentPin, newPin, confirmPin) { errorType = it } },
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
