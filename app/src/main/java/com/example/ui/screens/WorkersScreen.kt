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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.JobType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkerAvatar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusNeutralBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.viewmodel.WorkerFilter
import com.example.ui.viewmodel.WorkerListItemUi
import com.example.util.DateUtils

@Composable
fun WorkersScreen(
    workers: List<WorkerListItemUi>,
    searchQuery: String,
    activeFilter: WorkerFilter,
    language: AppLanguage,
    currencySymbol: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (WorkerFilter) -> Unit,
    onAddWorker: () -> Unit,
    onWorkerClick: (Long) -> Unit
) {
    val strings = LocalAppStrings.current

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddWorker,
                containerColor = OrangeAccent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_worker_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addWorkerTitle)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.workersTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusPill(
                        text = "${workers.size} ${strings.worker}",
                        textColor = NavyDeep,
                        bgColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchWorkersHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = strings.search) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = strings.clearKey)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeFilter == WorkerFilter.ALL,
                        onClick = { onFilterChange(WorkerFilter.ALL) },
                        label = { Text(strings.all) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyDeep,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_workers_all")
                    )
                    FilterChip(
                        selected = activeFilter == WorkerFilter.ACTIVE,
                        onClick = { onFilterChange(WorkerFilter.ACTIVE) },
                        label = { Text(strings.active) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusPresent,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_workers_active")
                    )
                    FilterChip(
                        selected = activeFilter == WorkerFilter.INACTIVE,
                        onClick = { onFilterChange(WorkerFilter.INACTIVE) },
                        label = { Text(strings.inactive) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.outline,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("filter_workers_inactive")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (workers.isEmpty()) {
                    EmptyStateView(
                        title = strings.noWorkersTitle,
                        body = strings.noWorkersBody,
                        actionLabel = strings.addWorkerAction,
                        onAction = onAddWorker
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 92.dp, top = 4.dp)
                    ) {
                        items(workers, key = { it.worker.id }) { item ->
                            val w = item.worker
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onWorkerClick(w.id) }
                                    .testTag("worker_card_${w.workerCode}"),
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
                                    WorkerAvatar(
                                        photoPath = w.photoPath,
                                        fullName = w.fullName,
                                        size = 52.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = w.fullName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            StatusPill(
                                                text = if (w.isActive) strings.active else strings.inactive,
                                                textColor = if (w.isActive) StatusPresent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                bgColor = if (w.isActive) StatusPresentBg else StatusNeutralBg
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${w.workerCode} • ${JobType.fromKey(w.jobType).label(language)}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        if (w.mobileNumber.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(top = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Phone,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = w.mobileNumber,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${DateUtils.formatCurrency(w.dailyWage, currencySymbol)}/d",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = NavyDeep,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = DateUtils.formatCurrency(item.outstandingBalance, currencySymbol),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (item.outstandingBalance > 0) StatusAbsent else StatusPresent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            text = strings.workerBalance,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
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
