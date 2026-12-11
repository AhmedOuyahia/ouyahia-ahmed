package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.DocumentExporter
import com.example.core.LocalAppLanguage
import com.example.data.model.AppModule
import com.example.data.model.CustomRole
import com.example.data.model.OrgBranch
import com.example.data.model.Organization
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HorizontalBreakdownCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.viewmodel.RaedAppViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndRbacScreen(
    activeOrg: Organization,
    userProfile: UserProfile?,
    platformConfig: PlatformConfig,
    themeMode: AppThemeMode,
    appVm: RaedAppViewModel,
    workspaceVm: WorkspaceViewModel,
    canEditOrg: Boolean,
    canManageUsers: Boolean,
    onCreateOrgClick: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val currentLang = LocalAppLanguage.current

    val branchesState by workspaceVm.branchesState.collectAsStateWithLifecycle()
    val rolesState by workspaceVm.rolesState.collectAsStateWithLifecycle()
    val membersState by workspaceVm.membersState.collectAsStateWithLifecycle()
    val auditState by workspaceVm.auditLogsState.collectAsStateWithLifecycle()

    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val roles = (rolesState as? UiState.Success)?.data.orEmpty()
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditState as? UiState.Success)?.data.orEmpty()

    var tabIndex by remember { mutableIntStateOf(0) }
    var editingBranch by remember { mutableStateOf<OrgBranch?>(null) }
    var editingRole by remember { mutableStateOf<CustomRole?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val tabs = listOf("الحساب والمظهر", "المؤسسة والضرائب", "الفروع", "الأدوار RBAC", "الاشتراك", "سجل التدقيق")

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(title) })
            }
        }

        if (!statusNotice.isNullOrBlank()) {
            Text(
                text = statusNotice ?: "",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        when (tabIndex) {
            // 0: Account, Language, Theme, Data Export
            0 -> {
                var displayName by remember(userProfile?.displayName) { mutableStateOf(userProfile?.displayName.orEmpty()) }
                var jobTitle by remember(userProfile?.jobTitle) { mutableStateOf(userProfile?.jobTitle.orEmpty()) }
                var phone by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone.orEmpty()) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("الملف الشخصي والتفضيلات", fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("المسمى الوظيفي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("الهاتف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = {
                                    appVm.updateProfile(displayName, jobTitle, phone) {
                                        statusNotice = "تم حفظ تفضيلات الملف الشخصي"
                                    }
                                }) { Text("حفظ الحساب") }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("اللغة واتجاه الواجهة (RTL / LTR)", fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppLanguage.entries.forEach { lang ->
                                        FilterChip(
                                            selected = currentLang == lang,
                                            onClick = { appVm.updateLanguage(lang) },
                                            label = { Text(lang.displayName) }
                                        )
                                    }
                                }
                                Text("المظهر (الوضع الفاتح / الداكن)", fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(AppThemeMode.LIGHT to "فاتح", AppThemeMode.DARK to "داكن", AppThemeMode.SYSTEM to "تلقائي")
                                        .forEach { (mode, lbl) ->
                                            FilterChip(
                                                selected = themeMode == mode,
                                                onClick = { appVm.updateTheme(mode) },
                                                label = { Text(lbl) }
                                            )
                                        }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onCreateOrgClick, modifier = Modifier.weight(1f)) {
                                Text("إنشاء مؤسسة جديدة")
                            }
                            OutlinedButton(
                                onClick = {
                                    val file = DocumentExporter.exportCsv(
                                        context,
                                        "${activeOrg.name}_Members",
                                        listOf("Name", "Email", "Role", "Department", "Status"),
                                        members.map { listOf(it.displayName, it.email, it.roleCode, it.department, it.status) }
                                    )
                                    DocumentExporter.shareExportedFile(context, file, "text/csv")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تصدير CSV")
                            }
                        }
                    }

                    item {
                        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                            Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // 1: Organization & Tax & Official Header/Footer
            1 -> {
                var orgName by remember(activeOrg.id) { mutableStateOf(activeOrg.name) }
                var taxRate by remember(activeOrg.id) { mutableStateOf(activeOrg.taxRatePercent.toString()) }
                var currency by remember(activeOrg.id) { mutableStateOf(activeOrg.currency) }
                var invoicePrefix by remember(activeOrg.id) { mutableStateOf(activeOrg.invoicePrefix) }
                var taxId by remember(activeOrg.id) { mutableStateOf(activeOrg.taxId) }
                var regNum by remember(activeOrg.id) { mutableStateOf(activeOrg.registrationNumber) }
                var headerNote by remember(activeOrg.id) { mutableStateOf(activeOrg.docHeaderNote) }
                var footerNote by remember(activeOrg.id) { mutableStateOf(activeOrg.docFooterNote) }
                var customLogoUri by remember(activeOrg.id) { mutableStateOf(activeOrg.customLogoUri) }

                val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) customLogoUri = uri.toString()
                }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("هوية المؤسسة وترويسة الوثائق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = orgName, onValueChange = { orgName = it }, label = { Text("اسم المؤسسة") }, enabled = canEditOrg, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = currency, onValueChange = { currency = it.uppercase() }, label = { Text("العملة") }, enabled = canEditOrg, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = taxRate, onValueChange = { taxRate = it }, label = { Text("الضريبة %") }, enabled = canEditOrg, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = regNum, onValueChange = { regNum = it }, label = { Text("السجل التجاري RC") }, enabled = canEditOrg, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = taxId, onValueChange = { taxId = it }, label = { Text("الرقم الضريبي NIF") }, enabled = canEditOrg, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = invoicePrefix, onValueChange = { invoicePrefix = it }, label = { Text("بادئة الفواتير") }, enabled = canEditOrg, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = headerNote, onValueChange = { headerNote = it }, label = { Text("ترويسة الوثائق الرسمية") }, enabled = canEditOrg, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = footerNote, onValueChange = { footerNote = it }, label = { Text("تذييل الوثائق الرسمية") }, enabled = canEditOrg, modifier = Modifier.fillMaxWidth())

                    if (canEditOrg) {
                        OutlinedButton(onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (!customLogoUri.isNullOrBlank()) "تغيير شعار المؤسسة ✓" else "رفع شعار المؤسسة")
                        }
                        Button(
                            onClick = {
                                appVm.updateOrganization(
                                    activeOrg.copy(
                                        name = orgName.trim().ifBlank { activeOrg.name },
                                        currency = currency.trim().ifBlank { "DZD" },
                                        taxRatePercent = taxRate.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 19.0,
                                        registrationNumber = regNum.trim(),
                                        taxId = taxId.trim(),
                                        invoicePrefix = invoicePrefix.trim().ifBlank { "INV" },
                                        docHeaderNote = headerNote.trim(),
                                        docFooterNote = footerNote.trim(),
                                        customLogoUri = customLogoUri
                                    )
                                ) { statusNotice = "تم تحديث إعدادات المؤسسة بنجاح" }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_org_settings_btn")
                        ) { Text("حفظ إعدادات المؤسسة") }
                    }
                }
            }

            // 2: Multi-Branch Management & Branch Comparison
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (canEditOrg) {
                        item {
                            Button(onClick = { editingBranch = OrgBranch() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة فرع جديد")
                            }
                        }
                    }
                    if (branches.isNotEmpty()) {
                        item {
                            HorizontalBreakdownCard(
                                title = "مقارنة إيرادات الفروع",
                                items = branches.map { it.name to it.monthlyRevenueDzd },
                                currency = activeOrg.currency
                            )
                        }
                    }
                    items(branches, key = { it.id }) { br ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(br.name, fontWeight = FontWeight.Bold)
                                    Text("${br.city} · المدير: ${br.managerName}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "إيراد شهري: ${formatMoney(br.monthlyRevenueDzd, activeOrg.currency)} | مصروف: ${formatMoney(br.monthlyExpenseDzd, activeOrg.currency)}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (canEditOrg) {
                                    TextButton(onClick = { editingBranch = br }) { Text("تعديل") }
                                }
                            }
                        }
                    }
                }
            }

            // 3: Custom RBAC Roles
            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (canManageUsers) {
                        item {
                            Button(onClick = { editingRole = CustomRole() }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.Security, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إنشاء دور وصلاحيات مخصصة")
                            }
                        }
                    }
                    if (roles.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Lock,
                                title = "تعمل الأدوار القياسية تلقائياً",
                                description = "يمكنك إضافة أدوار مخصصة للتحكم الدقيق في الوصول إلى الوحدات والعمليات (عرض، إنشاء، تعديل، حذف، تصدير، اعتماد)."
                            )
                        }
                    } else {
                        items(roles, key = { it.id }) { role ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(role.name, fontWeight = FontWeight.Bold)
                                        if (canManageUsers) TextButton(onClick = { editingRole = role }) { Text("تعديل") }
                                    }
                                    Text(role.description, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "الوحدات: ${if (role.allowedModules.isEmpty()) "الكل" else role.allowedModules.joinToString()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4: Subscription & Plans
            4 -> {
                val plans = listOf(
                    Triple("STARTER", platformConfig.starterPriceDzd, "مؤسسة واحدة · مؤشرات وأساسيات الفوترة"),
                    Triple("BUSINESS", platformConfig.businessPriceDzd, "فروع متعددة · مخزون ومشتريات متقدمة"),
                    Triple("PROFESSIONAL", platformConfig.proPriceDzd, "مساعد رائد الذكي · تقارير BI ومركز الوثائق QR"),
                    Triple("ENTERPRISE", platformConfig.enterprisePriceDzd, "صلاحيات مخصصة غير محدودة وتخصيص كامل")
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("الباقة الحالية: ${activeOrg.planTier}", fontWeight = FontWeight.Bold)
                                    Text("الحالة: ${activeOrg.subscriptionStatus} (إدارة مركزية)", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(activeOrg.subscriptionStatus, activeOrg.subscriptionStatus)
                            }
                        }
                    }
                    items(plans) { (tier, price, desc) ->
                        val isCurrent = activeOrg.planTier == tier
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tier, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("${formatMoney(price, "DZD")} / شهر", fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(desc, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // 5: Audit Logs
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (auditLogs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.History,
                                title = "سجل التدقيق الأمني",
                                description = "تُسجّل جميع العمليات الحساسة والتعديلات المالية والإدارية هنا تلقائياً."
                            )
                        }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${log.action} · ${log.entityType}", fontWeight = FontWeight.Bold)
                                        Text(log.actorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingBranch?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        var city by remember { mutableStateOf(target.city) }
        var manager by remember { mutableStateOf(target.managerName) }
        var revText by remember { mutableStateOf(target.monthlyRevenueDzd.toString()) }
        var expText by remember { mutableStateOf(target.monthlyExpenseDzd.toString()) }

        AlertDialog(
            onDismissRequest = { editingBranch = null },
            title = { Text("بيانات الفرع") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الفرع *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("مدير الفرع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = revText, onValueChange = { revText = it }, label = { Text("إيراد شهري") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = expText, onValueChange = { expText = it }, label = { Text("مصروف شهري") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    workspaceVm.saveBranch(
                        activeOrg.memberUids,
                        target.copy(
                            name = name.trim(),
                            city = city.trim(),
                            managerName = manager.trim(),
                            monthlyRevenueDzd = revText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            monthlyExpenseDzd = expText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        )
                    ) { editingBranch = null }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingBranch = null }) { Text("إلغاء") } }
        )
    }

    editingRole?.let { target ->
        var roleName by remember { mutableStateOf(target.name) }
        var desc by remember { mutableStateOf(target.description) }
        var modules by remember { mutableStateOf(target.allowedModules.toSet()) }
        var canView by remember { mutableStateOf(target.canView) }
        var canCreate by remember { mutableStateOf(target.canCreate) }
        var canEdit by remember { mutableStateOf(target.canEdit) }
        var canDelete by remember { mutableStateOf(target.canDelete) }
        var canExport by remember { mutableStateOf(target.canExport) }
        var canApprove by remember { mutableStateOf(target.canApprove) }

        AlertDialog(
            onDismissRequest = { editingRole = null },
            title = { Text("تحرير الدور المخصص RBAC") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roleName, onValueChange = { roleName = it }, label = { Text("اسم الدور *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") }, modifier = Modifier.fillMaxWidth())
                    Text("الوحدات المسموحة:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppModule.entries.forEach { mod ->
                            val selected = mod.key in modules
                            FilterChip(
                                selected = selected,
                                onClick = { modules = if (selected) modules - mod.key else modules + mod.key },
                                label = { Text(mod.key) }
                            )
                        }
                    }
                    Text("العمليات المسموحة:", style = MaterialTheme.typography.labelMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canView, { canView = it }); Text("عرض") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canCreate, { canCreate = it }); Text("إنشاء") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canEdit, { canEdit = it }); Text("تعديل") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canDelete, { canDelete = it }); Text("حذف") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canExport, { canExport = it }); Text("تصدير") }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canApprove, { canApprove = it }); Text("موافقة / اعتماد") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (roleName.isBlank()) return@Button
                    workspaceVm.saveCustomRole(
                        activeOrg.memberUids,
                        target.copy(
                            name = roleName.trim(),
                            description = desc.trim(),
                            allowedModules = modules.toList(),
                            canView = canView,
                            canCreate = canCreate,
                            canEdit = canEdit,
                            canDelete = canDelete,
                            canExport = canExport,
                            canApprove = canApprove
                        )
                    ) { editingRole = null }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingRole = null }) { Text("إلغاء") } }
        )
    }
}
