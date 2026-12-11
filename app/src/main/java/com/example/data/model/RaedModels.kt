package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = "ar",
    val preferredTheme: String = "system",
    val activeOrgId: String? = null,
    val jobTitle: String? = null,
    val phone: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val configId: String = "branding",
    val platformName: String = "RAED – رائد",
    val tagline: String = "كل أعمالك تحت السيطرة",
    val announcementText: String = "",
    val announcementActive: Boolean = false,
    val starterPriceDzd: Double = 0.0,
    val businessPriceDzd: Double = 4900.0,
    val proPriceDzd: Double = 12900.0,
    val enterprisePriceDzd: Double = 29900.0,
    val defaultTaxRate: Double = 19.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Organization(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val industry: String = "",
    val country: String = "Algeria",
    val city: String = "Algiers",
    val address: String = "",
    val registrationNumber: String = "",
    val taxId: String = "",
    val currency: String = "DZD",
    val language: String = "ar",
    val timezone: String = "Africa/Algiers",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val fiscalYearStart: String = "01-01",
    val taxRatePercent: Double = 19.0,
    val invoicePrefix: String = "INV",
    val docHeaderNote: String = "",
    val docFooterNote: String = "",
    val customLogoUri: String? = null,
    val planTier: String = "STARTER",
    val subscriptionStatus: String = "TRIAL",
    val status: String = "ACTIVE",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrgMember(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val userId: String? = null,
    val displayName: String = "",
    val email: String = "",
    val roleCode: String = "EMPLOYEE",
    val customRoleId: String? = null,
    val department: String = "Operations",
    val jobTitle: String = "",
    val branchId: String? = null,
    val managerName: String = "",
    val hireDate: String = "",
    val phone: String = "",
    val contractType: String = "CDI",
    val salaryDzd: Double = 0.0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomRole(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val description: String = "",
    val allowedModules: List<String> = emptyList(),
    val canView: Boolean = true,
    val canCreate: Boolean = false,
    val canEdit: Boolean = false,
    val canDelete: Boolean = false,
    val canExport: Boolean = false,
    val canApprove: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrgBranch(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val phone: String = "",
    val managerName: String = "",
    val status: String = "ACTIVE",
    val monthlyRevenueDzd: Double = 0.0,
    val monthlyExpenseDzd: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val type: String = "INCOME",
    val category: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val currency: String = "DZD",
    val exchangeRate: Double = 1.0,
    val amountDzd: Double = 0.0,
    val accountName: String = "الخزينة الرئيسية",
    val paymentMethod: String = "BANK",
    val paymentStatus: String = "PAID",
    val dateMillis: Long = System.currentTimeMillis(),
    val partyName: String? = null,
    val projectId: String? = null,
    val branchId: String? = null,
    val notes: String? = null,
    val attachmentName: String? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvoiceRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val invoiceNumber: String = "",
    val invoiceType: String = "SALES",
    val partyName: String = "",
    val partyTaxId: String = "",
    val currency: String = "DZD",
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxRatePercent: Double = 19.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val status: String = "ISSUED",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val dueDateMillis: Long = System.currentTimeMillis() + 14L * 86_400_000L,
    val itemsSummary: String = "",
    val notes: String? = null,
    val verificationToken: String? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val customerType: String = "COMPANY",
    val pipelineStage: String = "LEAD",
    val dealValueDzd: Double = 0.0,
    val totalSalesDzd: Double = 0.0,
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val notes: String? = null,
    val nextFollowUp: String? = null,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupplierRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val category: String = "",
    val poStatus: String = "REQUEST",
    val rating: Int = 5,
    val totalSpendDzd: Double = 0.0,
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val contractRef: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val sku: String = "",
    val name: String = "",
    val category: String = "",
    val warehouse: String = "المخزن الرئيسي",
    val unit: String = "قطعة",
    val unitPriceDzd: Double = 0.0,
    val costPriceDzd: Double = 0.0,
    val taxRatePercent: Double = 19.0,
    val stockQuantity: Int = 0,
    val minStockAlert: Int = 5,
    val batchCode: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val productId: String = "",
    val productName: String = "",
    val movementType: String = "IN",
    val quantityDelta: Int = 0,
    val warehouse: String = "",
    val referenceNote: String = "",
    val actorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val employeeName: String = "",
    val recordType: String = "CHECK_IN",
    val status: String = "PRESENT",
    val dateLabel: String = "",
    val notes: String? = null,
    val approvedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val goal: String = "",
    val managerName: String = "",
    val teamSummary: String? = null,
    val deadlineLabel: String? = null,
    val budgetDzd: Double = 0.0,
    val progressPercent: Int = 0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val projectId: String = "",
    val title: String = "",
    val description: String? = null,
    val assigneeName: String = "",
    val priority: String = "MEDIUM",
    val status: String = "TODO",
    val dueDateMillis: Long = System.currentTimeMillis() + 3L * 86_400_000L,
    val overdue: Boolean = false,
    val commentsSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DocumentRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val orgName: String = "",
    val docType: String = "INVOICE",
    val refNumber: String = "",
    val title: String = "",
    val bodyContent: String = "",
    val partyName: String = "",
    val amountDzd: Double = 0.0,
    val currency: String = "DZD",
    val status: String = "VALID",
    val verificationToken: String = "",
    val version: Int = 1,
    val issuedDateLabel: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val targetModule: String = "DASHBOARD",
    val targetId: String? = null,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val memberUids: List<String> = emptyList(),
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String? = null,
    val summary: String = "",
    val oldValue: String? = null,
    val newValue: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicDocVerification(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val ownerUid: String = "",
    val orgName: String = "",
    val docType: String = "",
    val refNumber: String = "",
    val issuedDateLabel: String = "",
    val status: String = "VALID",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- DOMAIN CALCULATORS & RBAC POLICY ---

data class InvoiceCalculation(
    val subtotal: Double,
    val discountAmount: Double,
    val taxableBase: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val computedStatus: String
)

object InvoiceCalculator {
    fun calculate(
        subtotal: Double,
        discountAmount: Double,
        taxRatePercent: Double,
        paidAmount: Double,
        currentStatus: String = "ISSUED"
    ): InvoiceCalculation {
        require(subtotal >= 0.0) { "Subtotal cannot be negative" }
        require(discountAmount >= 0.0) { "Discount cannot be negative" }
        require(discountAmount <= subtotal) { "Discount cannot exceed subtotal" }
        require(taxRatePercent in 0.0..100.0) { "Tax rate must be between 0 and 100" }
        require(paidAmount >= 0.0) { "Paid amount cannot be negative" }

        val taxableBase = (subtotal - discountAmount).coerceAtLeast(0.0)
        val taxAmount = taxableBase * (taxRatePercent / 100.0)
        val totalAmount = taxableBase + taxAmount
        val clampedPaid = paidAmount.coerceAtMost(totalAmount)
        val remaining = (totalAmount - clampedPaid).coerceAtLeast(0.0)

        val status = when {
            currentStatus == "CANCELLED" || currentStatus == "DRAFT" -> currentStatus
            remaining <= 0.01 && totalAmount > 0.0 -> "PAID"
            clampedPaid > 0.0 && remaining > 0.01 -> "PARTIAL"
            else -> currentStatus
        }

        return InvoiceCalculation(
            subtotal = subtotal,
            discountAmount = discountAmount,
            taxableBase = taxableBase,
            taxAmount = taxAmount,
            totalAmount = totalAmount,
            paidAmount = clampedPaid,
            remainingAmount = remaining,
            computedStatus = status
        )
    }
}

enum class AppModule(val key: String) {
    DASHBOARD("DASHBOARD"),
    FINANCE("FINANCE"),
    CRM("CRM"),
    PROCUREMENT("PROCUREMENT"),
    INVENTORY("INVENTORY"),
    HR("HR"),
    PROJECTS("PROJECTS"),
    DOCUMENTS("DOCUMENTS"),
    REPORTS("REPORTS"),
    AI("AI"),
    SETTINGS("SETTINGS")
}

enum class RbacAction {
    VIEW, CREATE, EDIT, DELETE, EXPORT, APPROVE
}

object RbacPolicy {
    fun canAccess(
        roleCode: String,
        customRole: CustomRole?,
        module: AppModule,
        action: RbacAction
    ): Boolean {
        if (roleCode == "OWNER" || roleCode == "GENERAL_MANAGER") return true
        if (customRole != null) {
            val moduleAllowed = customRole.allowedModules.isEmpty() || module.key in customRole.allowedModules
            if (!moduleAllowed) return false
            return when (action) {
                RbacAction.VIEW -> customRole.canView
                RbacAction.CREATE -> customRole.canCreate
                RbacAction.EDIT -> customRole.canEdit
                RbacAction.DELETE -> customRole.canDelete
                RbacAction.EXPORT -> customRole.canExport
                RbacAction.APPROVE -> customRole.canApprove
            }
        }
        return when (roleCode) {
            "FINANCE_MANAGER" -> when (module) {
                AppModule.DASHBOARD, AppModule.FINANCE, AppModule.REPORTS, AppModule.DOCUMENTS, AppModule.AI -> true
                AppModule.PROCUREMENT, AppModule.CRM -> action == RbacAction.VIEW || action == RbacAction.EXPORT
                else -> false
            }
            "SALES_MANAGER" -> when (module) {
                AppModule.DASHBOARD, AppModule.CRM, AppModule.INVENTORY, AppModule.DOCUMENTS, AppModule.REPORTS, AppModule.AI -> true
                AppModule.FINANCE -> action == RbacAction.VIEW || action == RbacAction.CREATE
                else -> false
            }
            "HR_MANAGER" -> when (module) {
                AppModule.DASHBOARD, AppModule.HR, AppModule.PROJECTS, AppModule.DOCUMENTS, AppModule.REPORTS, AppModule.AI -> true
                else -> false
            }
            else -> when (module) {
                AppModule.DASHBOARD, AppModule.PROJECTS, AppModule.DOCUMENTS, AppModule.AI ->
                    action == RbacAction.VIEW || action == RbacAction.CREATE
                AppModule.CRM, AppModule.INVENTORY -> action == RbacAction.VIEW
                else -> false
            }
        }
    }
}

enum class DashboardTimeframe {
    TODAY, WEEK, MONTH, QUARTER, YEAR, ALL
}
