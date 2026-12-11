package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AuditLogEntry
import com.example.data.model.CustomRole
import com.example.data.model.NotificationRecord
import com.example.data.model.OrgBranch
import com.example.data.model.OrgMember
import com.example.data.model.Organization
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class OrganizationRepository(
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

    private fun <T> safeCollectionFlow(
        path: String,
        flowProvider: () -> Flow<List<T>>
    ): Flow<List<T>> = flow {
        val uid = requireUid()
        emitAll(
            flowProvider().catch { error ->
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

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "email" to (user.email ?: ""),
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "RAED User"),
                    "photoUrl" to user.photoUrl?.toString(),
                    "preferredLanguage" to "ar",
                    "preferredTheme" to "system",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserPreferences(
        uid: String,
        displayName: String? = null,
        languageCode: String? = null,
        themeCode: String? = null,
        activeOrgId: String? = null,
        jobTitle: String? = null,
        phone: String? = null
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUid() == uid) { "UID mismatch" }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.takeIf { it.isNotBlank() }?.let { updates["displayName"] = it.take(120) }
            languageCode?.let { updates["preferredLanguage"] = it }
            themeCode?.let { updates["preferredTheme"] = it }
            activeOrgId?.let { updates["activeOrgId"] = it }
            jobTitle?.let { updates["jobTitle"] = it.take(120) }
            phone?.let { updates["phone"] = it.take(40) }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkPlatformAdmin(user: FirebaseUser): Boolean {
        if (user.email == "tomtomsahor20@gmail.com" && user.isEmailVerified) return true
        return try {
            val doc = db.collection("platform_admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val path = "platform_config/branding"
        emitAll(
            db.collection("platform_config").document("branding")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(PlatformConfig())
                }
        )
    }

    suspend fun savePlatformConfig(config: PlatformConfig): Result<Unit> {
        val path = "platform_config/branding"
        return try {
            requireUid()
            val payload = mapOf(
                "configId" to "branding",
                "platformName" to config.platformName.trim().ifBlank { "RAED – رائد" }.take(120),
                "tagline" to config.tagline.trim().take(240),
                "announcementText" to config.announcementText.trim().take(500),
                "announcementActive" to config.announcementActive,
                "starterPriceDzd" to config.starterPriceDzd.coerceAtLeast(0.0),
                "businessPriceDzd" to config.businessPriceDzd.coerceAtLeast(0.0),
                "proPriceDzd" to config.proPriceDzd.coerceAtLeast(0.0),
                "enterprisePriceDzd" to config.enterprisePriceDzd.coerceAtLeast(0.0),
                "defaultTaxRate" to config.defaultTaxRate.coerceIn(0.0, 100.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("platform_config").document("branding").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserOrganizations(uid: String): Flow<List<Organization>> =
        safeCollectionFlow("organizations") {
            db.collection("organizations")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Organization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }

    fun observeAllOrganizationsForAdmin(): Flow<List<Organization>> =
        safeCollectionFlow("organizations") {
            db.collection("organizations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Organization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        }

    suspend fun createOrganization(org: Organization, ownerDisplayName: String, ownerEmail: String): Result<String> {
        var path = "organizations"
        return try {
            val uid = requireUid()
            require(org.name.trim().length >= 2) { "Organization name must be at least 2 characters" }
            val orgRef = db.collection("organizations").document()
            path = orgRef.path
            val members = (org.memberUids + uid).distinct()

            val orgPayload = mapOf(
                "ownerId" to uid,
                "name" to org.name.trim().take(160),
                "industry" to org.industry.trim().ifBlank { "General" }.take(120),
                "country" to org.country.trim().ifBlank { "Algeria" }.take(80),
                "city" to org.city.trim().ifBlank { "Algiers" }.take(80),
                "address" to org.address.trim().take(250),
                "registrationNumber" to org.registrationNumber.trim().take(80),
                "taxId" to org.taxId.trim().take(80),
                "currency" to org.currency.trim().ifBlank { "DZD" }.take(10),
                "language" to (org.language.takeIf { it in listOf("ar", "en", "fr") } ?: "ar"),
                "timezone" to org.timezone.trim().ifBlank { "Africa/Algiers" }.take(64),
                "contactEmail" to org.contactEmail.trim().take(160),
                "contactPhone" to org.contactPhone.trim().take(40),
                "fiscalYearStart" to org.fiscalYearStart.ifBlank { "01-01" }.take(32),
                "taxRatePercent" to org.taxRatePercent.coerceIn(0.0, 100.0),
                "invoicePrefix" to org.invoicePrefix.ifBlank { "INV" }.take(24),
                "docHeaderNote" to org.docHeaderNote.take(300),
                "docFooterNote" to org.docFooterNote.take(300),
                "customLogoUri" to org.customLogoUri?.take(1000),
                "planTier" to org.planTier,
                "subscriptionStatus" to "TRIAL",
                "status" to "ACTIVE",
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val ownerMemberRef = orgRef.collection("members").document("owner_$uid")
            val ownerMemberPayload = mapOf(
                "orgId" to orgRef.id,
                "memberUids" to members,
                "userId" to uid,
                "displayName" to ownerDisplayName.ifBlank { "Owner" }.take(120),
                "email" to ownerEmail.take(160),
                "roleCode" to "OWNER",
                "department" to "Executive",
                "jobTitle" to "مالك المؤسسة / Owner",
                "managerName" to "-",
                "hireDate" to "2026-12-10",
                "salaryDzd" to 0.0,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val branchRef = orgRef.collection("branches").document("hq")
            val branchPayload = mapOf(
                "orgId" to orgRef.id,
                "memberUids" to members,
                "name" to "المقر الرئيسي / HQ",
                "city" to org.city.ifBlank { "Algiers" }.take(80),
                "managerName" to ownerDisplayName.ifBlank { "Owner" }.take(120),
                "status" to "ACTIVE",
                "monthlyRevenueDzd" to 0.0,
                "monthlyExpenseDzd" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val auditRef = orgRef.collection("audit_logs").document()
            val auditPayload = mapOf(
                "orgId" to orgRef.id,
                "memberUids" to members,
                "actorUid" to uid,
                "actorName" to ownerDisplayName.ifBlank { "Owner" }.take(120),
                "action" to "ORG_CREATED",
                "entityType" to "Organization",
                "entityId" to orgRef.id,
                "summary" to "إنشاء مؤسسة جديدة: ${org.name.trim()}",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(orgRef, orgPayload)
            batch.set(ownerMemberRef, ownerMemberPayload)
            batch.set(branchRef, branchPayload)
            batch.set(auditRef, auditPayload)
            batch.commit().await()

            Result.success(orgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrganization(org: Organization): Result<Unit> {
        val path = "organizations/${org.id}"
        return try {
            requireUid()
            require(org.id.isNotBlank()) { "Organization ID is required" }
            val payload = mapOf(
                "name" to org.name.trim().take(160),
                "industry" to org.industry.trim().take(120),
                "country" to org.country.trim().take(80),
                "city" to org.city.trim().take(80),
                "address" to org.address.trim().take(250),
                "registrationNumber" to org.registrationNumber.trim().take(80),
                "taxId" to org.taxId.trim().take(80),
                "currency" to org.currency.trim().take(10),
                "language" to org.language,
                "timezone" to org.timezone.trim().take(64),
                "contactEmail" to org.contactEmail.trim().take(160),
                "contactPhone" to org.contactPhone.trim().take(40),
                "fiscalYearStart" to org.fiscalYearStart.take(32),
                "taxRatePercent" to org.taxRatePercent.coerceIn(0.0, 100.0),
                "invoicePrefix" to org.invoicePrefix.take(24),
                "docHeaderNote" to org.docHeaderNote.take(300),
                "docFooterNote" to org.docFooterNote.take(300),
                "customLogoUri" to org.customLogoUri?.take(1000),
                "planTier" to org.planTier,
                "subscriptionStatus" to org.subscriptionStatus,
                "memberUids" to org.memberUids,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("organizations").document(org.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrganization(
        orgId: String,
        status: String,
        planTier: String,
        subscriptionStatus: String
    ): Result<Unit> {
        val path = "organizations/$orgId"
        return try {
            requireUid()
            db.collection("organizations").document(orgId).update(
                mapOf(
                    "status" to status,
                    "planTier" to planTier,
                    "subscriptionStatus" to subscriptionStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMembers(orgId: String, uid: String): Flow<List<OrgMember>> =
        safeCollectionFlow("organizations/$orgId/members") {
            db.collection("organizations").document(orgId).collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(OrgMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun saveMember(orgId: String, memberUids: List<String>, member: OrgMember): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("members")
        val docRef = if (member.id.isBlank()) col.document() else col.document(member.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            if (member.id.isBlank()) {
                val payload = mapOf(
                    "orgId" to orgId,
                    "memberUids" to members,
                    "userId" to member.userId,
                    "displayName" to member.displayName.trim().take(120),
                    "email" to member.email.trim().take(160),
                    "roleCode" to member.roleCode,
                    "customRoleId" to member.customRoleId,
                    "department" to member.department.trim().take(100),
                    "jobTitle" to member.jobTitle.trim().take(120),
                    "branchId" to member.branchId,
                    "managerName" to member.managerName.trim().take(120),
                    "hireDate" to member.hireDate.take(32),
                    "phone" to member.phone.take(40),
                    "contractType" to member.contractType.take(60),
                    "salaryDzd" to member.salaryDzd.coerceAtLeast(0.0),
                    "status" to member.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "displayName" to member.displayName.trim().take(120),
                    "email" to member.email.trim().take(160),
                    "roleCode" to member.roleCode,
                    "customRoleId" to member.customRoleId,
                    "department" to member.department.trim().take(100),
                    "jobTitle" to member.jobTitle.trim().take(120),
                    "managerName" to member.managerName.trim().take(120),
                    "salaryDzd" to member.salaryDzd.coerceAtLeast(0.0),
                    "status" to member.status,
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

    fun observeRoles(orgId: String, uid: String): Flow<List<CustomRole>> =
        safeCollectionFlow("organizations/$orgId/roles") {
            db.collection("organizations").document(orgId).collection("roles")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(CustomRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun saveCustomRole(orgId: String, memberUids: List<String>, role: CustomRole): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("roles")
        val docRef = if (role.id.isBlank()) col.document() else col.document(role.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "name" to role.name.trim().take(80),
                "description" to role.description.trim().take(240),
                "allowedModules" to role.allowedModules.take(20),
                "canView" to role.canView,
                "canCreate" to role.canCreate,
                "canEdit" to role.canEdit,
                "canDelete" to role.canDelete,
                "canExport" to role.canExport,
                "canApprove" to role.canApprove,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (role.id.isBlank()) {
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

    fun observeBranches(orgId: String, uid: String): Flow<List<OrgBranch>> =
        safeCollectionFlow("organizations/$orgId/branches") {
            db.collection("organizations").document(orgId).collection("branches")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(OrgBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun saveBranch(orgId: String, memberUids: List<String>, branch: OrgBranch): Result<Unit> {
        val col = db.collection("organizations").document(orgId).collection("branches")
        val docRef = if (branch.id.isBlank()) col.document() else col.document(branch.id)
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mutableMapOf<String, Any>(
                "orgId" to orgId,
                "memberUids" to members,
                "name" to branch.name.trim().take(120),
                "city" to branch.city.trim().take(80),
                "address" to branch.address.trim().take(240),
                "phone" to branch.phone.trim().take(40),
                "managerName" to branch.managerName.trim().take(120),
                "status" to branch.status,
                "monthlyRevenueDzd" to branch.monthlyRevenueDzd.coerceAtLeast(0.0),
                "monthlyExpenseDzd" to branch.monthlyExpenseDzd.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (branch.id.isBlank()) {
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

    fun observeNotifications(orgId: String, uid: String): Flow<List<NotificationRecord>> =
        safeCollectionFlow("organizations/$orgId/notifications") {
            db.collection("organizations").document(orgId).collection("notifications")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(NotificationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun createNotification(
        orgId: String,
        memberUids: List<String>,
        title: String,
        body: String,
        category: String,
        targetModule: String,
        targetId: String? = null
    ): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId).collection("notifications").document()
        return try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mapOf(
                "orgId" to orgId,
                "memberUids" to members,
                "title" to title.take(160),
                "body" to body.take(500),
                "category" to category,
                "targetModule" to targetModule,
                "targetId" to targetId,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(orgId: String, notifId: String): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId).collection("notifications").document(notifId)
        return try {
            requireUid()
            docRef.update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(orgId: String, notifId: String): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId).collection("notifications").document(notifId)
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

    fun observeAuditLogs(orgId: String, uid: String): Flow<List<AuditLogEntry>> =
        safeCollectionFlow("organizations/$orgId/audit_logs") {
            db.collection("organizations").document(orgId).collection("audit_logs")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun appendAuditLog(
        orgId: String,
        memberUids: List<String>,
        actorName: String,
        action: String,
        entityType: String,
        entityId: String? = null,
        summary: String,
        oldValue: String? = null,
        newValue: String? = null
    ) {
        val docRef = db.collection("organizations").document(orgId).collection("audit_logs").document()
        try {
            val uid = requireUid()
            val members = (memberUids + uid).distinct()
            val payload = mapOf(
                "orgId" to orgId,
                "memberUids" to members,
                "actorUid" to uid,
                "actorName" to actorName.take(120),
                "action" to action.take(60),
                "entityType" to entityType.take(60),
                "entityId" to entityId,
                "summary" to summary.take(400),
                "oldValue" to oldValue?.take(200),
                "newValue" to newValue?.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
        }
    }
}
