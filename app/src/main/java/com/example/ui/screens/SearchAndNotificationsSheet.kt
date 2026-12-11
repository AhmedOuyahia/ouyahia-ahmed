package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppModule
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RaedDestination
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel

private data class SearchHit(
    val title: String,
    val subtitle: String,
    val badge: String,
    val destination: RaedDestination
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalSearchSheet(
    workspaceVm: WorkspaceViewModel,
    canAccessModule: (AppModule) -> Boolean,
    onNavigate: (RaedDestination) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val invState by workspaceVm.invoicesState.collectAsStateWithLifecycle()
    val custState by workspaceVm.customersState.collectAsStateWithLifecycle()
    val supState by workspaceVm.suppliersState.collectAsStateWithLifecycle()
    val prodState by workspaceVm.productsState.collectAsStateWithLifecycle()
    val memState by workspaceVm.membersState.collectAsStateWithLifecycle()
    val projState by workspaceVm.projectsState.collectAsStateWithLifecycle()
    val taskState by workspaceVm.tasksState.collectAsStateWithLifecycle()
    val docState by workspaceVm.documentsState.collectAsStateWithLifecycle()

    val hits = remember(query, invState, custState, supState, prodState, memState, projState, taskState, docState) {
        val q = query.trim()
        if (q.isBlank()) emptyList()
        else buildList {
            if (canAccessModule(AppModule.FINANCE)) {
                (invState as? UiState.Success)?.data.orEmpty()
                    .filter { it.invoiceNumber.contains(q, true) || it.partyName.contains(q, true) }
                    .forEach { add(SearchHit(it.invoiceNumber, it.partyName, "فاتورة", RaedDestination.FINANCE)) }
            }
            if (canAccessModule(AppModule.CRM)) {
                (custState as? UiState.Success)?.data.orEmpty()
                    .filter { it.name.contains(q, true) || (it.city ?: "").contains(q, true) }
                    .forEach { add(SearchHit(it.name, it.pipelineStage, "عميل", RaedDestination.CRM)) }
            }
            if (canAccessModule(AppModule.PROCUREMENT)) {
                (supState as? UiState.Success)?.data.orEmpty()
                    .filter { it.name.contains(q, true) }
                    .forEach { add(SearchHit(it.name, it.poStatus, "مورد", RaedDestination.PROCUREMENT)) }
            }
            if (canAccessModule(AppModule.INVENTORY)) {
                (prodState as? UiState.Success)?.data.orEmpty()
                    .filter { it.name.contains(q, true) || it.sku.contains(q, true) }
                    .forEach { add(SearchHit(it.name, "SKU: ${it.sku} (${it.stockQuantity})", "منتج", RaedDestination.INVENTORY)) }
            }
            if (canAccessModule(AppModule.HR)) {
                (memState as? UiState.Success)?.data.orEmpty()
                    .filter { it.displayName.contains(q, true) || it.department.contains(q, true) }
                    .forEach { add(SearchHit(it.displayName, it.department, "موظف", RaedDestination.HR)) }
            }
            if (canAccessModule(AppModule.PROJECTS)) {
                (projState as? UiState.Success)?.data.orEmpty()
                    .filter { it.name.contains(q, true) }
                    .forEach { add(SearchHit(it.name, it.status, "مشروع", RaedDestination.PROJECTS)) }
                (taskState as? UiState.Success)?.data.orEmpty()
                    .filter { it.title.contains(q, true) }
                    .forEach { add(SearchHit(it.title, it.status, "مهمة", RaedDestination.PROJECTS)) }
            }
            if (canAccessModule(AppModule.DOCUMENTS)) {
                (docState as? UiState.Success)?.data.orEmpty()
                    .filter { it.title.contains(q, true) || it.refNumber.contains(q, true) }
                    .forEach { add(SearchHit(it.title, it.refNumber, "وثيقة", RaedDestination.DOCUMENTS)) }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("البحث الشامل في المؤسسة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("ابحث عن فاتورة، عميل، مورد، منتج، موظف، مشروع، وثيقة...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("universal_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (query.isNotBlank() && hits.isEmpty()) {
                Text("لا توجد نتائج مطابقة لـ \"$query\" ضمن صلاحياتك.", style = MaterialTheme.typography.bodySmall)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(hits) { hit ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onNavigate(hit.destination)
                                onDismiss()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hit.title, fontWeight = FontWeight.Bold)
                                    Text(hit.subtitle, style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(hit.badge, "INFO")
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationsSheet(
    workspaceVm: WorkspaceViewModel,
    onNavigate: (RaedDestination) -> Unit,
    onDismiss: () -> Unit
) {
    val notifState by workspaceVm.notificationsState.collectAsStateWithLifecycle()
    val notifications = (notifState as? UiState.Success)?.data.orEmpty()
    var filterCat by remember { mutableStateOf("ALL") }

    val filtered = notifications.filter { filterCat == "ALL" || it.category == filterCat }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مركز الإشعارات والتنبيهات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (notifications.any { !it.readFlag }) {
                    TextButton(onClick = { workspaceVm.markAllNotificationsRead() }) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null)
                        Text("تعليم الكل كمقروء")
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "الكل", "INVOICE" to "فواتير", "INVENTORY" to "مخزون", "TASK" to "مهام", "SYSTEM" to "نظام").forEach { (c, lbl) ->
                    FilterChip(selected = filterCat == c, onClick = { filterCat = c }, label = { Text(lbl) })
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Notifications,
                    title = "لا توجد إشعارات",
                    description = "ستصلك هنا التنبيهات الفورية عند انخفاض المخزون أو استحقاق الفواتير أو إسناد المهام."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { n ->
                        val targetDest = RaedDestination.entries.firstOrNull { it.name == n.targetModule } ?: RaedDestination.DASHBOARD
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (n.readFlag) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().clickable {
                                workspaceVm.markNotificationRead(n.id)
                                onNavigate(targetDest)
                                onDismiss()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, fontWeight = FontWeight.Bold)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { workspaceVm.deleteNotification(n.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Notification", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}
