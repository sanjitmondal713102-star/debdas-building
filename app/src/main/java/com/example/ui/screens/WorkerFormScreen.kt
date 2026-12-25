package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import com.example.data.local.WorkerEntity
import com.example.data.model.AppLanguage
import com.example.data.model.JobType
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.WorkerAvatar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.viewmodel.WorkersViewModel
import com.example.util.DateUtils
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerFormScreen(
    workerId: Long?,
    defaultDailyWage: Double,
    language: AppLanguage,
    viewModel: WorkersViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isEditing = workerId != null && workerId > 0L
    var workerCode by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var jobType by remember { mutableStateOf(JobType.MASON) }
    var dailyWageText by remember { mutableStateOf(DateUtils.formatNumber(defaultDailyWage)) }
    var joiningDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var isActive by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }

    var jobMenuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(workerId) {
        if (isEditing && workerId != null) {
            viewModel.getWorkerById(workerId)?.let { existing ->
                workerCode = existing.workerCode
                fullName = existing.fullName
                mobileNumber = existing.mobileNumber
                address = existing.address
                photoPath = existing.photoPath
                jobType = JobType.fromKey(existing.jobType)
                dailyWageText = DateUtils.formatNumber(existing.dailyWage)
                joiningDate = existing.joiningDate
                isActive = existing.isActive
                notes = existing.notes
                createdAt = existing.createdAt
            }
        } else {
            workerCode = viewModel.generateNextCode()
        }
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = PhotoStorageHelper.copyPhotoToInternalStorage(context, uri)
                if (savedPath != null) {
                    photoPath = savedPath
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) strings.editWorkerTitle else strings.addWorkerTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("worker_form_back")) {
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage != null) {
                    InlineMessageBanner(message = errorMessage!!, isError = true)
                }

                // Photo & Auto ID Header
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkerAvatar(
                            photoPath = photoPath,
                            fullName = fullName.ifBlank { "W" },
                            size = 68.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.workerId}: $workerCode",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("pick_worker_photo_button")
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (photoPath == null) strings.pickPhoto else strings.changePhoto)
                                }
                                if (photoPath != null) {
                                    TextButton(onClick = { photoPath = null }) {
                                        Text(strings.removePhoto)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorMessage = null
                    },
                    label = { Text("${strings.fullName} *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_name_input")
                )

                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { input ->
                        if (input.length <= 10 && input.all { it.isDigit() }) {
                            mobileNumber = input
                            errorMessage = null
                        }
                    },
                    label = { Text(strings.mobileNumber) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_mobile_input")
                )

                ExposedDropdownMenuBox(
                    expanded = jobMenuExpanded,
                    onExpandedChange = { jobMenuExpanded = !jobMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = jobType.label(language),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.jobType) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = jobMenuExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("worker_job_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = jobMenuExpanded,
                        onDismissRequest = { jobMenuExpanded = false }
                    ) {
                        JobType.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label(language)) },
                                onClick = {
                                    jobType = option
                                    jobMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = dailyWageText,
                    onValueChange = {
                        dailyWageText = it
                        errorMessage = null
                    },
                    label = { Text("${strings.dailyWage} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_wage_input")
                )

                OutlinedTextField(
                    value = DateUtils.formatDateDisplay(joiningDate, language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.joiningDate) },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = strings.joiningDate)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.address) },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_address_input")
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.workerStatus,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = if (isActive) strings.active else strings.inactive,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = OrangeAccent),
                            modifier = Modifier.testTag("worker_active_switch")
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("${strings.notes} (${strings.optional})") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_notes_input")
                )

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        val wage = dailyWageText.toDoubleOrNull()
                        when {
                            fullName.isBlank() -> errorMessage = strings.requiredField
                            mobileNumber.isNotBlank() && mobileNumber.length != 10 -> errorMessage = strings.invalidMobileError
                            wage == null || wage <= 0.0 -> errorMessage = strings.invalidWageError
                            else -> {
                                isSaving = true
                                val entity = WorkerEntity(
                                    id = workerId ?: 0L,
                                    workerCode = workerCode,
                                    fullName = fullName,
                                    mobileNumber = mobileNumber,
                                    address = address,
                                    photoPath = photoPath,
                                    jobType = jobType.storageKey,
                                    dailyWage = wage,
                                    joiningDate = joiningDate,
                                    isActive = isActive,
                                    notes = notes,
                                    createdAt = createdAt
                                )
                                viewModel.saveWorker(entity) { result ->
                                    isSaving = false
                                    result.onSuccess { onSaved() }
                                        .onFailure { errorMessage = it.message ?: strings.errorPrefix }
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_worker_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDateIso = joiningDate,
            onDateSelected = {
                joiningDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}
