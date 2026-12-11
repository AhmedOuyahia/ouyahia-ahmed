package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.data.model.CustomerRecord
import com.example.data.model.Organization
import com.example.data.model.SupplierRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.RaedSuccess
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrmScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    canCreate: Boolean,
    canEdit: Boolean
) {
    val custState by workspaceVm.customersState.collectAsStateWithLifecycle()
    val customers = (custState as? UiState.Success)?.data.orEmpty()
    var search by remember { mutableStateOf("") }
    var stageFilter by remember { mutableStateOf("ALL") }
    var editingCustomer by remember { mutableStateOf<CustomerRecord?>(null) }

    val stages = listOf("LEAD", "CONTACTED", "NEGOTIATION", "PROPOSAL", "WON", "LOST")
    val wonCount = customers.count { it.pipelineStage == "WON" }
    val conversion = if (customers.isNotEmpty()) (wonCount * 100.0 / customers.size) else 0.0

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = { editingCustomer = CustomerRecord() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("crm_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Customer")
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "إجمالي قيمة العملاء",
                    value = formatMoney(customers.sumOf { it.dealValueDzd + it.totalSalesDzd }, activeOrg.currency),
                    icon = Icons.Filled.Group,
                    accentColor = RaedSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "معدل التحويل",
                    value = "${"%.1f".format(conversion)}%",
                    subtitle = "$wonCount / ${customers.size} صفقة ناجحة",
                    icon = Icons.Filled.Group,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("بحث في العملاء") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = stageFilter == "ALL", onClick = { stageFilter = "ALL" }, label = { Text("الكل") })
                stages.forEach { st ->
                    FilterChip(selected = stageFilter == st, onClick = { stageFilter = st }, label = { Text(st) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            val filtered = customers.filter {
                (stageFilter == "ALL" || it.pipelineStage == stageFilter) &&
                    (search.isBlank() || it.name.contains(search, true) || (it.city ?: "").contains(search, true))
            }
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Group,
                    title = "لا يوجد عملاء مسجلون",
                    description = "أضف عملاءك المحتملين والحاليين وتتبع مراحل المبيعات حتى إغلاق الصفقة.",
                    actionLabel = if (canCreate) "إضافة عميل" else null,
                    onAction = if (canCreate) ({ editingCustomer = CustomerRecord() }) else null
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { c ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${c.customerType} · ${c.city ?: "-"} · ${c.phone ?: "-"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(c.pipelineStage, c.pipelineStage)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "قيمة الصفقة: ${formatMoney(c.dealValueDzd, activeOrg.currency)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (canEdit) {
                                        TextButton(onClick = { editingCustomer = c }) {
                                            Text("تعديل")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    editingCustomer?.let { target ->
        CustomerEditDialog(
            initial = target,
            onDismiss = { editingCustomer = null },
            onSave = { updated ->
                workspaceVm.saveCustomer(activeOrg.memberUids, updated) { editingCustomer = null }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerEditDialog(
    initial: CustomerRecord,
    onDismiss: () -> Unit,
    onSave: (CustomerRecord) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.customerType) }
    var stage by remember { mutableStateOf(initial.pipelineStage) }
    var dealText by remember { mutableStateOf(initial.dealValueDzd.toString()) }
    var phone by remember { mutableStateOf(initial.phone ?: "") }
    var email by remember { mutableStateOf(initial.email ?: "") }
    var city by remember { mutableStateOf(initial.city ?: "") }
    var notes by remember { mutableStateOf(initial.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "إضافة عميل جديد" else "تعديل بيانات العميل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("اسم العميل *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INDIVIDUAL", "COMPANY", "ENTERPRISE").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LEAD", "CONTACTED", "NEGOTIATION", "PROPOSAL", "WON", "LOST").forEach { s ->
                        FilterChip(selected = stage == s, onClick = { stage = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(value = dealText, onValueChange = { dealText = it }, label = { Text("قيمة الصفقة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("الهاتف") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات التواصل") }, modifier = Modifier.fillMaxWidth())
                if (!error.isNullOrBlank()) Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) { error = "اسم العميل مطلوب"; return@Button }
                onSave(
                    initial.copy(
                        name = name.trim(),
                        customerType = type,
                        pipelineStage = stage,
                        dealValueDzd = dealText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        phone = phone.trim().ifBlank { null },
                        email = email.trim().ifBlank { null },
                        city = city.trim().ifBlank { null },
                        notes = notes.trim().ifBlank { null }
                    )
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProcurementScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    canCreate: Boolean,
    canApprove: Boolean
) {
    val supState by workspaceVm.suppliersState.collectAsStateWithLifecycle()
    val suppliers = (supState as? UiState.Success)?.data.orEmpty()
    var search by remember { mutableStateOf("") }
    var editingSupplier by remember { mutableStateOf<SupplierRecord?>(null) }
    val poCycle = listOf("REQUEST", "APPROVED", "ORDERED", "RECEIVED", "INVOICED", "PAID")

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = { editingSupplier = SupplierRecord() },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Supplier")
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("بحث عن مورد أو أمر شراء") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            val filtered = suppliers.filter {
                search.isBlank() || it.name.contains(search, true) || it.category.contains(search, true)
            }
            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.LocalShipping,
                    title = "لا يوجد موردون مسجلون",
                    description = "سجّل الموردين وتابع دورة الشراء الكاملة من الطلب حتى الدفع.",
                    actionLabel = if (canCreate) "إضافة مورد / طلب شراء" else null,
                    onAction = if (canCreate) ({ editingSupplier = SupplierRecord() }) else null
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { s ->
                        val currentStepIdx = poCycle.indexOf(s.poStatus).coerceAtLeast(0)
                        val nextStep = poCycle.getOrNull(currentStepIdx + 1)
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${s.name} (★ ${s.rating}/5)", fontWeight = FontWeight.Bold)
                                        Text("${s.category} · ${s.city ?: "-"}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadge(s.poStatus, if (s.poStatus == "PAID") "SUCCESS" else "WARNING")
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "إجمالي المشتريات: ${formatMoney(s.totalSpendDzd, activeOrg.currency)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    if (nextStep != null && canApprove) {
                                        OutlinedButton(onClick = {
                                            workspaceVm.saveSupplier(activeOrg.memberUids, s.copy(poStatus = nextStep))
                                        }) {
                                            Text("ترقية إلى $nextStep")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    editingSupplier?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        var category by remember { mutableStateOf(target.category.ifBlank { "تجهيزات ومواد" }) }
        var spendText by remember { mutableStateOf(target.totalSpendDzd.toString()) }
        var city by remember { mutableStateOf(target.city ?: "") }
        var ratingText by remember { mutableStateOf(target.rating.toString()) }
        AlertDialog(
            onDismissRequest = { editingSupplier = null },
            title = { Text("بيانات المورد وطلب الشراء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المورد *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = spendText, onValueChange = { spendText = it }, label = { Text("قيمة التعامل") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ratingText, onValueChange = { ratingText = it }, label = { Text("التقييم (1-5)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    workspaceVm.saveSupplier(
                        activeOrg.memberUids,
                        target.copy(
                            name = name.trim(),
                            category = category.trim(),
                            totalSpendDzd = spendText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            city = city.trim().ifBlank { null },
                            rating = ratingText.toIntOrNull()?.coerceIn(1, 5) ?: 5
                        )
                    ) { editingSupplier = null }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingSupplier = null }) { Text("إلغاء") } }
        )
    }
}
