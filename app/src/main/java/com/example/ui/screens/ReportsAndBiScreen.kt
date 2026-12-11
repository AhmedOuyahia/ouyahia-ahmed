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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.Organization
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.HorizontalBreakdownCard
import com.example.ui.components.InteractiveRevenueExpenseChart
import com.example.ui.components.KpiCard
import com.example.ui.components.RaedLogoImage
import com.example.ui.components.formatMoney
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedSuccess
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsAndBiScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    canExport: Boolean
) {
    val context = LocalContext.current
    val metrics by workspaceVm.dashboardMetrics.collectAsStateWithLifecycle()
    val txState by workspaceVm.transactionsState.collectAsStateWithLifecycle()
    val invState by workspaceVm.invoicesState.collectAsStateWithLifecycle()
    val custState by workspaceVm.customersState.collectAsStateWithLifecycle()
    val supState by workspaceVm.suppliersState.collectAsStateWithLifecycle()
    val prodState by workspaceVm.productsState.collectAsStateWithLifecycle()
    val memState by workspaceVm.membersState.collectAsStateWithLifecycle()
    val projState by workspaceVm.projectsState.collectAsStateWithLifecycle()
    val taskState by workspaceVm.tasksState.collectAsStateWithLifecycle()

    val txs = (txState as? UiState.Success)?.data.orEmpty()
    val invs = (invState as? UiState.Success)?.data.orEmpty()
    val custs = (custState as? UiState.Success)?.data.orEmpty()
    val sups = (supState as? UiState.Success)?.data.orEmpty()
    val prods = (prodState as? UiState.Success)?.data.orEmpty()
    val mems = (memState as? UiState.Success)?.data.orEmpty()
    val projs = (projState as? UiState.Success)?.data.orEmpty()
    val tasks = (taskState as? UiState.Success)?.data.orEmpty()

    var activeCategory by remember { mutableStateOf("FINANCIAL") }
    var lastExported by remember { mutableStateOf<Pair<File, String>?>(null) }

    val categories = listOf(
        "FINANCIAL" to "مالي",
        "SALES" to "مبيعات وعملاء",
        "PROCUREMENT" to "مشتريات وموردون",
        "INVENTORY" to "مخزون",
        "HR" to "موارد بشرية",
        "PROJECTS" to "مشاريع ومهام"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("مركز التقارير والتحليلات BI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("حسابات حية مبنية 100% على السجلات الفعلية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RaedLogoImage(height = 28.dp)
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { (code, label) ->
                    FilterChip(
                        selected = activeCategory == code,
                        onClick = { activeCategory = code },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            when (activeCategory) {
                "FINANCIAL" -> {
                    val catExpenses = txs.filter { it.type == "EXPENSE" }
                        .groupBy { it.category.ifBlank { "أخرى" } }
                        .map { it.key to it.value.sumOf { tx -> tx.amountDzd } }
                        .sortedByDescending { it.second }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("الإيرادات", formatMoney(metrics.totalRevenueDzd, activeOrg.currency), icon = Icons.Filled.Analytics, accentColor = RaedSuccess, modifier = Modifier.weight(1f))
                            KpiCard("المصروفات", formatMoney(metrics.totalExpenseDzd, activeOrg.currency), icon = Icons.Filled.Analytics, accentColor = RaedError, modifier = Modifier.weight(1f))
                        }
                        InteractiveRevenueExpenseChart(
                            title = "توازن الإيرادات والمصروفات",
                            points = listOf(
                                ChartBarPoint("الفترة الحالية", metrics.totalRevenueDzd, metrics.totalExpenseDzd),
                                ChartBarPoint("المستحقات والديون", metrics.dueInvoicesAmountDzd, metrics.debtsDzd)
                            ),
                            currency = activeOrg.currency,
                            primaryLabel = "تدفق وارد",
                            secondaryLabel = "التزامات"
                        )
                        HorizontalBreakdownCard("توزيع المصروفات حسب الفئة", catExpenses, activeOrg.currency)
                        FormulaTransparencyCard("صافي الربح = إجمالي الإيرادات المحصلة (عمليات + مدفوعات فواتير المبيعات) - إجمالي المصروفات وفواتير الشراء.")
                    }
                }

                "SALES" -> {
                    val byStage = custs.groupBy { it.pipelineStage }.map { it.key to it.value.sumOf { c -> c.dealValueDzd } }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("إجمالي المبيعات", formatMoney(metrics.totalSalesDzd, activeOrg.currency), icon = Icons.Filled.Analytics, modifier = Modifier.weight(1f))
                            KpiCard("الفواتير المستحقة", formatMoney(metrics.dueInvoicesAmountDzd, activeOrg.currency), subtitle = "${metrics.dueInvoicesCount} فاتورة", icon = Icons.Filled.Analytics, modifier = Modifier.weight(1f))
                        }
                        HorizontalBreakdownCard("قيمة الفرص حسب مراحل CRM", byStage, activeOrg.currency)
                        FormulaTransparencyCard("قيمة المبيعات = مجموع إجماليات فواتير المبيعات غير الملغاة + مبيعات العملاء المتراكمة.")
                    }
                }

                "PROCUREMENT" -> {
                    val bySup = sups.sortedByDescending { it.totalSpendDzd }.take(6).map { it.name to it.totalSpendDzd }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("إجمالي الإنفاق مع الموردين", formatMoney(sups.sumOf { it.totalSpendDzd }, activeOrg.currency), subtitle = "${sups.size} مورد · ${metrics.pendingOrdersCount} طلب جاري", icon = Icons.Filled.Analytics)
                        HorizontalBreakdownCard("أعلى الموردين تعاملاً", bySup, activeOrg.currency)
                        FormulaTransparencyCard("معدل تقييم الموردين الحالي: ${if (sups.isNotEmpty()) "%.1f".format(sups.map { it.rating }.average()) else "0.0"} / 5")
                    }
                }

                "INVENTORY" -> {
                    val retailVal = prods.sumOf { it.unitPriceDzd * it.stockQuantity }
                    val costVal = prods.sumOf { it.costPriceDzd * it.stockQuantity }
                    val topStock = prods.sortedByDescending { it.unitPriceDzd * it.stockQuantity }.take(6).map { it.name to (it.unitPriceDzd * it.stockQuantity) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("قيمة المخزون (تكلفة)", formatMoney(costVal, activeOrg.currency), icon = Icons.Filled.Analytics, modifier = Modifier.weight(1f))
                            KpiCard("الربح المحتمل للمخزون", formatMoney(retailVal - costVal, activeOrg.currency), icon = Icons.Filled.Analytics, accentColor = RaedSuccess, modifier = Modifier.weight(1f))
                        }
                        HorizontalBreakdownCard("أعلى المنتجات قيمة في المخزون", topStock, activeOrg.currency)
                        FormulaTransparencyCard("تقييم المخزون = مجموع (كمية المخزون × سعر التكلفة) ومقارنته بسعر البيع الصافي.")
                    }
                }

                "HR" -> {
                    val byDept = mems.groupBy { it.department }.map { it.key to it.value.size.toDouble() }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("إجمالي الموظفين", mems.size.toString(), subtitle = "متوسط الرواتب: ${formatMoney(if (mems.isNotEmpty()) mems.sumOf { it.salaryDzd } / mems.size else 0.0, activeOrg.currency)}", icon = Icons.Filled.Analytics)
                        HorizontalBreakdownCard("توزيع الموظفين حسب الأقسام", byDept)
                    }
                }

                else -> {
                    val byStatus = tasks.groupBy { it.status }.map { it.key to it.value.size.toDouble() }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("المشاريع (${projs.size})", "${metrics.completedTasksCount} مهمة مكتملة", subtitle = "${metrics.overdueTasksCount} مهام متأخرة", icon = Icons.Filled.Analytics)
                        HorizontalBreakdownCard("توزيع المهام حسب الحالة", byStatus)
                    }
                }
            }
        }

        if (canExport) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تصدير التقرير التنفيذي المعتمد", fontWeight = FontWeight.Bold)
                        val headers = listOf("المؤشر", "القيمة", "التفاصيل")
                        val rows = listOf(
                            listOf("إجمالي الإيرادات", metrics.totalRevenueDzd.toString(), activeOrg.currency),
                            listOf("إجمالي المصروفات", metrics.totalExpenseDzd.toString(), activeOrg.currency),
                            listOf("صافي الربح", metrics.netProfitDzd.toString(), activeOrg.currency),
                            listOf("إجمالي المبيعات", metrics.totalSalesDzd.toString(), activeOrg.currency),
                            listOf("الفواتير المستحقة", metrics.dueInvoicesAmountDzd.toString(), "${metrics.dueInvoicesCount} فاتورة"),
                            listOf("العملاء", metrics.customersCount.toString(), "نشط"),
                            listOf("الموظفون", metrics.employeesCount.toString(), "مسجل"),
                            listOf("المهام المكتملة", metrics.completedTasksCount.toString(), "متأخرة: ${metrics.overdueTasksCount}")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val reportDoc = DocumentRecord(
                                        orgName = activeOrg.name,
                                        docType = "BI_REPORT",
                                        refNumber = "BI-${System.currentTimeMillis() % 100000}",
                                        title = "تقرير الذكاء المؤسسي — $activeCategory",
                                        partyName = activeOrg.name,
                                        amountDzd = metrics.netProfitDzd,
                                        currency = activeOrg.currency,
                                        status = "VALID",
                                        verificationToken = "BI-${activeOrg.id.take(6).uppercase()}-${System.currentTimeMillis() % 9999}",
                                        issuedDateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                                        bodyContent = rows.joinToString("\n") { "${it[0]}: ${it[1]} ${it[2]}" }
                                    )
                                    val f = DocumentExporter.exportPdf(context, reportDoc, activeOrg)
                                    lastExported = f to "application/pdf"
                                },
                                modifier = Modifier.testTag("bi_export_pdf_btn")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val f = DocumentExporter.exportXlsx(context, "RAED_BI_$activeCategory", headers, rows)
                                    lastExported = f to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                },
                                modifier = Modifier.testTag("bi_export_xlsx_btn")
                            ) { Text("Excel XLSX") }
                            OutlinedButton(
                                onClick = {
                                    val f = DocumentExporter.exportCsv(context, "RAED_BI_$activeCategory", headers, rows)
                                    lastExported = f to "text/csv"
                                },
                                modifier = Modifier.testTag("bi_export_csv_btn")
                            ) { Text("CSV") }
                        }
                        lastExported?.let { (file, mime) ->
                            Button(
                                onClick = { DocumentExporter.shareExportedFile(context, file, mime) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة ${file.name}")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun FormulaTransparencyCard(explanation: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Info, contentDescription = "Calculation Explanation", tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
