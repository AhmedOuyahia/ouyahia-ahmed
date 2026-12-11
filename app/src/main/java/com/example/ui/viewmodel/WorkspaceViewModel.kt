package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLogEntry
import com.example.data.model.CustomerRecord
import com.example.data.model.CustomRole
import com.example.data.model.DashboardTimeframe
import com.example.data.model.DocumentRecord
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvoiceRecord
import com.example.data.model.NotificationRecord
import com.example.data.model.OrgBranch
import com.example.data.model.OrgMember
import com.example.data.model.ProductRecord
import com.example.data.model.ProjectRecord
import com.example.data.model.StockMovement
import com.example.data.model.SupplierRecord
import com.example.data.model.TaskRecord
import com.example.data.repository.OperationsRepository
import com.example.data.repository.OrganizationRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalRevenueDzd: Double = 0.0,
    val totalExpenseDzd: Double = 0.0,
    val netProfitDzd: Double = 0.0,
    val cashflowDzd: Double = 0.0,
    val customersCount: Int = 0,
    val suppliersCount: Int = 0,
    val employeesCount: Int = 0,
    val totalSalesDzd: Double = 0.0,
    val dueInvoicesCount: Int = 0,
    val dueInvoicesAmountDzd: Double = 0.0,
    val debtsDzd: Double = 0.0,
    val pendingOrdersCount: Int = 0,
    val completedTasksCount: Int = 0,
    val overdueTasksCount: Int = 0,
    val lowStockCount: Int = 0,
    val hasAnyData: Boolean = false
)

class WorkspaceViewModel(
    private val orgId: String,
    private val currentUid: String,
    private val currentUserName: String,
    private val orgRepo: OrganizationRepository,
    private val opsRepo: OperationsRepository
) : ViewModel() {

    private fun <T> Flow<List<T>>.asUiState(): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                val root = fs ?: error
                emit(UiState.Error(root.localizedMessage ?: "Failed to load data"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState = opsRepo.observeTransactions(orgId).asUiState()
    val invoicesState = opsRepo.observeInvoices(orgId).asUiState()
    val customersState = opsRepo.observeCustomers(orgId).asUiState()
    val suppliersState = opsRepo.observeSuppliers(orgId).asUiState()
    val productsState = opsRepo.observeProducts(orgId).asUiState()
    val stockMovementsState = opsRepo.observeStockMovements(orgId).asUiState()
    val attendanceState = opsRepo.observeAttendance(orgId).asUiState()
    val projectsState = opsRepo.observeProjects(orgId).asUiState()
    val tasksState = opsRepo.observeTasks(orgId).asUiState()
    val documentsState = opsRepo.observeDocuments(orgId).asUiState()
    val membersState = orgRepo.observeMembers(orgId, currentUid).asUiState()
    val rolesState = orgRepo.observeRoles(orgId, currentUid).asUiState()
    val branchesState = orgRepo.observeBranches(orgId, currentUid).asUiState()
    val notificationsState = orgRepo.observeNotifications(orgId, currentUid).asUiState()
    val auditLogsState = orgRepo.observeAuditLogs(orgId, currentUid).asUiState()

    private val _timeframe = MutableStateFlow(DashboardTimeframe.MONTH)
    val timeframe: StateFlow<DashboardTimeframe> = _timeframe.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun setTimeframe(tf: DashboardTimeframe) {
        _timeframe.value = tf
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun <T> StateFlow<UiState<List<T>>>.listOrEmpty(): List<T> =
        (value as? UiState.Success)?.data.orEmpty()

    private fun cutoffMillis(tf: DashboardTimeframe): Long {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        return when (tf) {
            DashboardTimeframe.TODAY -> now - day
            DashboardTimeframe.WEEK -> now - 7 * day
            DashboardTimeframe.MONTH -> now - 30 * day
            DashboardTimeframe.QUARTER -> now - 90 * day
            DashboardTimeframe.YEAR -> now - 365 * day
            DashboardTimeframe.ALL -> 0L
        }
    }

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        transactionsState,
        invoicesState,
        customersState,
        suppliersState,
        combine(productsState, tasksState, membersState, _timeframe) { p, t, m, tf ->
            Quad(p, t, m, tf)
        }
    ) { txState, invState, custState, supState, quad ->
        val (prodState, taskState, memState, tf) = quad
        val cutoff = cutoffMillis(tf)
        val txs = ((txState as? UiState.Success)?.data.orEmpty()).filter { it.dateMillis >= cutoff }
        val invs = ((invState as? UiState.Success)?.data.orEmpty()).filter { it.issueDateMillis >= cutoff }
        val custs = (custState as? UiState.Success)?.data.orEmpty()
        val sups = (supState as? UiState.Success)?.data.orEmpty()
        val prods = (prodState as? UiState.Success)?.data.orEmpty()
        val tasks = (taskState as? UiState.Success)?.data.orEmpty()
        val mems = (memState as? UiState.Success)?.data.orEmpty()

        val txIncome = txs.filter { it.type == "INCOME" }.sumOf { it.amountDzd }
        val invSalesPaid = invs.filter { it.invoiceType == "SALES" && it.status != "CANCELLED" }.sumOf { it.paidAmount }
        val totalRev = txIncome + invSalesPaid
        val totalExp = txs.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd } +
            invs.filter { it.invoiceType == "PURCHASE" && it.status != "CANCELLED" }.sumOf { it.paidAmount }
        val debts = txs.filter { it.type == "DEBT" && it.paymentStatus != "PAID" }.sumOf { it.amountDzd }
        val dueInvoices = invs.filter { it.remainingAmount > 0.01 && it.status != "CANCELLED" && it.status != "DRAFT" }
        val totalSales = invs.filter { it.invoiceType == "SALES" && it.status != "CANCELLED" }.sumOf { it.totalAmount } +
            custs.sumOf { it.totalSalesDzd }

        DashboardMetrics(
            totalRevenueDzd = totalRev,
            totalExpenseDzd = totalExp,
            netProfitDzd = totalRev - totalExp,
            cashflowDzd = totalRev - totalExp - debts,
            customersCount = custs.count { it.status == "ACTIVE" },
            suppliersCount = sups.size,
            employeesCount = mems.size,
            totalSalesDzd = totalSales,
            dueInvoicesCount = dueInvoices.size,
            dueInvoicesAmountDzd = dueInvoices.sumOf { it.remainingAmount },
            debtsDzd = debts,
            pendingOrdersCount = sups.count { it.poStatus in listOf("REQUEST", "APPROVED", "ORDERED") },
            completedTasksCount = tasks.count { it.status == "DONE" },
            overdueTasksCount = tasks.count { it.status != "DONE" && it.dueDateMillis < System.currentTimeMillis() },
            lowStockCount = prods.count { it.stockQuantity <= it.minStockAlert },
            hasAnyData = txs.isNotEmpty() || invs.isNotEmpty() || custs.isNotEmpty() || prods.isNotEmpty() || tasks.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    fun saveTransaction(memberUids: List<String>, tx: FinanceTransaction, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveTransaction(orgId, memberUids, tx)
                .onSuccess {
                    orgRepo.appendAuditLog(
                        orgId, memberUids, currentUserName,
                        if (tx.id.isBlank()) "TX_CREATED" else "TX_UPDATED",
                        "Transaction", tx.id.ifBlank { null },
                        "${tx.type}: ${tx.title} (${tx.amountDzd} DZD)"
                    )
                    _feedbackMessage.value = "تم حفظ العملية المالية بنجاح"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveInvoice(memberUids: List<String>, invoice: InvoiceRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveInvoice(orgId, memberUids, invoice)
                .onSuccess {
                    orgRepo.appendAuditLog(
                        orgId, memberUids, currentUserName,
                        if (invoice.id.isBlank()) "INVOICE_CREATED" else "INVOICE_UPDATED",
                        "Invoice", invoice.id.ifBlank { null },
                        "${invoice.invoiceNumber} - ${invoice.partyName}"
                    )
                    if (invoice.status == "OVERDUE") {
                        orgRepo.createNotification(
                            orgId, memberUids,
                            "فاتورة مستحقة: ${invoice.invoiceNumber}",
                            "العميل/الطرف: ${invoice.partyName}",
                            "INVOICE", "FINANCE"
                        )
                    }
                    _feedbackMessage.value = "تم حفظ الفاتورة بنجاح"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveCustomer(memberUids: List<String>, customer: CustomerRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveCustomer(orgId, memberUids, customer)
                .onSuccess {
                    _feedbackMessage.value = "تم حفظ بيانات العميل"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveSupplier(memberUids: List<String>, supplier: SupplierRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveSupplier(orgId, memberUids, supplier)
                .onSuccess {
                    _feedbackMessage.value = "تم حفظ المورد وطلب الشراء"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveProduct(memberUids: List<String>, product: ProductRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveProduct(orgId, memberUids, product)
                .onSuccess {
                    if (product.stockQuantity <= product.minStockAlert) {
                        orgRepo.createNotification(
                            orgId, memberUids,
                            "تنبيه انخفاض المخزون: ${product.name}",
                            "الكمية المتبقية: ${product.stockQuantity} ${product.unit}",
                            "INVENTORY", "INVENTORY"
                        )
                    }
                    _feedbackMessage.value = "تم حفظ المنتج في المخزون"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun recordStockMovement(
        memberUids: List<String>,
        productId: String,
        movementType: String,
        quantityDelta: Int,
        warehouse: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            opsRepo.recordStockMovement(orgId, memberUids, productId, movementType, quantityDelta, warehouse, note)
                .onSuccess {
                    orgRepo.appendAuditLog(
                        orgId, memberUids, currentUserName,
                        "STOCK_$movementType", "Product", productId,
                        "$movementType ($quantityDelta) - $note"
                    )
                    _feedbackMessage.value = "تم تحديث حركة المخزون بنجاح"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveMember(memberUids: List<String>, member: OrgMember, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            orgRepo.saveMember(orgId, memberUids, member)
                .onSuccess {
                    orgRepo.appendAuditLog(
                        orgId, memberUids, currentUserName,
                        "MEMBER_SAVED", "OrgMember", member.id.ifBlank { null },
                        "${member.displayName} (${member.roleCode})"
                    )
                    _feedbackMessage.value = "تم حفظ بيانات الموظف"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveCustomRole(memberUids: List<String>, role: CustomRole, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            orgRepo.saveCustomRole(orgId, memberUids, role)
                .onSuccess {
                    _feedbackMessage.value = "تم حفظ الدور المخصص والصلاحيات"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveBranch(memberUids: List<String>, branch: OrgBranch, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            orgRepo.saveBranch(orgId, memberUids, branch)
                .onSuccess {
                    _feedbackMessage.value = "تم حفظ بيانات الفرع"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveAttendance(memberUids: List<String>, record: AttendanceRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveAttendance(orgId, memberUids, record)
                .onSuccess {
                    _feedbackMessage.value = "تم تسجيل الحضور/الإجازة"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveProject(memberUids: List<String>, project: ProjectRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveProject(orgId, memberUids, project)
                .onSuccess {
                    _feedbackMessage.value = "تم حفظ المشروع"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveTask(memberUids: List<String>, task: TaskRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            opsRepo.saveTask(orgId, memberUids, task)
                .onSuccess {
                    if (task.id.isBlank()) {
                        orgRepo.createNotification(
                            orgId, memberUids,
                            "مهمة جديدة: ${task.title}",
                            "المكلف: ${task.assigneeName} | الأولوية: ${task.priority}",
                            "TASK", "PROJECTS"
                        )
                    }
                    _feedbackMessage.value = "تم حفظ المهمة"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun saveDocument(
        memberUids: List<String>,
        doc: DocumentRecord,
        onSaved: (DocumentRecord) -> Unit = {}
    ) {
        viewModelScope.launch {
            opsRepo.saveDocumentWithVerification(orgId, memberUids, doc)
                .onSuccess { saved ->
                    orgRepo.appendAuditLog(
                        orgId, memberUids, currentUserName,
                        "DOCUMENT_ISSUED", "Document", saved.id,
                        "${saved.refNumber} (${saved.status})"
                    )
                    _feedbackMessage.value = "تم حفظ الوثيقة وتوليد رمز التحقق QR"
                    onSaved(saved)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { orgRepo.markNotificationRead(orgId, notifId) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            notificationsState.listOrEmpty()
                .filter { !it.readFlag }
                .forEach { orgRepo.markNotificationRead(orgId, it.id) }
        }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch { orgRepo.deleteNotification(orgId, notifId) }
    }

    fun deleteEntity(subcollection: String, docId: String, memberUids: List<String>) {
        viewModelScope.launch {
            opsRepo.deleteEntity(orgId, subcollection, docId)
                .onSuccess {
                    orgRepo.appendAuditLog(
                        orgId, memberUids, currentUserName,
                        "ENTITY_DELETED", subcollection, docId,
                        "Deleted record $docId from $subcollection"
                    )
                    _feedbackMessage.value = "تم حذف السجل بنجاح"
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }
}
