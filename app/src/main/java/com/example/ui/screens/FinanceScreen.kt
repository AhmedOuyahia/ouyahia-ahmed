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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DocumentExporter
import com.example.data.model.DocumentRecord
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvoiceCalculator
import com.example.data.model.InvoiceRecord
import com.example.data.model.Organization
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedWarning
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    canCreate: Boolean,
    canExport: Boolean,
    onOpenDocumentCenter: () -> Unit
) {
    val context = LocalContext.current
    val txState by workspaceVm.transactionsState.collectAsStateWithLifecycle()
    val invState by workspaceVm.invoicesState.collectAsStateWithLifecycle()
    val transactions = (txState as? UiState.Success)?.data.orEmpty()
    val invoices = (invState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Transactions, 1=Invoices, 2=Treasury/Budgets
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var showTxDialog by remember { mutableStateOf(false) }
    var showInvoiceDialog by remember { mutableStateOf(false) }

    val currency = activeOrg.currency

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 1) showInvoiceDialog = true else showTxDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("finance_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Financial Record")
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
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("العمليات المالية") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الفواتير") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الخزينة والميزانية") })
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("بحث في المعاملات أو الفواتير") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (canExport) {
                    OutlinedButton(onClick = {
                        val headers = listOf("Type", "Title", "Category", "Amount", "Currency", "Amount_DZD", "Status")
                        val rows = transactions.map {
                            listOf(it.type, it.title, it.category, it.amount.toString(), it.currency, it.amountDzd.toString(), it.paymentStatus)
                        }
                        val file = DocumentExporter.exportXlsx(context, "${activeOrg.name}_Finance", headers, rows)
                        DocumentExporter.shareExportedFile(context, file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    }) {
                        Icon(Icons.Filled.Download, contentDescription = "Export XLSX")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (selectedTab) {
                0 -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "الكل", "INCOME" to "إيرادات", "EXPENSE" to "مصروفات", "DEBT" to "ديون", "BUDGET" to "ميزانيات")
                            .forEach { (key, lbl) ->
                                FilterChip(
                                    selected = typeFilter == key,
                                    onClick = { typeFilter = key },
                                    label = { Text(lbl) }
                                )
                            }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val filtered = transactions.filter { tx ->
                        (typeFilter == "ALL" || tx.type == typeFilter) &&
                            (searchQuery.isBlank() || tx.title.contains(searchQuery, true) || tx.category.contains(searchQuery, true))
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.AccountBalance,
                            title = "لا توجد عمليات مالية مطابقة",
                            description = "سجّل الإيرادات والمصروفات والديون مع دعم العملات المتعددة وسعر الصرف.",
                            actionLabel = if (canCreate) "تسجيل عملية جديدة" else null,
                            onAction = if (canCreate) ({ showTxDialog = true }) else null
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filtered, key = { it.id }) { tx ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.title, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${tx.category} · ${tx.accountName} · ${tx.paymentMethod}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (tx.currency != "DZD") {
                                                Text(
                                                    "${tx.amount} ${tx.currency} × ${tx.exchangeRate}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatMoney(tx.amountDzd, currency),
                                                fontWeight = FontWeight.Bold,
                                                color = when (tx.type) {
                                                    "INCOME" -> RaedSuccess
                                                    "EXPENSE", "DEBT" -> RaedError
                                                    else -> MaterialTheme.colorScheme.primary
                                                }
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            StatusBadge(tx.paymentStatus, tx.paymentStatus)
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(80.dp)) }
                        }
                    }
                }

                1 -> {
                    val filteredInv = invoices.filter {
                        searchQuery.isBlank() || it.invoiceNumber.contains(searchQuery, true) || it.partyName.contains(searchQuery, true)
                    }
                    if (filteredInv.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.Receipt,
                            title = "لا توجد فواتير مسجلة",
                            description = "أنشئ فواتير المبيعات والمشتريات والأولية مع الحساب التلقائي للخصم والضريبة.",
                            actionLabel = if (canCreate) "إنشاء فاتورة" else null,
                            onAction = if (canCreate) ({ showInvoiceDialog = true }) else null
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredInv, key = { it.id }) { inv ->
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
                                                Text("${inv.invoiceNumber} · ${inv.invoiceType}", fontWeight = FontWeight.Bold)
                                                Text(inv.partyName, style = MaterialTheme.typography.bodySmall)
                                            }
                                            StatusBadge(inv.status, inv.status)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            "الإجمالي: ${formatMoney(inv.totalAmount, inv.currency)} | المدفوع: ${formatMoney(inv.paidAmount, inv.currency)} | المتبقي: ${formatMoney(inv.remainingAmount, inv.currency)}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = {
                                                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(inv.issueDateMillis))
                                                workspaceVm.saveDocument(
                                                    activeOrg.memberUids,
                                                    DocumentRecord(
                                                        orgId = activeOrg.id,
                                                        orgName = activeOrg.name,
                                                        docType = "فاتورة ${inv.invoiceType}",
                                                        refNumber = inv.invoiceNumber,
                                                        title = "فاتورة رقم ${inv.invoiceNumber}",
                                                        bodyContent = "الطرف: ${inv.partyName}\nالرقم الضريبي: ${inv.partyTaxId}\nالبنود:\n${inv.itemsSummary}\nالمجموع الفرعي: ${inv.subtotal}\nالخصم: ${inv.discountAmount}\nالضريبة (${inv.taxRatePercent}%): ${inv.taxAmount}\nالمدفوع: ${inv.paidAmount}\nالمتبقي: ${inv.remainingAmount}",
                                                        partyName = inv.partyName,
                                                        amountDzd = inv.totalAmount,
                                                        currency = inv.currency,
                                                        status = if (inv.status == "CANCELLED") "CANCELLED" else "VALID",
                                                        issuedDateLabel = dateStr
                                                    )
                                                ) {
                                                    onOpenDocumentCenter()
                                                }
                                            }) {
                                                Icon(Icons.Filled.QrCode2, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("إصدار PDF + QR")
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(80.dp)) }
                        }
                    }
                }

                2 -> {
                    val treasuryBalance = transactions.filter { it.type == "INCOME" }.sumOf { it.amountDzd } -
                        transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
                    val budgetsTotal = transactions.filter { it.type == "BUDGET" }.sumOf { it.amountDzd }
                    val debtsTotal = transactions.filter { it.type == "DEBT" && it.paymentStatus != "PAID" }.sumOf { it.amountDzd }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "رصيد الخزينة والحسابات البنكية",
                            value = formatMoney(treasuryBalance, currency),
                            icon = Icons.Filled.AccountBalance,
                            accentColor = if (treasuryBalance >= 0) RaedSuccess else RaedError
                        )
                        KpiCard(
                            title = "الميزانيات المخصصة",
                            value = formatMoney(budgetsTotal, currency),
                            icon = Icons.Filled.Receipt
                        )
                        KpiCard(
                            title = "الديون والمستحقات المفتوحة",
                            value = formatMoney(debtsTotal, currency),
                            icon = Icons.Filled.AccountBalance,
                            accentColor = RaedWarning
                        )
                        Text(
                            text = "ملاحظة: إعدادات الضرائب وقواعد الحساب قابلة للتخصيص من إعدادات المؤسسة حسب تشريعات الدولة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showTxDialog) {
        AddTransactionDialog(
            defaultCurrency = currency,
            onDismiss = { showTxDialog = false },
            onSave = { tx ->
                workspaceVm.saveTransaction(activeOrg.memberUids, tx) { showTxDialog = false }
            }
        )
    }

    if (showInvoiceDialog) {
        AddInvoiceDialog(
            org = activeOrg,
            nextSeq = invoices.size + 1,
            onDismiss = { showInvoiceDialog = false },
            onSave = { inv ->
                workspaceVm.saveInvoice(activeOrg.memberUids, inv) { showInvoiceDialog = false }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTransactionDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (FinanceTransaction) -> Unit
) {
    var type by remember { mutableStateOf("INCOME") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("مبيعات") }
    var amountText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var rateText by remember { mutableStateOf("1.0") }
    var accountName by remember { mutableStateOf("الخزينة الرئيسية") }
    var paymentMethod by remember { mutableStateOf("BANK") }
    var paymentStatus by remember { mutableStateOf("PAID") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل عملية مالية جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INCOME" to "إيراد", "EXPENSE" to "مصروف", "DEBT" to "دين", "BUDGET" to "ميزانية").forEach { (k, l) ->
                        FilterChip(selected = type == k, onClick = { type = k }, label = { Text(l) })
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("البيان / العنوان *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("التصنيف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errorMsg = null },
                        label = { Text("المبلغ *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("tx_amount_input")
                    )
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it.uppercase() },
                        label = { Text("العملة") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                if (currency != "DZD") {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("سعر الصرف إلى DZD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = accountName,
                    onValueChange = { accountName = it },
                    label = { Text("الحساب المالي / البنك") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PAID", "PENDING", "PARTIAL").forEach { st ->
                        FilterChip(selected = paymentStatus == st, onClick = { paymentStatus = st }, label = { Text(st) })
                    }
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    val rate = rateText.toDoubleOrNull() ?: 1.0
                    if (title.isBlank()) {
                        errorMsg = "يرجى إدخال عنوان العملية"
                        return@Button
                    }
                    if (amt == null || amt <= 0.0) {
                        errorMsg = "المبلغ يجب أن يكون رقماً موجباً أكبر من الصفر"
                        return@Button
                    }
                    if (rate <= 0.0) {
                        errorMsg = "سعر الصرف غير صالح"
                        return@Button
                    }
                    onSave(
                        FinanceTransaction(
                            type = type,
                            title = title.trim(),
                            category = category.trim(),
                            amount = amt,
                            currency = currency.trim().ifBlank { "DZD" },
                            exchangeRate = rate,
                            amountDzd = amt * rate,
                            accountName = accountName.trim(),
                            paymentMethod = paymentMethod,
                            paymentStatus = paymentStatus
                        )
                    )
                },
                modifier = Modifier.testTag("tx_save_button")
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddInvoiceDialog(
    org: Organization,
    nextSeq: Int,
    onDismiss: () -> Unit,
    onSave: (InvoiceRecord) -> Unit
) {
    var invoiceType by remember { mutableStateOf("SALES") }
    var invoiceNumber by remember { mutableStateOf("${org.invoicePrefix}-2026-%03d".format(nextSeq)) }
    var partyName by remember { mutableStateOf("") }
    var partyTaxId by remember { mutableStateOf("") }
    var itemsSummary by remember { mutableStateOf("") }
    var subtotalText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }
    var taxRateText by remember { mutableStateOf(org.taxRatePercent.toString()) }
    var paidText by remember { mutableStateOf("0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val sub = subtotalText.toDoubleOrNull() ?: 0.0
    val disc = discountText.toDoubleOrNull() ?: 0.0
    val tax = taxRateText.toDoubleOrNull() ?: org.taxRatePercent
    val paid = paidText.toDoubleOrNull() ?: 0.0

    val previewCalc = remember(sub, disc, tax, paid) {
        runCatching { InvoiceCalculator.calculate(sub, disc, tax, paid) }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء فاتورة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SALES", "PURCHASE", "PROFORMA", "CREDIT_NOTE", "DEBIT_NOTE").forEach { t ->
                        FilterChip(selected = invoiceType == t, onClick = { invoiceType = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(
                    value = invoiceNumber,
                    onValueChange = { invoiceNumber = it },
                    label = { Text("رقم الفاتورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partyName,
                    onValueChange = { partyName = it; errorMsg = null },
                    label = { Text("العميل / المورد *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = itemsSummary,
                    onValueChange = { itemsSummary = it },
                    label = { Text("تفاصيل المنتجات أو الخدمات") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subtotalText,
                        onValueChange = { subtotalText = it; errorMsg = null },
                        label = { Text("المجموع الفرعي *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("الخصم") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = taxRateText,
                        onValueChange = { taxRateText = it },
                        label = { Text("الضريبة %") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("المبلغ المدفوع") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (previewCalc != null) {
                    Text(
                        text = "الضريبة: ${formatMoney(previewCalc.taxAmount, org.currency)} | الإجمالي: ${formatMoney(previewCalc.totalAmount, org.currency)} | المتبقي: ${formatMoney(previewCalc.remainingAmount, org.currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (partyName.isBlank()) {
                    errorMsg = "يرجى تحديد اسم الطرف"
                    return@Button
                }
                if (sub <= 0.0 || disc > sub || disc < 0.0 || paid < 0.0) {
                    errorMsg = "تحقق من المبالغ والخصم (لا يسمح بقيم سالبة أو خصم أكبر من الإجمالي)"
                    return@Button
                }
                val calc = InvoiceCalculator.calculate(sub, disc, tax, paid)
                onSave(
                    InvoiceRecord(
                        invoiceNumber = invoiceNumber.trim(),
                        invoiceType = invoiceType,
                        partyName = partyName.trim(),
                        partyTaxId = partyTaxId.trim(),
                        currency = org.currency,
                        subtotal = calc.subtotal,
                        discountAmount = calc.discountAmount,
                        taxRatePercent = tax,
                        taxAmount = calc.taxAmount,
                        totalAmount = calc.totalAmount,
                        paidAmount = calc.paidAmount,
                        remainingAmount = calc.remainingAmount,
                        status = calc.computedStatus,
                        itemsSummary = itemsSummary.ifBlank { "خدمات / منتجات" }
                    )
                )
            }) { Text("حفظ الفاتورة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
