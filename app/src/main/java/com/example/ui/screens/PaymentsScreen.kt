package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.local.PaymentEntity
import com.example.data.local.WorkerEntity
import com.example.data.model.AppLanguage
import com.example.data.model.PaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.repository.PaymentSaveResult
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerPickerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangeDark
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.PaymentsViewModel
import com.example.util.DateUtils

@Composable
fun PaymentsScreen(
    language: AppLanguage,
    currencySymbol: String,
    initialWorkerId: Long? = null,
    onConsumeInitialWorker: () -> Unit = {},
    viewModel: PaymentsViewModel
) {
    val strings = LocalAppStrings.current
    val payments by viewModel.paymentsUi.collectAsStateWithLifecycle()
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val workers by viewModel.workers.collectAsStateWithLifecycle()
    val balances by viewModel.workerBalances.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    var showPaymentDialog by remember { mutableStateOf(false) }
    var editingPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var preselectedWorkerId by remember { mutableStateOf<Long?>(null) }
    var deleteConfirmPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var pendingDuplicateData by remember { mutableStateOf<PaymentDraft?>(null) }
    var bannerMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(initialWorkerId) {
        if (initialWorkerId != null) {
            preselectedWorkerId = initialWorkerId
            editingPayment = null
            showPaymentDialog = true
            onConsumeInitialWorker()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingPayment = null
                    preselectedWorkerId = null
                    showPaymentDialog = true
                },
                containerColor = OrangeAccent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_payment_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.recordPaymentTitle)
            }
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
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.paymentsTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Navy Financial Overview Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                strings.totalOutstandingCard,
                                style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.78f))
                            )
                            Text(
                                DateUtils.formatCurrency(overview.totalOutstanding, currencySymbol),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.testTag("payments_total_outstanding")
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                strings.thisMonthPaid,
                                style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.78f))
                            )
                            Text(
                                DateUtils.formatCurrency(overview.thisMonthPaid, currencySymbol),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = OrangeAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (bannerMessage != null) {
                    InlineMessageBanner(
                        message = bannerMessage!!.first,
                        isError = bannerMessage!!.second,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { viewModel.setCategoryFilter(null) },
                        label = { Text(strings.all) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyDeep,
                            selectedLabelColor = Color.White
                        )
                    )
                    PaymentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { viewModel.setCategoryFilter(cat) },
                            label = { Text(strings.categoryLabel(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrangeAccent,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (payments.isEmpty()) {
                    EmptyStateView(
                        title = strings.noPaymentsTitle,
                        body = strings.noPaymentsBody,
                        actionLabel = strings.recordPaymentAction,
                        onAction = {
                            editingPayment = null
                            showPaymentDialog = true
                        },
                        showIllustration = false
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 92.dp, top = 4.dp)
                    ) {
                        items(payments, key = { it.payment.id }) { item ->
                            val p = item.payment
                            val cat = PaymentCategory.fromKey(p.category)
                            val meth = PaymentMethod.fromKey(p.method)
                            val (catFg, catBg) = when (cat) {
                                PaymentCategory.ADVANCE -> OrangeDark to OrangeContainer
                                PaymentCategory.SALARY -> StatusPresent to StatusPresentBg
                                PaymentCategory.OTHER -> StatusLeave to StatusLeaveBg
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = item.workerName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            StatusPill(strings.categoryLabel(cat), catFg, catBg)
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "${DateUtils.formatDateDisplay(p.paymentDate, language)} • ${strings.methodLabel(meth)}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        if (p.description.isNotBlank()) {
                                            Text(
                                                text = p.description,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = DateUtils.formatCurrency(p.amount, currencySymbol),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = StatusPresent
                                            )
                                        )
                                        Row {
                                            IconButton(onClick = {
                                                editingPayment = p
                                                showPaymentDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { deleteConfirmPayment = p }) {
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

    if (showPaymentDialog) {
        PaymentEntryDialog(
            workers = workers,
            balances = balances,
            currencySymbol = currencySymbol,
            language = language,
            existing = editingPayment,
            preselectedWorkerId = preselectedWorkerId,
            onSave = { draft ->
                if (editingPayment != null) {
                    viewModel.updatePayment(
                        editingPayment!!.copy(
                            workerId = draft.workerId,
                            paymentDate = draft.date,
                            amount = draft.amount,
                            method = draft.method.storageKey,
                            category = draft.category.storageKey,
                            description = draft.description
                        )
                    ) { result ->
                        showPaymentDialog = false
                        editingPayment = null
                        result.onSuccess { bannerMessage = strings.paymentUpdatedMsg to false }
                            .onFailure { bannerMessage = (it.message ?: strings.errorPrefix) to true }
                    }
                } else {
                    viewModel.recordPayment(
                        workerId = draft.workerId,
                        date = draft.date,
                        amount = draft.amount,
                        method = draft.method,
                        category = draft.category,
                        description = draft.description,
                        allowDuplicate = false
                    ) { result ->
                        when (result) {
                            is PaymentSaveResult.Success -> {
                                showPaymentDialog = false
                                bannerMessage = strings.paymentSavedMsg to false
                            }
                            PaymentSaveResult.DuplicateDetected -> {
                                showPaymentDialog = false
                                pendingDuplicateData = draft
                            }
                            is PaymentSaveResult.Error -> {
                                bannerMessage = result.message to true
                            }
                        }
                    }
                }
            },
            onDismiss = {
                showPaymentDialog = false
                editingPayment = null
            }
        )
    }

    pendingDuplicateData?.let { draft ->
        ConfirmActionDialog(
            title = strings.duplicatePaymentTitle,
            body = strings.duplicatePaymentBody,
            confirmText = strings.saveAnyway,
            dismissText = strings.cancel,
            isDestructive = false,
            onConfirm = {
                pendingDuplicateData = null
                viewModel.recordPayment(
                    workerId = draft.workerId,
                    date = draft.date,
                    amount = draft.amount,
                    method = draft.method,
                    category = draft.category,
                    description = draft.description,
                    allowDuplicate = true
                ) { res ->
                    if (res is PaymentSaveResult.Success) {
                        bannerMessage = strings.paymentSavedMsg to false
                    }
                }
            },
            onDismiss = { pendingDuplicateData = null }
        )
    }

    deleteConfirmPayment?.let { p ->
        ConfirmActionDialog(
            title = strings.deletePaymentTitle,
            body = strings.deletePaymentBody,
            confirmText = strings.delete,
            dismissText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                viewModel.deletePayment(p) {
                    bannerMessage = strings.paymentDeletedMsg to false
                }
                deleteConfirmPayment = null
            },
            onDismiss = { deleteConfirmPayment = null }
        )
    }
}

private data class PaymentDraft(
    val workerId: Long,
    val date: String,
    val amount: Double,
    val method: PaymentMethod,
    val category: PaymentCategory,
    val description: String
)

@Composable
private fun PaymentEntryDialog(
    workers: List<WorkerEntity>,
    balances: Map<Long, Double>,
    currencySymbol: String,
    language: AppLanguage,
    existing: PaymentEntity?,
    preselectedWorkerId: Long?,
    onSave: (PaymentDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedWorker by remember {
        mutableStateOf(
            workers.firstOrNull { it.id == (existing?.workerId ?: preselectedWorkerId) }
                ?: workers.firstOrNull()
        )
    }
    var date by remember { mutableStateOf(existing?.paymentDate ?: DateUtils.todayIso()) }
    var amountText by remember { mutableStateOf(existing?.let { DateUtils.formatNumber(it.amount) } ?: "") }
    var method by remember { mutableStateOf(existing?.let { PaymentMethod.fromKey(it.method) } ?: PaymentMethod.CASH) }
    var category by remember { mutableStateOf(existing?.let { PaymentCategory.fromKey(it.category) } ?: PaymentCategory.ADVANCE) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    var showWorkerPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing != null) strings.editPaymentTitle else strings.recordPaymentTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = selectedWorker?.let { "${it.fullName} (${it.workerCode})" } ?: strings.selectWorker,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.worker) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showWorkerPicker = true }
                        .testTag("payment_worker_picker")
                )
                selectedWorker?.let { w ->
                    val bal = balances[w.id] ?: 0.0
                    Text(
                        text = "${strings.workerBalance}: ${DateUtils.formatCurrency(bal, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (bal > 0) StatusAbsent else StatusPresent,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                OutlinedTextField(
                    value = DateUtils.formatDateDisplay(date, language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.paymentDate) },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, null)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        error = null
                    },
                    label = { Text("${strings.amount} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )

                Text(strings.paymentCategory, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentCategory.entries.forEach { cat ->
                        val sel = category == cat
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) OrangeAccent else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    strings.categoryLabel(cat),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(strings.paymentMethod, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        val sel = method == m
                        Surface(
                            onClick = { method = m },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) NavyDeep else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    strings.methodLabel(m),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.paymentDescription) },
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
                    val amt = amountText.toDoubleOrNull()
                    when {
                        selectedWorker == null -> error = strings.selectWorker
                        amt == null || amt <= 0.0 -> error = strings.invalidAmount
                        else -> onSave(
                            PaymentDraft(
                                workerId = selectedWorker!!.id,
                                date = date,
                                amount = amt,
                                method = method,
                                category = category,
                                description = description
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
                modifier = Modifier.testTag("save_payment_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )

    if (showWorkerPicker) {
        WorkerPickerDialog(
            workers = workers,
            language = language,
            onSelected = {
                selectedWorker = it
                showWorkerPicker = false
            },
            onDismiss = { showWorkerPicker = false }
        )
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDateIso = date,
            onDateSelected = {
                date = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}
