package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.data.model.AppModule
import com.example.data.model.CustomRole
import com.example.data.model.OrgMember
import com.example.data.model.Organization
import com.example.data.model.PlatformConfig
import com.example.data.model.PublicDocVerification
import com.example.data.model.RbacAction
import com.example.data.model.RbacPolicy
import com.example.data.model.UserProfile
import com.example.data.repository.OperationsRepository
import com.example.data.repository.OrganizationRepository
import com.example.data.repository.PreferencesRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class RaedAppViewModel(
    private val orgRepo: OrganizationRepository,
    private val opsRepo: OperationsRepository,
    private val prefsRepo: PreferencesRepository,
    private val currentUser: FirebaseUser
) : ViewModel() {

    private val uid = currentUser.uid

    private val _isPlatformAdmin = MutableStateFlow(false)
    val isPlatformAdmin: StateFlow<Boolean> = _isPlatformAdmin.asStateFlow()

    private val _selectedOrgId = MutableStateFlow<String?>(null)

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _verificationResult = MutableStateFlow<UiState<PublicDocVerification?>?>(null)
    val verificationResult: StateFlow<UiState<PublicDocVerification?>?> = _verificationResult.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = orgRepo.observeUserProfile(uid)
        .catch { e ->
            if (e is CancellationException) {
                val fs = generateSequence<Throwable>(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null) throw e
            }
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val platformConfig: StateFlow<PlatformConfig> = orgRepo.observePlatformConfig()
        .catch { e ->
            if (e is CancellationException) {
                val fs = generateSequence<Throwable>(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null) throw e
            }
            emit(PlatformConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val organizationsState: StateFlow<UiState<List<Organization>>> = orgRepo.observeUserOrganizations(uid)
        .map<List<Organization>, UiState<List<Organization>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w("RaedAppVM", "Error observing organizations", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load organizations"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeOrganization: StateFlow<Organization?> = combine(
        organizationsState,
        _selectedOrgId,
        prefsRepo.activeOrgIdFlow
    ) { state, selected, saved ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        val targetId = selected ?: saved
        list.firstOrNull { it.id == targetId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _adminOrgs = MutableStateFlow<List<Organization>>(emptyList())
    val adminOrgs: StateFlow<List<Organization>> = _adminOrgs.asStateFlow()

    init {
        viewModelScope.launch {
            orgRepo.ensureUserProfile(currentUser)
            val isAdmin = orgRepo.checkPlatformAdmin(currentUser)
            _isPlatformAdmin.value = isAdmin
            if (isAdmin) {
                orgRepo.observeAllOrganizationsForAdmin()
                    .catch { e ->
                        if (e is CancellationException) {
                            val fs = generateSequence<Throwable>(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                            if (fs == null) throw e
                        }
                        Log.w("RaedAppVM", "Admin orgs stream error", e)
                    }
                    .collect { _adminOrgs.value = it }
            }
        }
    }

    fun clearError() {
        _actionError.value = null
    }

    fun selectOrganization(orgId: String) {
        _selectedOrgId.value = orgId
        viewModelScope.launch {
            prefsRepo.setActiveOrgId(orgId)
            orgRepo.updateUserPreferences(uid, activeOrgId = orgId)
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            orgRepo.updateUserPreferences(uid, languageCode = language.code)
        }
    }

    fun updateTheme(theme: AppThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(theme)
            orgRepo.updateUserPreferences(uid, themeCode = theme.code)
        }
    }

    fun updateProfile(displayName: String, jobTitle: String, phone: String, onDone: () -> Unit) {
        viewModelScope.launch {
            orgRepo.updateUserPreferences(
                uid = uid,
                displayName = displayName,
                jobTitle = jobTitle,
                phone = phone
            ).onSuccess { onDone() }
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun createOrganization(org: Organization, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val res = orgRepo.createOrganization(
                org = org,
                ownerDisplayName = currentUser.displayName ?: "Owner",
                ownerEmail = currentUser.email ?: ""
            )
            res.onSuccess { newId ->
                selectOrganization(newId)
                onCreated(newId)
            }.onFailure {
                _actionError.value = it.localizedMessage ?: "Failed to create organization"
            }
        }
    }

    fun updateOrganization(org: Organization, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            orgRepo.updateOrganization(org)
                .onSuccess { onDone() }
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun adminUpdateOrganization(orgId: String, status: String, planTier: String, subStatus: String) {
        viewModelScope.launch {
            orgRepo.adminUpdateOrganization(orgId, status, planTier, subStatus)
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun savePlatformConfig(config: PlatformConfig, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            orgRepo.savePlatformConfig(config)
                .onSuccess { onDone() }
                .onFailure { _actionError.value = it.localizedMessage }
        }
    }

    fun verifyDocument(tokenOrUrl: String) {
        viewModelScope.launch {
            _verificationResult.value = UiState.Loading
            opsRepo.verifyDocumentByToken(tokenOrUrl)
                .onSuccess { _verificationResult.value = UiState.Success(it) }
                .onFailure { _verificationResult.value = UiState.Error(it.localizedMessage ?: "Verification failed") }
        }
    }

    fun clearVerification() {
        _verificationResult.value = null
    }

    fun canUserAccess(
        activeOrg: Organization?,
        members: List<OrgMember>,
        roles: List<CustomRole>,
        module: AppModule,
        action: RbacAction
    ): Boolean {
        if (activeOrg == null) return false
        if (activeOrg.ownerId == uid) return true
        val member = members.firstOrNull { it.userId == uid || it.email.equals(currentUser.email, ignoreCase = true) }
        val roleCode = member?.roleCode ?: "OWNER"
        val customRole = member?.customRoleId?.let { cid -> roles.firstOrNull { it.id == cid } }
        return RbacPolicy.canAccess(roleCode, customRole, module, action)
    }
}
