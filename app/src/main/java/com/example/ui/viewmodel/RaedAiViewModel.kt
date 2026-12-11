package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CustomerRecord
import com.example.data.model.InvoiceRecord
import com.example.data.model.Organization
import com.example.data.model.ProductRecord
import com.example.data.model.ProjectRecord
import com.example.data.model.TaskRecord
import com.example.data.repository.RaedAiRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class RaedAiViewModel(
    private val aiRepo: RaedAiRepository = RaedAiRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val sdkHistory = mutableListOf<Content>()

    fun askQuestion(
        userPrompt: String,
        org: Organization?,
        metrics: DashboardMetrics,
        invoices: List<InvoiceRecord>,
        customers: List<CustomerRecord>,
        products: List<ProductRecord>,
        projects: List<ProjectRecord>,
        tasks: List<TaskRecord>
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return

        val userMsg = AiChatMessage("u_${System.currentTimeMillis()}", true, trimmed)
        _messages.value = _messages.value + userMsg
        _uiState.value = AiUiState.Loading

        val contextBlock = buildGroundedContext(org, metrics, invoices, customers, products, projects, tasks)
        val groundedPrompt = """
            [سياق المؤسسة الحقيقي من قاعدة بيانات RAED - لا تخترع أرقاماً خارج هذا السياق]
            $contextBlock

            [سؤال المستخدم]
            $trimmed
        """.trimIndent()

        viewModelScope.launch {
            try {
                val reply = aiRepo.streamChatTurn(
                    history = sdkHistory.toList(),
                    groundedUserPrompt = groundedPrompt,
                    onDelta = { partial ->
                        _uiState.value = AiUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    sdkHistory.add(content("user") { text(groundedPrompt) })
                    sdkHistory.add(content("model") { text(reply) })
                    _messages.value = _messages.value + AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = reply
                    )
                    _uiState.value = AiUiState.Idle
                } else {
                    _uiState.value = AiUiState.Error("لم يُرجع المساعد الذكي أي استجابة.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("RaedAiVM", "AI timed out", e)
                _uiState.value = AiUiState.Error("انتهت مهلة الاتصال بمساعد رائد الذكي. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RaedAiVM", "AI generation error", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "تعذر الاتصال بخدمة الذكاء الاصطناعي.")
            }
        }
    }

    fun clearConversation() {
        sdkHistory.clear()
        _messages.value = emptyList()
        _uiState.value = AiUiState.Idle
    }

    private fun buildGroundedContext(
        org: Organization?,
        metrics: DashboardMetrics,
        invoices: List<InvoiceRecord>,
        customers: List<CustomerRecord>,
        products: List<ProductRecord>,
        projects: List<ProjectRecord>,
        tasks: List<TaskRecord>
    ): String {
        val orgName = org?.name ?: "غير محددة"
        val currency = org?.currency ?: "DZD"
        val overdueInvoices = invoices.filter { it.remainingAmount > 0.01 && it.status != "CANCELLED" }
            .take(5).joinToString("; ") { "${it.invoiceNumber} (${it.partyName}: ${it.remainingAmount} $currency)" }
        val lowStock = products.filter { it.stockQuantity <= it.minStockAlert }
            .take(5).joinToString("; ") { "${it.name} [${it.stockQuantity}/${it.minStockAlert}]" }
        val topProducts = products.sortedByDescending { it.unitPriceDzd - it.costPriceDzd }
            .take(5).joinToString("; ") { "${it.name} (ربح وحدة: ${it.unitPriceDzd - it.costPriceDzd} $currency)" }
        val overdueTaskNames = tasks.filter { it.status != "DONE" && it.dueDateMillis < System.currentTimeMillis() }
            .take(5).joinToString("; ") { "${it.title} (${it.assigneeName})" }

        return """
            المؤسسة: $orgName | العملة: $currency | الباقة: ${org?.planTier ?: "STARTER"}
            توفر بيانات مسجلة: ${if (metrics.hasAnyData) "نعم" else "لا توجد بيانات مالية أو تشغيلية مسجلة بعد"}
            إجمالي الإيرادات: ${metrics.totalRevenueDzd} $currency
            إجمالي المصروفات: ${metrics.totalExpenseDzd} $currency
            صافي الربح: ${metrics.netProfitDzd} $currency
            التدفق النقدي: ${metrics.cashflowDzd} $currency
            الديون: ${metrics.debtsDzd} $currency
            إجمالي المبيعات: ${metrics.totalSalesDzd} $currency
            العملاء: ${customers.size} | الموظفون: ${metrics.employeesCount} | الموردون: ${metrics.suppliersCount}
            الفواتير المستحقة (${metrics.dueInvoicesCount}): ${overdueInvoices.ifBlank { "لا توجد" }}
            المنتجات الأعلى ربحية: ${topProducts.ifBlank { "لا توجد منتجات مسجلة" }}
            تنبيهات انخفاض المخزون: ${lowStock.ifBlank { "لا توجد" }}
            المشاريع (${projects.size}) | المهام المكتملة: ${metrics.completedTasksCount} | المهام المتأخرة (${metrics.overdueTasksCount}): ${overdueTaskNames.ifBlank { "لا توجد" }}
        """.trimIndent()
    }
}
