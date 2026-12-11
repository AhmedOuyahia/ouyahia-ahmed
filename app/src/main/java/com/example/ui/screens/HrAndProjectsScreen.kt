package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceRecord
import com.example.data.model.OrgMember
import com.example.data.model.Organization
import com.example.data.model.ProjectRecord
import com.example.data.model.TaskRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedWarning
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HrScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    currentUserName: String,
    canCreate: Boolean,
    canEdit: Boolean,
    canApprove: Boolean,
    canViewSalaries: Boolean
) {
    val membersState by workspaceVm.membersState.collectAsStateWithLifecycle()
    val attendanceState by workspaceVm.attendanceState.collectAsStateWithLifecycle()

    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var editingMember by remember { mutableStateOf<OrgMember?>(null) }
    var addingAttendance by remember { mutableStateOf<AttendanceRecord?>(null) }

    val payrollTotal = members.filter { it.status == "ACTIVE" }.sumOf { it.salaryDzd }
    val pendingLeaves = attendance.count { it.recordType == "LEAVE_REQUEST" && it.status == "PENDING" }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) {
                            editingMember = OrgMember()
                        } else {
                            addingAttendance = AttendanceRecord(
                                employeeName = currentUserName,
                                dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            )
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("hr_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add HR Record")
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "إجمالي الموظفين",
                    value = members.size.toString(),
                    subtitle = if (canViewSalaries) "كتلة الرواتب: ${formatMoney(payrollTotal, activeOrg.currency)}" else "الأقسام والهيكل التنظيمي",
                    icon = Icons.Filled.Badge,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "طلبات الإجازات المعلقة",
                    value = pendingLeaves.toString(),
                    subtitle = "${attendance.size} سجل حضور وإجازة",
                    icon = Icons.Filled.EventAvailable,
                    accentColor = if (pendingLeaves > 0) RaedWarning else RaedSuccess,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("ملفات الموظفين (${members.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الحضور والإجازات (${attendance.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("بحث بالاسم، القسم أو المسمى الوظيفي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                val filtered = members.filter {
                    search.isBlank() || it.displayName.contains(search, true) ||
                        it.department.contains(search, true) || it.jobTitle.contains(search, true)
                }
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Badge,
                        title = "لا يوجد موظفون مطابقون",
                        description = "أضف ملفات الموظفين والأقسام والمسميات الوظيفية والعقود.",
                        actionLabel = if (canCreate) "إضافة موظف" else null,
                        onAction = if (canCreate) ({ editingMember = OrgMember() }) else null
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { m ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.displayName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${m.jobTitle.ifBlank { m.roleCode }} · ${m.department} · ${m.contractType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(m.roleCode, m.status)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (canViewSalaries) {
                                                "الراتب: ${formatMoney(m.salaryDzd, activeOrg.currency)} · المدير: ${m.managerName.ifBlank { "-" }}"
                                            } else {
                                                "المدير: ${m.managerName.ifBlank { "-" }} · ${m.email}"
                                            },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        if (canEdit) {
                                            TextButton(onClick = { editingMember = m }) { Text("تعديل") }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            } else {
                if (attendance.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.EventAvailable,
                        title = "لا توجد سجلات حضور أو إجازات",
                        description = "سجّل الحضور اليومي أو قدّم طلبات الإجازات لاعتمادها من الإدارة.",
                        actionLabel = if (canCreate) "تسجيل حضور / طلب إجازة" else null,
                        onAction = if (canCreate) ({
                            addingAttendance = AttendanceRecord(
                                employeeName = currentUserName,
                                dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            )
                        }) else null
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(attendance, key = { it.id }) { rec ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${rec.employeeName} — ${rec.recordType}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "${rec.dateLabel} · ${rec.notes ?: "-"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(rec.status, rec.status)
                                    }
                                    if (canApprove && rec.status == "PENDING") {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = {
                                                workspaceVm.saveAttendance(
                                                    activeOrg.memberUids,
                                                    rec.copy(status = "APPROVED", approvedByName = currentUserName)
                                                )
                                            }) { Text("موافقة") }
                                            OutlinedButton(onClick = {
                                                workspaceVm.saveAttendance(
                                                    activeOrg.memberUids,
                                                    rec.copy(status = "REJECTED", approvedByName = currentUserName)
                                                )
                                            }) { Text("رفض") }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    editingMember?.let { target ->
        MemberEditDialog(
            initial = target,
            canViewSalaries = canViewSalaries,
            onDismiss = { editingMember = null },
            onSave = { updated ->
                workspaceVm.saveMember(activeOrg.memberUids, updated) { editingMember = null }
            }
        )
    }

    addingAttendance?.let { target ->
        AttendanceCreateDialog(
            initial = target,
            onDismiss = { addingAttendance = null },
            onSave = { created ->
                workspaceVm.saveAttendance(activeOrg.memberUids, created) { addingAttendance = null }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberEditDialog(
    initial: OrgMember,
    canViewSalaries: Boolean,
    onDismiss: () -> Unit,
    onSave: (OrgMember) -> Unit
) {
    var name by remember { mutableStateOf(initial.displayName) }
    var email by remember { mutableStateOf(initial.email) }
    var department by remember { mutableStateOf(initial.department) }
    var jobTitle by remember { mutableStateOf(initial.jobTitle) }
    var manager by remember { mutableStateOf(initial.managerName) }
    var contractType by remember { mutableStateOf(initial.contractType) }
    var roleCode by remember { mutableStateOf(initial.roleCode) }
    var salaryText by remember { mutableStateOf(initial.salaryDzd.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "إضافة ملف موظف" else "تعديل ملف الموظف") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("الاسم الكامل *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("القسم") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("المسمى الوظيفي") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("المدير المباشر") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = contractType, onValueChange = { contractType = it }, label = { Text("نوع العقد") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("OWNER", "GENERAL_MANAGER", "FINANCE_MANAGER", "SALES_MANAGER", "HR_MANAGER", "EMPLOYEE").forEach { rc ->
                        FilterChip(selected = roleCode == rc, onClick = { roleCode = rc }, label = { Text(rc) })
                    }
                }
                if (canViewSalaries) {
                    OutlinedTextField(value = salaryText, onValueChange = { salaryText = it }, label = { Text("الراتب الشهري") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (!error.isNullOrBlank()) Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank() || email.isBlank()) {
                    error = "الاسم والبريد الإلكتروني مطلوبان"
                    return@Button
                }
                onSave(
                    initial.copy(
                        displayName = name.trim(),
                        email = email.trim(),
                        department = department.trim().ifBlank { "Operations" },
                        jobTitle = jobTitle.trim(),
                        managerName = manager.trim(),
                        contractType = contractType.trim().ifBlank { "CDI" },
                        roleCode = roleCode,
                        salaryDzd = if (canViewSalaries) salaryText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: initial.salaryDzd else initial.salaryDzd
                    )
                )
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceCreateDialog(
    initial: AttendanceRecord,
    onDismiss: () -> Unit,
    onSave: (AttendanceRecord) -> Unit
) {
    var employeeName by remember { mutableStateOf(initial.employeeName) }
    var recType by remember { mutableStateOf(initial.recordType) }
    var dateLabel by remember { mutableStateOf(initial.dateLabel) }
    var notes by remember { mutableStateOf(initial.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل الحضور / طلب إجازة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = employeeName, onValueChange = { employeeName = it }, label = { Text("اسم الموظف *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CHECK_IN" to "تسجيل دخول", "CHECK_OUT" to "تسجيل خروج", "LEAVE_REQUEST" to "طلب إجازة").forEach { (code, lbl) ->
                        FilterChip(selected = recType == code, onClick = { recType = code }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("التاريخ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات / سبب الإجازة") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                if (employeeName.isBlank()) return@Button
                val status = if (recType == "LEAVE_REQUEST") "PENDING" else "PRESENT"
                onSave(
                    initial.copy(
                        employeeName = employeeName.trim(),
                        recordType = recType,
                        status = status,
                        dateLabel = dateLabel.trim(),
                        notes = notes.trim().ifBlank { null }
                    )
                )
            }) { Text("إرسال") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    canCreate: Boolean,
    canEdit: Boolean,
    canDelete: Boolean
) {
    val projectsState by workspaceVm.projectsState.collectAsStateWithLifecycle()
    val tasksState by workspaceVm.tasksState.collectAsStateWithLifecycle()

    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Projects, 1 = Tasks
    var taskViewMode by remember { mutableStateOf("KANBAN") } // KANBAN, LIST, CALENDAR
    var selectedProjectFilter by remember { mutableStateOf<String?>(null) }

    var editingProject by remember { mutableStateOf<ProjectRecord?>(null) }
    var editingTask by remember { mutableStateOf<TaskRecord?>(null) }

    val now = System.currentTimeMillis()
    val overdueCount = tasks.count { it.status != "DONE" && it.dueDateMillis < now }
    val doneCount = tasks.count { it.status == "DONE" }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) {
                            editingProject = ProjectRecord()
                        } else {
                            editingTask = TaskRecord(projectId = selectedProjectFilter ?: projects.firstOrNull()?.id.orEmpty())
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("projects_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Project or Task")
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "المشاريع النشطة",
                    value = projects.count { it.status == "ACTIVE" }.toString(),
                    subtitle = "الإجمالي: ${projects.size} مشروع",
                    icon = Icons.Filled.WorkOutline,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "المهام المكتملة / المتأخرة",
                    value = "$doneCount / $overdueCount",
                    subtitle = "من أصل ${tasks.size} مهمة",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = if (overdueCount > 0) RaedError else RaedSuccess,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("المشاريع (${projects.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("لوحة المهام (${tasks.size})") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
                if (projects.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.WorkOutline,
                        title = "لا توجد مشاريع مسجلة",
                        description = "أنشئ مشاريعك مع الميزانية والأهداف وتابع تقدم المهام المرتبطة بها.",
                        actionLabel = if (canCreate) "إنشاء مشروع" else null,
                        onAction = if (canCreate) ({ editingProject = ProjectRecord() }) else null
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(projects, key = { it.id }) { p ->
                            val projTasks = tasks.filter { it.projectId == p.id }
                            val computedProgress = if (projTasks.isNotEmpty()) {
                                (projTasks.count { it.status == "DONE" } * 100) / projTasks.size
                            } else p.progressPercent
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${p.goal} · المدير: ${p.managerName.ifBlank { "-" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(p.status, if (p.status == "COMPLETED") "SUCCESS" else "INFO")
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { (computedProgress / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "التقدم: $computedProgress% · الميزانية: ${formatMoney(p.budgetDzd, activeOrg.currency)}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Row {
                                            TextButton(onClick = {
                                                selectedProjectFilter = p.id
                                                selectedTab = 1
                                            }) { Text("المهام (${projTasks.size})") }
                                            if (canEdit) {
                                                IconButton(onClick = { editingProject = p }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Project")
                                                }
                                            }
                                            if (canDelete) {
                                                IconButton(onClick = {
                                                    workspaceVm.deleteEntity("projects", p.id, activeOrg.memberUids)
                                                }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Project", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = taskViewMode == "KANBAN",
                            onClick = { taskViewMode = "KANBAN" },
                            leadingIcon = { Icon(Icons.Filled.ViewColumn, contentDescription = null) },
                            label = { Text("كانبان") }
                        )
                        FilterChip(
                            selected = taskViewMode == "LIST",
                            onClick = { taskViewMode = "LIST" },
                            leadingIcon = { Icon(Icons.Filled.ViewList, contentDescription = null) },
                            label = { Text("قائمة") }
                        )
                        FilterChip(
                            selected = taskViewMode == "CALENDAR",
                            onClick = { taskViewMode = "CALENDAR" },
                            leadingIcon = { Icon(Icons.Filled.CalendarToday, contentDescription = null) },
                            label = { Text("التقويم") }
                        )
                    }
                    if (selectedProjectFilter != null) {
                        TextButton(onClick = { selectedProjectFilter = null }) { Text("كل المشاريع") }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                val filteredTasks = tasks.filter { selectedProjectFilter == null || it.projectId == selectedProjectFilter }
                if (filteredTasks.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.CheckCircle,
                        title = "لا توجد مهام مسجلة",
                        description = "أضف المهام ووزّعها على الفريق عبر لوحة كانبان أو العرض الزمني.",
                        actionLabel = if (canCreate) "إضافة مهمة" else null,
                        onAction = if (canCreate) ({
                            editingTask = TaskRecord(projectId = selectedProjectFilter ?: projects.firstOrNull()?.id.orEmpty())
                        }) else null
                    )
                } else {
                    when (taskViewMode) {
                        "KANBAN" -> {
                            val columns = listOf("TODO" to "للإنجاز", "IN_PROGRESS" to "قيد التنفيذ", "REVIEW" to "مراجعة", "DONE" to "مكتملة")
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                columns.forEach { (statusCode, colTitle) ->
                                    val colTasks = filteredTasks.filter { it.status == statusCode }
                                    Card(
                                        shape = MaterialTheme.shapes.large,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                        modifier = Modifier.width(268.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .padding(12.dp)
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(colTitle, fontWeight = FontWeight.Bold)
                                                StatusBadge("${colTasks.size}", statusCode)
                                            }
                                            colTasks.forEach { task ->
                                                TaskItemCard(
                                                    task = task,
                                                    now = now,
                                                    canEdit = canEdit,
                                                    onAdvance = { next ->
                                                        workspaceVm.saveTask(activeOrg.memberUids, task.copy(status = next))
                                                    },
                                                    onEdit = { editingTask = task }
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(60.dp))
                                        }
                                    }
                                }
                            }
                        }

                        "CALENDAR" -> {
                            val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
                            val grouped = filteredTasks.sortedBy { it.dueDateMillis }.groupBy { dateFmt.format(Date(it.dueDateMillis)) }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                grouped.forEach { (dayLabel, dayTasks) ->
                                    item(key = "hdr_$dayLabel") {
                                        Text(
                                            text = "تاريخ الاستحقاق: $dayLabel",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    items(dayTasks, key = { it.id }) { task ->
                                        TaskItemCard(
                                            task = task,
                                            now = now,
                                            canEdit = canEdit,
                                            onAdvance = { next -> workspaceVm.saveTask(activeOrg.memberUids, task.copy(status = next)) },
                                            onEdit = { editingTask = task }
                                        )
                                    }
                                }
                                item { Spacer(modifier = Modifier.height(80.dp)) }
                            }
                        }

                        else -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(filteredTasks.sortedBy { it.dueDateMillis }, key = { it.id }) { task ->
                                    TaskItemCard(
                                        task = task,
                                        now = now,
                                        canEdit = canEdit,
                                        onAdvance = { next -> workspaceVm.saveTask(activeOrg.memberUids, task.copy(status = next)) },
                                        onEdit = { editingTask = task }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(80.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProject?.let { target ->
        var name by remember { mutableStateOf(target.name) }
        var goal by remember { mutableStateOf(target.goal) }
        var manager by remember { mutableStateOf(target.managerName) }
        var budgetText by remember { mutableStateOf(target.budgetDzd.toString()) }
        var status by remember { mutableStateOf(target.status) }
        AlertDialog(
            onDismissRequest = { editingProject = null },
            title = { Text(if (target.id.isBlank()) "إنشاء مشروع جديد" else "تعديل المشروع") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المشروع *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("الهدف والوصف") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("مدير المشروع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = budgetText, onValueChange = { budgetText = it }, label = { Text("الميزانية (${activeOrg.currency})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ACTIVE", "ON_HOLD", "COMPLETED").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    workspaceVm.saveProject(
                        activeOrg.memberUids,
                        target.copy(
                            name = name.trim(),
                            goal = goal.trim(),
                            managerName = manager.trim(),
                            budgetDzd = budgetText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            status = status
                        )
                    ) { editingProject = null }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingProject = null }) { Text("إلغاء") } }
        )
    }

    editingTask?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var assignee by remember { mutableStateOf(target.assigneeName) }
        var priority by remember { mutableStateOf(target.priority) }
        var status by remember { mutableStateOf(target.status) }
        var comments by remember { mutableStateOf(target.commentsSummary ?: "") }
        var daysOffsetText by remember { mutableStateOf("3") }

        AlertDialog(
            onDismissRequest = { editingTask = null },
            title = { Text(if (target.id.isBlank()) "إضافة مهمة جديدة" else "تعديل المهمة") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المهمة *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = assignee, onValueChange = { assignee = it }, label = { Text("المكلف بالتنفيذ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH", "URGENT").forEach { pr ->
                            FilterChip(selected = priority == pr, onClick = { priority = pr }, label = { Text(pr) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TODO", "IN_PROGRESS", "REVIEW", "DONE").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    if (target.id.isBlank()) {
                        OutlinedTextField(value = daysOffsetText, onValueChange = { daysOffsetText = it }, label = { Text("الاستحقاق خلال (أيام)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = comments, onValueChange = { comments = it }, label = { Text("التعليقات والملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank()) return@Button
                    val due = if (target.id.isBlank()) {
                        val days = daysOffsetText.toLongOrNull() ?: 3L
                        System.currentTimeMillis() + days * 86_400_000L
                    } else target.dueDateMillis
                    workspaceVm.saveTask(
                        activeOrg.memberUids,
                        target.copy(
                            title = title.trim(),
                            assigneeName = assignee.trim(),
                            priority = priority,
                            status = status,
                            dueDateMillis = due,
                            commentsSummary = comments.trim().ifBlank { null }
                        )
                    ) { editingTask = null }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingTask = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: TaskRecord,
    now: Long,
    canEdit: Boolean,
    onAdvance: (String) -> Unit,
    onEdit: () -> Unit
) {
    val isOverdue = task.status != "DONE" && task.dueDateMillis < now
    val flow = listOf("TODO", "IN_PROGRESS", "REVIEW", "DONE")
    val nextStatus = flow.getOrNull(flow.indexOf(task.status) + 1)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isOverdue) RaedError else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(task.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusBadge(task.priority, if (task.priority == "URGENT" || task.priority == "HIGH") "ERROR" else "INFO")
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "المسؤول: ${task.assigneeName.ifBlank { "-" }}${if (isOverdue) " · متأخرة!" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isOverdue) RaedError else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!task.commentsSummary.isNullOrBlank()) {
                Text(task.commentsSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canEdit) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (nextStatus != null) {
                        OutlinedButton(onClick = { onAdvance(nextStatus) }) {
                            Text("نقل إلى $nextStatus")
                        }
                    }
                    TextButton(onClick = onEdit) { Text("تعديل") }
                }
            }
        }
    }
}
