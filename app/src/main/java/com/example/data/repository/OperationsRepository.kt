package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AttendanceRecord
import com.example.data.model.CustomerRecord
import com.example.data.model.DocumentRecord
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvoiceCalculator
import com.example.data.model.InvoiceRecord
import com.example.data.model.ProductRecord
import com.example.data.model.ProjectRecord
import com.example.data.model.PublicDocVerification
import com.example.data.model.StockMovement
import com.example.data.model.SupplierRecord
import com.example.data.model.TaskRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class OperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> safeOrgSubcollection(
        orgId: String,
        sub: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUid()
        val path = "organizations/$orgId/$sub"
        emitAll(
            db.collection("organizations").document(orgId).collection(sub)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(orgId: String): Flow<List<FinanceTransaction>> =
        safeOrgSubcollection(orgId, "transactions", FinanceTransaction::class.java)

    fun observeInvoices(orgId: String): Flow<List<InvoiceRecord>> =
        safeOrgSubcollection(orgId, "invoices", InvoiceRecord::class.java)

    fun observeCustomers(orgId: String): Flow<List<CustomerRecord>> =
        safeOrgSubcollection(orgId, "customers", CustomerRecord::class.java)

    fun observeSuppliers(orgId: String): Flow<List<SupplierRecord>> =
        safeOrgSubcollection(orgId, "suppliers", SupplierRecord::class.java)

    fun observeProducts(orgId: String): Flow<List<ProductRecord>> =
        safeOrgSubcollection(orgId, "products", ProductRecord::class.java)

    fun observeStockMovements(orgId: String): Flow<List<StockMovement>> =
        safeOrgSubcollection(orgId, "stock_movements", StockMovement::class.java)

    fun observeAttendance(orgId: String): Flow<List<AttendanceRecord>> =
        safeOrgSubcollection(orgId, "attendance", AttendanceRecord::class.java)

    fun observeProjects(orgId: String): Flow<List<ProjectRecord>> =
        safeOrgSubcollection(orgId, "projects", ProjectRecord::class.java)

    fun observeTasks(orgId: String): Flow<List<TaskRecord>> =
        safeOrgSubcollection(orgId, "tasks", TaskRecord::class.java)

    fun observeDocuments(orgId: String): Flow<List<DocumentRecord>> =
        safeOrgSubcollection(orgId, "documents", DocumentRecord::class.java)

    suspend fun saveTransaction(orgId: String, memberUids: List<String>, tx: FinanceTransaction): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("transactions")
        val docRef = if (tx.id.isBlank()) col.document() else col.document(tx.id)
        return try {
            val uid = requireUid()
            require(tx.amount > 0.0) { "Amount must be strictly positive" }
            require(tx.exchangeRate > 0.0) { "Exchange rate must be positive" }
            val members = (memberUids + uid).distinct()
            val computedDzd = tx.amount * tx.exchangeRate
            if (tx.id.isBlank()) {
                val payload = mapOf(
                    "orgId" to orgId,
                    "memberUids" to members,
                    "type" to tx.type,
                    "category" to tx.category.trim().ifBlank { "General" }.take(80),
                    "title" to tx.title.trim().take(160),
                    "amount" to tx.amount,
                    "currency" to tx.currency.ifBlank { "DZD" }.take(10),
                    "exchangeRate" to tx.exchangeRate,
                    "amountDzd" to computedDzd,
                    "accountName" to tx.accountName.take(100),
                    "paymentMethod" to tx.paymentMethod.take(60),
                    "paymentStatus" to tx.paymentStatus,
                    "dateMillis" to tx.dateMillis,
                    "partyName" to tx.partyName?.take(140),
                    "projectId" to tx.projectId,
                    "branchId" to tx.branchId,
                    "notes" to tx.notes?.take(500),
                    "attachmentName" to tx.attachmentName?.take(160),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "type" to tx.type,
                    "category" to tx.category.trim().take(80),
                    "title" to tx.title.trim().take(160),
                    "amount" to tx.amount,
                    "currency" to tx.currency.take(10),
                    "exchangeRate" to tx.exchangeRate,
                    "amountDzd" to computedDzd,
                    "accountName" to tx.accountName.take(100),
                    "paymentMethod" to tx.paymentMethod.take(60),
                    "paymentStatus" to tx.paymentStatus,
                    "notes" to tx.notes?.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveInvoice(orgId: String, memberUids: List<String>, invoice: InvoiceRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("invoices")
        val docRef = if (invoice.id.isBlank()) col.document() else col.document(invoice.id)
        return try {
            val uid = requireUid()
            val calc = InvoiceCalculator.calculate(
                subtotal = invoice.subtotal,
                discountAmount = invoice.discountAmount,
                taxRatePercent = invoice.taxRatePercent,
                paidAmount = invoice.paidAmount,
                currentStatus = invoice.status
            )
            val members = (memberUids + uid).distinct()
            if (invoice.id.isBlank()) {
                val payload = mapOf(
                    "orgId" to orgId,
                    "memberUids" to members,
                    "invoiceNumber" to invoice.invoiceNumber.trim().take(60),
                    "invoiceType" to invoice.invoiceType,
                    "partyName" to invoice.partyName.trim().take(160),
                    "partyTaxId" to invoice.partyTaxId.trim().take(80),
                    "currency" to invoice.currency.ifBlank { "DZD" }.take(10),
                    "subtotal" to calc.subtotal,
                    "discountAmount" to calc.discountAmount,
                    "taxRatePercent" to invoice.taxRatePercent,
                    "taxAmount" to calc.taxAmount,
                    "totalAmount" to calc.totalAmount,
                    "paidAmount" to calc.paidAmount,
                    "remainingAmount" to calc.remainingAmount,
                    "status" to calc.computedStatus,
                    "issueDateMillis" to invoice.issueDateMillis,
                    "dueDateMillis" to invoice.dueDateMillis,
                    "itemsSummary" to invoice.itemsSummary.take(1000),
                    "notes" to invoice.notes?.take(500),
                    "verificationToken" to invoice.verificationToken,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "partyName" to invoice.partyName.trim().take(160),
                    "subtotal" to calc.subtotal,
                    "discountAmount" to calc.discountAmount,
                    "taxRatePercent" to invoice.taxRatePercent,
                    "taxAmount" to calc.taxAmount,
                    "totalAmount" to calc.totalAmount,
                    "paidAmount" to calc.paidAmount,
                    "remainingAmount" to calc.remainingAmount,
                    "status" to calc.computedStatus,
                    "itemsSummary" to invoice.itemsSummary.take(1000),
                    "notes" to invoice.notes?.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomer(orgId: String, memberUids: List<String>, customer: CustomerRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("customers")
        val docRef = if (customer.id.isBlank()) col.document() else col.document(customer.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "name" to customer.name.trim().take(160),
                "customerType" to customer.customerType,
                "pipelineStage" to customer.pipelineStage,
                "dealValueDzd" to customer.dealValueDzd.coerceAtLeast(0.0),
                "totalSalesDzd" to customer.totalSalesDzd.coerceAtLeast(0.0),
                "status" to customer.status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            customer.email?.takeIf { it.isNotBlank() }?.let { payload["email"] = it.take(160) }
            customer.phone?.takeIf { it.isNotBlank() }?.let { payload["phone"] = it.take(40) }
            customer.city?.takeIf { it.isNotBlank() }?.let { payload["city"] = it.take(80) }
            customer.notes?.takeIf { it.isNotBlank() }?.let { payload["notes"] = it.take(500) }
            customer.nextFollowUp?.takeIf { it.isNotBlank() }?.let { payload["nextFollowUp"] = it.take(60) }

            if (customer.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSupplier(orgId: String, memberUids: List<String>, supplier: SupplierRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("suppliers")
        val docRef = if (supplier.id.isBlank()) col.document() else col.document(supplier.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "name" to supplier.name.trim().take(160),
                "category" to supplier.category.trim().take(100),
                "poStatus" to supplier.poStatus,
                "rating" to supplier.rating.coerceIn(1, 5),
                "totalSpendDzd" to supplier.totalSpendDzd.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            supplier.email?.takeIf { it.isNotBlank() }?.let { payload["email"] = it.take(160) }
            supplier.phone?.takeIf { it.isNotBlank() }?.let { payload["phone"] = it.take(40) }
            supplier.city?.takeIf { it.isNotBlank() }?.let { payload["city"] = it.take(80) }
            supplier.contractRef?.takeIf { it.isNotBlank() }?.let { payload["contractRef"] = it.take(100) }
            supplier.notes?.takeIf { it.isNotBlank() }?.let { payload["notes"] = it.take(500) }

            if (supplier.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(orgId: String, memberUids: List<String>, product: ProductRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("products")
        val docRef = if (product.id.isBlank()) col.document() else col.document(product.id)
        return try {
            val uid = requireUid()
            require(product.stockQuantity >= 0) { "Stock quantity cannot be negative" }
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "sku" to product.sku.trim().take(60),
                "name" to product.name.trim().take(160),
                "category" to product.category.trim().take(80),
                "warehouse" to product.warehouse.trim().ifBlank { "المخزن الرئيسي" }.take(80),
                "unit" to product.unit.trim().ifBlank { "قطعة" }.take(32),
                "unitPriceDzd" to product.unitPriceDzd.coerceAtLeast(0.0),
                "costPriceDzd" to product.costPriceDzd.coerceAtLeast(0.0),
                "taxRatePercent" to product.taxRatePercent.coerceIn(0.0, 100.0),
                "stockQuantity" to product.stockQuantity,
                "minStockAlert" to product.minStockAlert.coerceAtLeast(0),
                "active" to product.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            product.batchCode?.takeIf { it.isNotBlank() }?.let { payload["batchCode"] = it.take(60) }

            if (product.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Atomic Firestore transaction updating product stock and appending an immutable stock movement log.
     * Prevents outgoing stock from exceeding available stock.
     */
    suspend fun recordStockMovement(
        orgId: String,
        memberUids: List<String>,
        productId: String,
        movementType: String,
        quantityDelta: Int,
        warehouse: String,
        referenceNote: String
    ): Result<Unit> {
        val productRef = db.collection("organizations").document(orgId).collection("products").document(productId)
        val moveRef = db.collection("organizations").document(orgId).collection("stock_movements").document()
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            db.runTransaction { transaction ->
                val prodSnap = transaction.get(productRef)
                val currentQty = (prodSnap.getLong("stockQuantity") ?: 0L).toInt()
                val prodName = prodSnap.getString("name") ?: ""
                val signedDelta = when (movementType) {
                    "OUT" -> -kotlin.math.abs(quantityDelta)
                    "IN" -> kotlin.math.abs(quantityDelta)
                    else -> quantityDelta
                }
                val newQty = currentQty + signedDelta
                if (newQty < 0) {
                    throw IllegalStateException("الكمية المطلوبة ($quantityDelta) تتجاوز المخزون المتاح ($currentQty)")
                }
                transaction.update(
                    productRef,
                    mapOf(
                        "stockQuantity" to newQty,
                        "warehouse" to warehouse.ifBlank { prodSnap.getString("warehouse") ?: "المخزن الرئيسي" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    moveRef,
                    mapOf(
                        "orgId" to orgId,
                        "memberUids" to members,
                        "productId" to productId,
                        "productName" to prodName.take(160),
                        "movementType" to movementType,
                        "quantityDelta" to signedDelta,
                        "warehouse" to warehouse.take(80),
                        "referenceNote" to referenceNote.take(240),
                        "actorUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, productRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAttendance(orgId: String, memberUids: List<String>, record: AttendanceRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("attendance")
        val docRef = if (record.id.isBlank()) col.document() else col.document(record.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "employeeName" to record.employeeName.trim().take(120),
                "recordType" to record.recordType,
                "status" to record.status,
                "dateLabel" to record.dateLabel.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            record.notes?.takeIf { it.isNotBlank() }?.let { payload["notes"] = it.take(300) }
            record.approvedByName?.takeIf { it.isNotBlank() }?.let { payload["approvedByName"] = it.take(120) }

            if (record.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveProject(orgId: String, memberUids: List<String>, project: ProjectRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("projects")
        val docRef = if (project.id.isBlank()) col.document() else col.document(project.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "name" to project.name.trim().take(160),
                "goal" to project.goal.trim().take(400),
                "managerName" to project.managerName.trim().take(120),
                "budgetDzd" to project.budgetDzd.coerceAtLeast(0.0),
                "progressPercent" to project.progressPercent.coerceIn(0, 100),
                "status" to project.status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            project.teamSummary?.takeIf { it.isNotBlank() }?.let { payload["teamSummary"] = it.take(200) }
            project.deadlineLabel?.takeIf { it.isNotBlank() }?.let { payload["deadlineLabel"] = it.take(40) }

            if (project.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTask(orgId: String, memberUids: List<String>, task: TaskRecord): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("tasks")
        val docRef = if (task.id.isBlank()) col.document() else col.document(task.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val isOverdue = task.status != "DONE" && task.dueDateMillis < System.currentTimeMillis()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "projectId" to task.projectId.ifBlank { "general" },
                "title" to task.title.trim().take(160),
                "assigneeName" to task.assigneeName.trim().take(120),
                "priority" to task.priority,
                "status" to task.status,
                "dueDateMillis" to task.dueDateMillis,
                "overdue" to isOverdue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            task.description?.takeIf { it.isNotBlank() }?.let { payload["description"] = it.take(500) }
            task.commentsSummary?.takeIf { it.isNotBlank() }?.let { payload["commentsSummary"] = it.take(500) }

            if (task.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates/updates a document and its non-PII QR verification lookup record at /doc_verifications/{token}.
     */
    suspend fun saveDocumentWithVerification(
        orgId: String,
        memberUids: List<String>,
        doc: DocumentRecord
    ): Result<DocumentRecord> {
        val col = db.collection("organizations").document(orgId).collection("documents")
        val docRef = if (doc.id.isBlank()) col.document() else col.document(doc.id)
        val token = doc.verificationToken.ifBlank {
            "RAED-" + UUID.randomUUID().toString().replace("-", "").take(16).uppercase()
        }
        val verifRef = db.collection("doc_verifications").document(token)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val batch = db.batch()
            if (doc.id.isBlank()) {
                val payload = mapOf(
                    "orgId" to orgId,
                    "memberUids" to members,
                    "orgName" to doc.orgName.take(160),
                    "docType" to doc.docType.take(80),
                    "refNumber" to doc.refNumber.take(80),
                    "title" to doc.title.take(200),
                    "bodyContent" to doc.bodyContent.take(8000),
                    "partyName" to doc.partyName.take(160),
                    "amountDzd" to doc.amountDzd.coerceAtLeast(0.0),
                    "currency" to doc.currency.ifBlank { "DZD" }.take(10),
                    "status" to doc.status,
                    "verificationToken" to token,
                    "version" to doc.version.coerceAtLeast(1),
                    "issuedDateLabel" to doc.issuedDateLabel.take(40),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
                batch.set(
                    verifRef,
                    mapOf(
                        "orgId" to orgId,
                        "ownerUid" to uid,
                        "orgName" to doc.orgName.take(160),
                        "docType" to doc.docType.take(80),
                        "refNumber" to doc.refNumber.take(80),
                        "issuedDateLabel" to doc.issuedDateLabel.take(40),
                        "status" to doc.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val nextVersion = doc.version + 1
                batch.update(
                    docRef,
                    mapOf(
                        "title" to doc.title.take(200),
                        "bodyContent" to doc.bodyContent.take(8000),
                        "partyName" to doc.partyName.take(160),
                        "amountDzd" to doc.amountDzd.coerceAtLeast(0.0),
                        "status" to doc.status,
                        "version" to nextVersion,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    verifRef,
                    mapOf(
                        "status" to doc.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(doc.copy(id = docRef.id, verificationToken = token))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun verifyDocumentByToken(rawInput: String): Result<PublicDocVerification?> {
        val token = rawInput.substringAfter("token=", rawInput)
            .trim()
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        if (token.isBlank()) return Result.success(null)
        val path = "doc_verifications/$token"
        return try {
            requireUid()
            val snap = db.collection("doc_verifications").document(token).get().await()
            val record = if (snap.exists()) {
                snap.toObject(PublicDocVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEntity(orgId: String, subcollection: String, docId: String): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId).collection(subcollection).document(docId)
        return try {
            requireUid()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
