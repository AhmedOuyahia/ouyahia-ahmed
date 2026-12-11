package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.configureAppCheck
import com.example.data.model.AppModule
import com.example.data.model.PublicDocVerification
import com.example.data.model.RbacAction
import com.example.data.repository.AuthRepository
import com.example.data.repository.OperationsRepository
import com.example.data.repository.OrganizationRepository
import com.example.data.repository.PreferencesRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RaedAdaptiveShell
import com.example.ui.components.RaedDestination
import com.example.ui.components.RaedLogoImage
import com.example.ui.components.StatusBadge
import com.example.ui.screens.CrmScreen
import com.example.ui.screens.DocumentCenterScreen
import com.example.ui.screens.ExecutiveDashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HrScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.OrgSetupScreen
import com.example.ui.screens.ProcurementScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.PublicLandingAndAuthScreen
import com.example.ui.screens.RaedAiScreen
import com.example.ui.screens.ReportsAndBiScreen
import com.example.ui.screens.SettingsAndRbacScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.screens.UniversalSearchSheet
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedTheme
import com.example.ui.viewmodel.RaedAiViewModel
import com.example.ui.viewmodel.RaedAppViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val deepLinkVerifyToken = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Must run BEFORE setContent and BEFORE any Firebase SDK / ViewModel initialization
        configureAppCheck(this, intent)
        extractVerifyToken(intent)

        setContent {
            RaedRootApp(
                pendingVerifyToken = deepLinkVerifyToken.value,
                onConsumeVerifyToken = { deepLinkVerifyToken.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractVerifyToken(intent)
    }

    private fun extractVerifyToken(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "raed" && data.host == "verify") {
            val token = data.getQueryParameter("token")
            if (!token.isNullOrBlank()) {
                deepLinkVerifyToken.value = token
            }
        }
    }
}

@Composable
private fun RaedRootApp(
    pendingVerifyToken: String?,
    onConsumeVerifyToken: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember { PreferencesRepository(context.applicationContext) }
    val authRepo = remember { AuthRepository(Firebase.auth) }
    val opsRepo = remember { OperationsRepository(context.applicationContext) }

    val authUser by authRepo.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val storedLang by prefsRepo.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.AR)
    val storedTheme by prefsRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)

    // Attempt silent Credential Manager auto-login once on launch if signed out
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            authRepo.attemptAutoSignIn(context)
        }
    }

    // Public QR verification state when deep-linked while unauthenticated
    var publicVerifyResult by remember { mutableStateOf<Result<PublicDocVerification?>?>(null) }
    LaunchedEffect(pendingVerifyToken, authUser) {
        if (authUser == null && !pendingVerifyToken.isNullOrBlank()) {
            publicVerifyResult = opsRepo.verifyDocumentByToken(pendingVerifyToken)
        }
    }

    RaedTheme(themeMode = storedTheme, language = storedLang) {
        val user = authUser
        if (user == null) {
            PublicLandingAndAuthScreen(
                authRepo = authRepo,
                themeMode = storedTheme,
                onChangeLanguage = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
                onToggleTheme = { mode -> scope.launch { prefsRepo.setThemeMode(mode) } },
                onAuthSuccess = {}
            )

            if (publicVerifyResult != null && !pendingVerifyToken.isNullOrBlank()) {
                PublicDeepLinkVerificationDialog(
                    token = pendingVerifyToken,
                    result = publicVerifyResult,
                    onDismiss = {
                        publicVerifyResult = null
                        onConsumeVerifyToken()
                    }
                )
            }
        } else {
            key(user.uid) {
                AuthenticatedRaedShell(
                    user = user,
                    authRepo = authRepo,
                    prefsRepo = prefsRepo,
                    pendingVerifyToken = pendingVerifyToken,
                    onConsumeVerifyToken = onConsumeVerifyToken
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedRaedShell(
    user: FirebaseUser,
    authRepo: AuthRepository,
    prefsRepo: PreferencesRepository,
    pendingVerifyToken: String?,
    onConsumeVerifyToken: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val appVm: RaedAppViewModel = viewModel(
        key = "app_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                RaedAppViewModel(
                    orgRepo = OrganizationRepository(appCtx),
                    opsRepo = OperationsRepository(appCtx),
                    prefsRepo = prefsRepo,
                    currentUser = user
                )
            }
        }
    )

    val organizationsState by appVm.organizationsState.collectAsStateWithLifecycle()
    val activeOrg by appVm.activeOrganization.collectAsStateWithLifecycle()
    val userProfile by appVm.userProfile.collectAsStateWithLifecycle()
    val platformConfig by appVm.platformConfig.collectAsStateWithLifecycle()
    val isPlatformAdmin by appVm.isPlatformAdmin.collectAsStateWithLifecycle()
    val actionError by appVm.actionError.collectAsStateWithLifecycle()

    val themeMode by prefsRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
    var selectedDestination by remember { mutableStateOf(RaedDestination.DASHBOARD) }
    var showCreateOrg by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pendingVerifyToken) {
        if (!pendingVerifyToken.isNullOrBlank()) {
            selectedDestination = RaedDestination.DOCUMENTS
        }
    }

    LaunchedEffect(actionError) {
        val msg = actionError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            appVm.clearError()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
        when (val orgs = organizationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RaedLogoImage(height = 42.dp)
                        CircularProgressIndicator()
                        Text("جاري تحميل مساحة عملك المؤسسية...")
                    }
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Filled.Business,
                        title = "تعذر الاتصال ببيانات المؤسسة",
                        description = orgs.message,
                        actionLabel = "إعادة المحاولة",
                        onAction = { showCreateOrg = false }
                    )
                }
            }

            is UiState.Success -> {
                val orgList = orgs.data
                val currentOrg = activeOrg
                if (orgList.isEmpty() || currentOrg == null || showCreateOrg) {
                    BackHandler(enabled = showCreateOrg && currentOrg != null) {
                        showCreateOrg = false
                    }
                    OrgSetupScreen(
                        defaultEmail = user.email.orEmpty(),
                        canCancel = orgList.isNotEmpty(),
                        onCancel = { showCreateOrg = false },
                        onCreateOrg = { newOrg ->
                            appVm.createOrganization(newOrg) {
                                showCreateOrg = false
                                selectedDestination = RaedDestination.DASHBOARD
                            }
                        }
                    )
                } else {
                    val workspaceVm: WorkspaceViewModel = viewModel(
                        key = "ws_${user.uid}_${currentOrg.id}",
                        factory = viewModelFactory {
                            initializer {
                                val appCtx = context.applicationContext
                                WorkspaceViewModel(
                                    orgId = currentOrg.id,
                                    currentUid = user.uid,
                                    currentUserName = userProfile?.displayName?.ifBlank { null }
                                        ?: user.displayName ?: user.email ?: "RAED User",
                                    orgRepo = OrganizationRepository(appCtx),
                                    opsRepo = OperationsRepository(appCtx)
                                )
                            }
                        }
                    )
                    val aiVm: RaedAiViewModel = viewModel(key = "ai_${user.uid}_${currentOrg.id}")

                    val membersState by workspaceVm.membersState.collectAsStateWithLifecycle()
                    val rolesState by workspaceVm.rolesState.collectAsStateWithLifecycle()
                    val notificationsState by workspaceVm.notificationsState.collectAsStateWithLifecycle()
                    val feedbackMessage by workspaceVm.feedbackMessage.collectAsStateWithLifecycle()

                    val members = (membersState as? UiState.Success)?.data.orEmpty()
                    val roles = (rolesState as? UiState.Success)?.data.orEmpty()
                    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
                    val unreadCount = notifications.count { !it.readFlag }

                    LaunchedEffect(feedbackMessage) {
                        val msg = feedbackMessage
                        if (!msg.isNullOrBlank()) {
                            snackbarHostState.showSnackbar(msg)
                            workspaceVm.clearFeedback()
                        }
                    }

                    BackHandler(enabled = selectedDestination != RaedDestination.DASHBOARD) {
                        selectedDestination = RaedDestination.DASHBOARD
                    }

                    val canView: (AppModule) -> Boolean = { mod ->
                        appVm.canUserAccess(currentOrg, members, roles, mod, RbacAction.VIEW)
                    }
                    val canCreate: (AppModule) -> Boolean = { mod ->
                        appVm.canUserAccess(currentOrg, members, roles, mod, RbacAction.CREATE)
                    }
                    val canEdit: (AppModule) -> Boolean = { mod ->
                        appVm.canUserAccess(currentOrg, members, roles, mod, RbacAction.EDIT)
                    }
                    val canDelete: (AppModule) -> Boolean = { mod ->
                        appVm.canUserAccess(currentOrg, members, roles, mod, RbacAction.DELETE)
                    }
                    val canExport: (AppModule) -> Boolean = { mod ->
                        appVm.canUserAccess(currentOrg, members, roles, mod, RbacAction.EXPORT)
                    }
                    val canApprove: (AppModule) -> Boolean = { mod ->
                        appVm.canUserAccess(currentOrg, members, roles, mod, RbacAction.APPROVE)
                    }

                    RaedAdaptiveShell(
                        activeOrg = currentOrg,
                        organizations = orgList,
                        selectedDestination = selectedDestination,
                        isPlatformAdmin = isPlatformAdmin,
                        unreadNotificationsCount = unreadCount,
                        themeMode = themeMode,
                        userName = userProfile?.displayName?.ifBlank { null } ?: user.displayName ?: "User",
                        userEmail = user.email.orEmpty(),
                        canAccessModule = canView,
                        onSelectDestination = { selectedDestination = it },
                        onSelectOrganization = { orgId ->
                            appVm.selectOrganization(orgId)
                            selectedDestination = RaedDestination.DASHBOARD
                        },
                        onCreateOrganizationClick = { showCreateOrg = true },
                        onOpenSearch = { showSearchSheet = true },
                        onOpenNotifications = { showNotificationsSheet = true },
                        onChangeLanguage = { lang -> appVm.updateLanguage(lang) },
                        onToggleTheme = { mode -> appVm.updateTheme(mode) },
                        onSignOut = {
                            scope.launch { authRepo.signOut(context) }
                        }
                    ) {
                        when (selectedDestination) {
                            RaedDestination.DASHBOARD -> ExecutiveDashboardScreen(
                                activeOrg = currentOrg,
                                platformConfig = platformConfig,
                                workspaceVm = workspaceVm,
                                onNavigate = { selectedDestination = it }
                            )
                            RaedDestination.FINANCE -> FinanceScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                canCreate = canCreate(AppModule.FINANCE),
                                canExport = canExport(AppModule.FINANCE),
                                onOpenDocumentCenter = { selectedDestination = RaedDestination.DOCUMENTS }
                            )
                            RaedDestination.CRM -> CrmScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                canCreate = canCreate(AppModule.CRM),
                                canEdit = canEdit(AppModule.CRM)
                            )
                            RaedDestination.PROCUREMENT -> ProcurementScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                canCreate = canCreate(AppModule.PROCUREMENT),
                                canApprove = canApprove(AppModule.PROCUREMENT)
                            )
                            RaedDestination.INVENTORY -> InventoryScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                canCreate = canCreate(AppModule.INVENTORY),
                                canEdit = canEdit(AppModule.INVENTORY),
                                canDelete = canDelete(AppModule.INVENTORY)
                            )
                            RaedDestination.HR -> HrScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                currentUserName = userProfile?.displayName ?: user.displayName ?: "Manager",
                                canCreate = canCreate(AppModule.HR),
                                canEdit = canEdit(AppModule.HR),
                                canApprove = canApprove(AppModule.HR),
                                canViewSalaries = canApprove(AppModule.HR) || currentOrg.ownerId == user.uid
                            )
                            RaedDestination.PROJECTS -> ProjectsScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                canCreate = canCreate(AppModule.PROJECTS),
                                canEdit = canEdit(AppModule.PROJECTS),
                                canDelete = canDelete(AppModule.PROJECTS)
                            )
                            RaedDestination.DOCUMENTS -> DocumentCenterScreen(
                                activeOrg = currentOrg,
                                appVm = appVm,
                                workspaceVm = workspaceVm,
                                canCreate = canCreate(AppModule.DOCUMENTS),
                                canEdit = canEdit(AppModule.DOCUMENTS),
                                canExport = canExport(AppModule.DOCUMENTS),
                                initialVerifyToken = pendingVerifyToken,
                                onConsumeVerifyToken = onConsumeVerifyToken
                            )
                            RaedDestination.REPORTS -> ReportsAndBiScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                canExport = canExport(AppModule.REPORTS)
                            )
                            RaedDestination.RAED_AI -> RaedAiScreen(
                                activeOrg = currentOrg,
                                workspaceVm = workspaceVm,
                                aiVm = aiVm
                            )
                            RaedDestination.SETTINGS -> SettingsAndRbacScreen(
                                activeOrg = currentOrg,
                                userProfile = userProfile,
                                platformConfig = platformConfig,
                                themeMode = themeMode,
                                appVm = appVm,
                                workspaceVm = workspaceVm,
                                canEditOrg = canEdit(AppModule.SETTINGS),
                                canManageUsers = canApprove(AppModule.SETTINGS) || currentOrg.ownerId == user.uid,
                                onCreateOrgClick = { showCreateOrg = true },
                                onSignOut = { scope.launch { authRepo.signOut(context) } }
                            )
                            RaedDestination.SUPER_ADMIN -> {
                                if (isPlatformAdmin) {
                                    SuperAdminScreen(appVm = appVm)
                                } else {
                                    ExecutiveDashboardScreen(
                                        activeOrg = currentOrg,
                                        platformConfig = platformConfig,
                                        workspaceVm = workspaceVm,
                                        onNavigate = { selectedDestination = it }
                                    )
                                }
                            }
                        }
                    }

                    if (showSearchSheet) {
                        UniversalSearchSheet(
                            workspaceVm = workspaceVm,
                            canAccessModule = canView,
                            onNavigate = { selectedDestination = it },
                            onDismiss = { showSearchSheet = false }
                        )
                    }
                    if (showNotificationsSheet) {
                        NotificationsSheet(
                            workspaceVm = workspaceVm,
                            onNavigate = { selectedDestination = it },
                            onDismiss = { showNotificationsSheet = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicDeepLinkVerificationDialog(
    token: String,
    result: Result<PublicDocVerification?>?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("التحقق من أصالة الوثيقة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RaedLogoImage(height = 24.dp)
                Text("الرمز: $token", style = MaterialTheme.typography.labelMedium)
                val data = result?.getOrNull()
                val err = result?.exceptionOrNull()
                when {
                    err != null -> Text(err.localizedMessage ?: "تعذر التحقق", color = RaedError)
                    data == null -> Text("لم يتم العثور على وثيقة صالحة لهذا الرمز.", color = RaedError)
                    else -> {
                        Surface(
                            color = (if (data.status == "VALID") RaedSuccess else RaedError).copy(alpha = 0.12f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusBadge(data.status, data.status)
                                Text("المؤسسة: ${data.orgName}", fontWeight = FontWeight.Bold)
                                Text("النوع: ${data.docType}")
                                Text("المرجع: ${data.refNumber}")
                                Text("تاريخ الإصدار: ${data.issuedDateLabel}")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
