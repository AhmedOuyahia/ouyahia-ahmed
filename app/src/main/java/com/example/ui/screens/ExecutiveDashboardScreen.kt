package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalAppStrings
import com.example.data.model.DashboardTimeframe
import com.example.data.model.Organization
import com.example.data.model.PlatformConfig
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HorizontalBreakdownCard
import com.example.ui.components.InteractiveRevenueExpenseChart
import com.example.ui.components.KpiCard
import com.example.ui.components.ProfitTrendChart
import com.example.ui.components.RaedAiMascot
import com.example.ui.components.RaedDestination
import com.example.ui.components.RaedLogoImage
import com.example.ui.components.formatMoney
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedPurplePrimary
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedWarning
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExecutiveDashboardScreen(
    activeOrg: Organization,
    platformConfig: PlatformConfig,
    workspaceVm: WorkspaceViewModel,
    onNavigate: (RaedDestination) -> Unit
) {
    val strings = LocalAppStrings.current
    val metrics by workspaceVm.dashboardMetrics.collectAsStateWithLifecycle()
    val timeframe by workspaceVm.timeframe.collectAsStateWithLifecycle()
    val txState by workspaceVm.transactionsState.collectAsStateWithLifecycle()
    val custState by workspaceVm.customersState.collectAsStateWithLifecycle()
    val prodState by workspaceVm.productsState.collectAsStateWithLifecycle()

    val transactions = (txState as? UiState.Success)?.data.orEmpty()
    val customers = (custState as? UiState.Success)?.data.orEmpty()
    val products = (prodState as? UiState.Success)?.data.orEmpty()
    val currency = activeOrg.currency

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (platformConfig.announcementActive && platformConfig.announcementText.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = platformConfig.announcementText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Clean Header Card with Official RAED Logo & Quick AI Launch
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    RaedLogoImage(height = 30.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${activeOrg.name} · ${activeOrg.city}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activeOrg.planTier} · ${activeOrg.currency} · ضريبة ${activeOrg.taxRatePercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { onNavigate(RaedDestination.RAED_AI) }) {
                    RaedAiMascot(size = 24.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.raedAi)
                }
            }
        }

        // Timeframe Filter Chips
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val labels = mapOf(
                DashboardTimeframe.TODAY to strings.today,
                DashboardTimeframe.WEEK to strings.week,
                DashboardTimeframe.MONTH to strings.month,
                DashboardTimeframe.QUARTER to strings.quarter,
                DashboardTimeframe.YEAR to strings.year,
                DashboardTimeframe.ALL to "الكل / All"
            )
            DashboardTimeframe.entries.forEach { tf ->
                FilterChip(
                    selected = tf == timeframe,
                    onClick = { workspaceVm.setTimeframe(tf) },
                    label = { Text(labels[tf] ?: tf.name) }
                )
            }
        }

        if (!metrics.hasAnyData && metrics.employeesCount <= 1 && metrics.suppliersCount == 0) {
            EmptyStateCard(
                icon = Icons.Filled.TrendingUp,
                title = strings.noDataYet,
                description = strings.startGuideTip,
                actionLabel = "تسجيل أول عملية مالية",
                onAction = { onNavigate(RaedDestination.FINANCE) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onNavigate(RaedDestination.CRM) },
                    modifier = Modifier.weight(1f)
                ) { Text("إضافة عميل") }
                OutlinedButton(
                    onClick = { onNavigate(RaedDestination.INVENTORY) },
                    modifier = Modifier.weight(1f)
                ) { Text("إضافة منتج") }
                OutlinedButton(
                    onClick = { onNavigate(RaedDestination.DOCUMENTS) },
                    modifier = Modifier.weight(1f)
                ) { Text("إصدار وثيقة") }
            }
        }

        // Primary Financial KPIs (2-column responsive flow)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = strings.totalRevenue,
                value = formatMoney(metrics.totalRevenueDzd, currency),
                icon = Icons.Filled.TrendingUp,
                accentColor = RaedSuccess,
                onClick = { onNavigate(RaedDestination.FINANCE) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.totalExpenses,
                value = formatMoney(metrics.totalExpenseDzd, currency),
                icon = Icons.Filled.MoneyOff,
                accentColor = RaedWarning,
                onClick = { onNavigate(RaedDestination.FINANCE) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = strings.netProfit,
                value = formatMoney(metrics.netProfitDzd, currency),
                icon = Icons.Filled.AttachMoney,
                accentColor = if (metrics.netProfitDzd >= 0) RaedPurplePrimary else RaedError,
                onClick = { onNavigate(RaedDestination.REPORTS) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.cashflow,
                value = formatMoney(metrics.cashflowDzd, currency),
                icon = Icons.Filled.AccountBalanceWallet,
                accentColor = RaedPurplePrimary,
                onClick = { onNavigate(RaedDestination.FINANCE) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = strings.totalSales,
                value = formatMoney(metrics.totalSalesDzd, currency),
                icon = Icons.Filled.ReceiptLong,
                accentColor = RaedSuccess,
                onClick = { onNavigate(RaedDestination.CRM) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.dueInvoices,
                value = "${metrics.dueInvoicesCount}",
                subtitle = formatMoney(metrics.dueInvoicesAmountDzd, currency),
                icon = Icons.Filled.Description,
                accentColor = if (metrics.dueInvoicesCount > 0) RaedError else RaedSuccess,
                onClick = { onNavigate(RaedDestination.FINANCE) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = strings.debts,
                value = formatMoney(metrics.debtsDzd, currency),
                icon = Icons.Filled.MoneyOff,
                accentColor = RaedError,
                onClick = { onNavigate(RaedDestination.FINANCE) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.pendingOrders,
                value = "${metrics.pendingOrdersCount}",
                icon = Icons.Filled.PendingActions,
                accentColor = RaedWarning,
                onClick = { onNavigate(RaedDestination.PROCUREMENT) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = strings.customersCount,
                value = "${metrics.customersCount}",
                icon = Icons.Filled.Group,
                onClick = { onNavigate(RaedDestination.CRM) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.suppliersCount,
                value = "${metrics.suppliersCount}",
                icon = Icons.Filled.LocalShipping,
                onClick = { onNavigate(RaedDestination.PROCUREMENT) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.employeesCount,
                value = "${metrics.employeesCount}",
                icon = Icons.Filled.Badge,
                onClick = { onNavigate(RaedDestination.HR) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = strings.completedTasks,
                value = "${metrics.completedTasksCount}",
                icon = Icons.Filled.CheckCircle,
                accentColor = RaedSuccess,
                onClick = { onNavigate(RaedDestination.PROJECTS) },
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = strings.overdueTasks,
                value = "${metrics.overdueTasksCount}",
                icon = Icons.Filled.AssignmentLate,
                accentColor = if (metrics.overdueTasksCount > 0) RaedError else RaedSuccess,
                onClick = { onNavigate(RaedDestination.PROJECTS) },
                modifier = Modifier.weight(1f)
            )
        }

        // Interactive Charts computed from REAL Firestore transactions
        val dateFmt = SimpleDateFormat("dd/MM", Locale.getDefault())
        val groupedByDay = transactions
            .groupBy { dateFmt.format(Date(it.dateMillis)) }
            .entries
            .toList()
            .takeLast(6)
        val barPoints = groupedByDay.map { (day, list) ->
            ChartBarPoint(
                label = day,
                primaryValue = list.filter { it.type == "INCOME" }.sumOf { it.amountDzd },
                secondaryValue = list.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
            )
        }
        InteractiveRevenueExpenseChart(
            title = "تطور الإيرادات والمصروفات",
            points = barPoints,
            currency = currency,
            primaryLabel = "الإيرادات",
            secondaryLabel = "المصروفات"
        )

        val profitSeries = groupedByDay.map { (day, list) ->
            val inc = list.filter { it.type == "INCOME" }.sumOf { it.amountDzd }
            val exp = list.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
            day to (inc - exp)
        }
        ProfitTrendChart(
            title = "منحنى صافي الربح الفعلي",
            values = profitSeries,
            currency = currency
        )

        val categoryBreakdown = transactions
            .groupBy { it.category.ifBlank { "عام" } }
            .map { (cat, list) -> cat to list.sumOf { it.amountDzd } }
            .sortedByDescending { it.second }
            .take(5)
        HorizontalBreakdownCard(
            title = "توزيع العمليات حسب التصنيف",
            items = categoryBreakdown,
            currency = currency
        )

        val pipelineBreakdown = customers
            .groupBy { it.pipelineStage }
            .map { (stage, list) -> stage to list.sumOf { it.dealValueDzd } }
            .sortedByDescending { it.second }
        HorizontalBreakdownCard(
            title = "قيمة الصفقات حسب مراحل CRM",
            items = pipelineBreakdown,
            currency = currency
        )

        val stockBreakdown = products
            .sortedByDescending { it.stockQuantity }
            .take(5)
            .map { it.name to it.stockQuantity.toDouble() }
        HorizontalBreakdownCard(
            title = "مستويات المخزون للمنتجات الرئيسية",
            items = stockBreakdown
        )
    }
}
