package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.DocumentExporter
import com.example.core.QrCodeGenerator
import com.example.data.model.DocumentRecord
import com.example.data.model.Organization
import com.example.data.model.PublicDocVerification
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RaedLogoImage
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedPurplePrimary
import com.example.ui.theme.RaedPurpleSoft
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedWarning
import com.example.ui.viewmodel.RaedAppViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val docTemplates = listOf(
    "INVOICE" to "فاتورة رسمية",
    "QUOTE" to "عرض سعر تجاري",
    "PURCHASE_ORDER" to "أمر شراء",
    "CONTRACT" to "عقد اتفاقية",
    "ADMIN_REPORT" to "تقرير إداري",
    "FINANCE_REPORT" to "تقرير مالي",
    "PERFORMANCE_REPORT" to "تقرير أداء",
    "MINUTES" to "محضر اجتماع",
    "LETTER" to "رسالة رسمية",
    "HR_CERT" to "شهادة عمل / موارد بشرية"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentCenterScreen(
    activeOrg: Organization,
    appVm: RaedAppViewModel,
    workspaceVm: WorkspaceViewModel,
    canCreate: Boolean,
    canEdit: Boolean,
    canExport: Boolean,
    initialVerifyToken: String? = null,
    onConsumeVerifyToken: () -> Unit = {}
) {
    val context = LocalContext.current
    val docsState by workspaceVm.documentsState.collectAsStateWithLifecycle()
    val verificationState by appVm.verificationResult.collectAsStateWithLifecycle()

    val docs = (docsState as? UiState.Success)?.data.orEmpty()

    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var editingDoc by remember { mutableStateOf<DocumentRecord?>(null) }
    var previewingDoc by remember { mutableStateOf<DocumentRecord?>(null) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var verifyInput by remember { mutableStateOf("") }
    var exportNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialVerifyToken) {
        if (!initialVerifyToken.isNullOrBlank()) {
            verifyInput = initialVerifyToken
            showVerifyDialog = true
            appVm.verifyDocument(initialVerifyToken)
            onConsumeVerifyToken()
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = {
                        editingDoc = DocumentRecord(
                            orgName = activeOrg.name,
                            currency = activeOrg.currency,
                            refNumber = "DOC-${(10000..99999).random()}",
                            issuedDateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("docs_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Document")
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

            // Header Banner with Official Logo + QR Verifier CTA
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        RaedLogoImage(height = 30.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("مركز الوثائق والتوثيق الرقمي", fontWeight = FontWeight.Bold)
                            Text(
                                "معاينة حية، شعار المؤسسة ورائد، رمز QR للتحقق وتصدير متعدد الصيغ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showVerifyDialog = true },
                        modifier = Modifier.testTag("open_qr_verify_button")
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = "Verify QR")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("التحقق QR")
                    }
                }
            }

            if (!exportNotice.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = exportNotice ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("بحث بالعنوان، الرقم المرجعي، الطرف أو رمز التحقق") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = typeFilter == "ALL",
                    onClick = { typeFilter = "ALL" },
                    label = { Text("الكل (${docs.size})") }
                )
                docTemplates.forEach { (code, label) ->
                    FilterChip(
                        selected = typeFilter == code,
                        onClick = { typeFilter = if (typeFilter == code) "ALL" else code },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            val filtered = docs.filter { d ->
                (typeFilter == "ALL" || d.docType == typeFilter) &&
                    (search.isBlank() || d.title.contains(search, true) ||
                        d.refNumber.contains(search, true) || d.partyName.contains(search, true) ||
                        d.verificationToken.contains(search, true))
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Description,
                    title = "لا توجد وثائق محفوظة",
                    description = "أنشئ وثيقة رسمية من القوالب الجاهزة مع توثيق QR فوري ومعاينة كاملة قبل التصدير.",
                    actionLabel = if (canCreate) "إنشاء وثيقة رسمية" else null,
                    onAction = if (canCreate) ({
                        editingDoc = DocumentRecord(
                            orgName = activeOrg.name,
                            currency = activeOrg.currency,
                            refNumber = "DOC-${(10000..99999).random()}",
                            issuedDateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                    }) else null
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { doc ->
                        val templateTitle = docTemplates.firstOrNull { it.first == doc.docType }?.second ?: doc.docType
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("document_card_${doc.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.title, fontWeight = FontWeight.Bold)
                                        Text(
                                            "$templateTitle · ${doc.refNumber} · v${doc.version} · ${doc.issuedDateLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (doc.partyName.isNotBlank()) {
                                            Text(
                                                "الطرف المعني: ${doc.partyName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    StatusBadge(doc.status, doc.status)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "رمز QR: ${doc.verificationToken}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (canEdit) {
                                            OutlinedButton(onClick = { editingDoc = doc }) {
                                                Text("تعديل")
                                            }
                                        }
                                        Button(
                                            onClick = { previewingDoc = doc },
                                            modifier = Modifier.testTag("preview_doc_btn_${doc.id}")
                                        ) {
                                            Icon(Icons.Filled.Preview, contentDescription = "Preview Document")
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("معاينة وتصدير")
                                        }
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

    editingDoc?.let { target ->
        DocumentEditorDialog(
            initial = target,
            activeOrg = activeOrg,
            onDismiss = { editingDoc = null },
            onSaveAndPreview = { docToSave ->
                workspaceVm.saveDocument(activeOrg.memberUids, docToSave) { saved ->
                    editingDoc = null
                    previewingDoc = saved
                }
            }
        )
    }

    previewingDoc?.let { doc ->
        MandatoryDocumentPreviewDialog(
            doc = doc,
            org = activeOrg,
            canExport = canExport,
            onDismiss = { previewingDoc = null },
            onExportSuccess = { msg -> exportNotice = msg }
        )
    }

    if (showVerifyDialog) {
        QrVerificationDialog(
            initialToken = verifyInput,
            verificationState = verificationState,
            onVerify = { token ->
                verifyInput = token
                appVm.verifyDocument(token)
            },
            onDismiss = {
                showVerifyDialog = false
                appVm.clearVerification()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentEditorDialog(
    initial: DocumentRecord,
    activeOrg: Organization,
    onDismiss: () -> Unit,
    onSaveAndPreview: (DocumentRecord) -> Unit
) {
    var docType by remember { mutableStateOf(initial.docType) }
    var refNumber by remember { mutableStateOf(initial.refNumber) }
    var title by remember { mutableStateOf(initial.title) }
    var partyName by remember { mutableStateOf(initial.partyName) }
    var amountText by remember { mutableStateOf(initial.amountDzd.toString()) }
    var currency by remember { mutableStateOf(initial.currency.ifBlank { activeOrg.currency }) }
    var status by remember { mutableStateOf(initial.status) }
    var bodyContent by remember { mutableStateOf(initial.bodyContent) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "إنشاء وثيقة رسمية" else "تعديل الوثيقة (إصدار جديد)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("اختر قالب الوثيقة:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    docTemplates.forEach { (code, label) ->
                        FilterChip(
                            selected = docType == code,
                            onClick = {
                                docType = code
                                if (title.isBlank()) title = "$label — ${activeOrg.name}"
                                if (bodyContent.isBlank()) {
                                    bodyContent = when (code) {
                                        "HR_CERT" -> "تشهد مؤسسة ${activeOrg.name} أن الموظف المذكور يعمل لديها بصفة رسمية ومستوفٍ لكافة الالتزامات المهنية."
                                        "CONTRACT" -> "تم الاتفاق بين الطرف الأول (${activeOrg.name}) والطرف الثاني على تنفيذ البنود المحددة وفق المعايير المتفق عليها."
                                        "MINUTES" -> "انعقد الاجتماع الرسمي لمناقشة سير العمليات واتخاذ القرارات التنفيذية التالية:"
                                        else -> "وثيقة رسمية صادرة عن ${activeOrg.name} بخصوص العمليات التجارية والمالية المعتمدة."
                                    }
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("عنوان الوثيقة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("doc_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = refNumber, onValueChange = { refNumber = it }, label = { Text("الرقم المرجعي *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = partyName, onValueChange = { partyName = it }, label = { Text("الطرف / المستفيد") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("المبلغ (اختياري)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("العملة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("VALID" to "صالحة", "CANCELLED" to "ملغاة", "EXPIRED" to "منتهية").forEach { (code, lbl) ->
                        FilterChip(selected = status == code, onClick = { status = code }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(
                    value = bodyContent,
                    onValueChange = { bodyContent = it },
                    label = { Text("محتوى الوثيقة التفصيلي *") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || refNumber.isBlank()) {
                        error = "عنوان الوثيقة والرقم المرجعي مطلوبان"
                        return@Button
                    }
                    onSaveAndPreview(
                        initial.copy(
                            orgName = activeOrg.name,
                            docType = docType,
                            refNumber = refNumber.trim(),
                            title = title.trim(),
                            partyName = partyName.trim(),
                            amountDzd = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            currency = currency.trim().ifBlank { activeOrg.currency },
                            status = status,
                            bodyContent = bodyContent.trim().ifBlank { title.trim() }
                        )
                    )
                },
                modifier = Modifier.testTag("save_and_preview_doc_button")
            ) { Text("حفظ ومعاينة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MandatoryDocumentPreviewDialog(
    doc: DocumentRecord,
    org: Organization,
    canExport: Boolean,
    onDismiss: () -> Unit,
    onExportSuccess: (String) -> Unit
) {
    val context = LocalContext.current
    var zoomed by remember { mutableStateOf(false) }
    var lastExported by remember { mutableStateOf<Pair<java.io.File, String>?>(null) }

    val qrBitmap = remember(doc.verificationToken) {
        QrCodeGenerator.renderBitmap("raed://verify?token=${doc.verificationToken}", sizePx = 220)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("معاينة الوثيقة قبل التصدير", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { zoomed = !zoomed }) {
                    Icon(Icons.Filled.ZoomIn, contentDescription = "Toggle Zoom")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Realistic white A4 document preview card (always clean document contrast)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RaedPurpleSoft, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(if (zoomed) 20.dp else 14.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(RaedPurplePrimary, RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Org Header with Org Logo + Metadata
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!org.customLogoUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = org.customLogoUri,
                                    contentDescription = "Organization Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RaedPurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = org.name.firstOrNull()?.uppercase() ?: "R",
                                        color = RaedPurplePrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(org.name, color = Color(0xFF111827), fontWeight = FontWeight.Bold)
                                Text(
                                    "${org.city}, ${org.country} · ${org.taxId.ifBlank { org.registrationNumber }}",
                                    color = Color(0xFF4B5563),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = RaedPurpleSoft)
                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(color = RaedPurpleSoft.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${doc.docType} · ${doc.title}",
                                    color = Color(0xFF4C1D95),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "المرجع: ${doc.refNumber} | التاريخ: ${doc.issuedDateLabel} | الإصدار: v${doc.version} | الحالة: ${doc.status}",
                                    color = Color(0xFF374151),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        if (doc.partyName.isNotBlank()) {
                            Text(
                                text = "الطرف المعني: ${doc.partyName}",
                                color = Color(0xFF1F2937),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = doc.bodyContent,
                            color = Color(0xFF1F2937),
                            style = if (zoomed) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall
                        )
                        if (doc.amountDzd > 0.0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "المبلغ المعتمد: ${formatMoney(doc.amountDzd, doc.currency)}",
                                color = RaedPurplePrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = RaedPurpleSoft)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Scannable QR Code + Official RAED Digital Signature Seal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Document Verification QR Code",
                                modifier = Modifier
                                    .size(74.dp)
                                    .border(1.dp, RaedPurpleSoft, RoundedCornerShape(6.dp))
                            )
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                                RaedLogoImage(height = 24.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "رمز التحقق: ${doc.verificationToken}",
                                    color = Color(0xFF374151),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = org.docFooterNote.ifBlank { "موثق رقمياً عبر منصة RAED – رائد" },
                                    color = Color(0xFF6B7280),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                if (!canExport) {
                    Text(
                        "ليس لديك صلاحية التصدير في دورك الحالي.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text("اختر صيغة التصدير الفعلية:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val file = DocumentExporter.exportPdf(context, doc, org)
                                lastExported = file to "application/pdf"
                                onExportSuccess("تم إنشاء ملف PDF: ${file.name}")
                            },
                            modifier = Modifier.testTag("export_pdf_btn")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = DocumentExporter.exportDocx(context, doc, org)
                                lastExported = file to "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                onExportSuccess("تم إنشاء ملف Word DOCX: ${file.name}")
                            },
                            modifier = Modifier.testTag("export_docx_btn")
                        ) { Text("Word DOCX") }
                        OutlinedButton(
                            onClick = {
                                val file = DocumentExporter.exportXlsx(
                                    context,
                                    doc.refNumber,
                                    listOf("المرجع", "النوع", "العنوان", "الطرف", "المبلغ", "العملة", "الحالة", "التحقق"),
                                    listOf(
                                        listOf(doc.refNumber, doc.docType, doc.title, doc.partyName, doc.amountDzd.toString(), doc.currency, doc.status, doc.verificationToken)
                                    )
                                )
                                lastExported = file to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                onExportSuccess("تم إنشاء ملف Excel XLSX: ${file.name}")
                            },
                            modifier = Modifier.testTag("export_xlsx_btn")
                        ) { Text("Excel XLSX") }
                        OutlinedButton(
                            onClick = {
                                val file = DocumentExporter.exportCsv(
                                    context,
                                    doc.refNumber,
                                    listOf("Ref", "Type", "Title", "Party", "Amount", "Currency", "Status", "VerificationToken"),
                                    listOf(listOf(doc.refNumber, doc.docType, doc.title, doc.partyName, doc.amountDzd.toString(), doc.currency, doc.status, doc.verificationToken))
                                )
                                lastExported = file to "text/csv"
                                onExportSuccess("تم إنشاء ملف CSV: ${file.name}")
                            },
                            modifier = Modifier.testTag("export_csv_btn")
                        ) { Text("CSV") }
                        OutlinedButton(
                            onClick = {
                                val file = DocumentExporter.exportPng(context, doc, org)
                                lastExported = file to "image/png"
                                onExportSuccess("تم إنشاء صورة PNG: ${file.name}")
                            },
                            modifier = Modifier.testTag("export_png_btn")
                        ) { Text("PNG") }
                    }

                    lastExported?.let { (file, mime) ->
                        Button(
                            onClick = { DocumentExporter.shareExportedFile(context, file, mime) },
                            modifier = Modifier.fillMaxWidth().testTag("share_exported_file_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share File")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة / فتح ${file.name}")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
private fun QrVerificationDialog(
    initialToken: String,
    verificationState: UiState<PublicDocVerification?>?,
    onVerify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(initialToken) { mutableStateOf(initialToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("التحقق من أصالة الوثيقة")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RaedLogoImage(height = 24.dp)
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("أدخل رمز التحقق أو رابط raed://verify?token=...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("verify_token_input")
                )
                Button(
                    onClick = { if (input.isNotBlank()) onVerify(input) },
                    modifier = Modifier.fillMaxWidth().testTag("verify_submit_btn")
                ) { Text("تحقق الآن") }

                when (verificationState) {
                    is UiState.Loading -> Text("جاري التحقق من سجل التوثيق...")
                    is UiState.Error -> Text(verificationState.message, color = RaedError)
                    is UiState.Success -> {
                        val rec = verificationState.data
                        if (rec == null) {
                            Surface(color = RaedError.copy(alpha = 0.12f), shape = MaterialTheme.shapes.medium) {
                                Text(
                                    "غير موثقة: لم يتم العثور على وثيقة مطابقة لهذا الرمز.",
                                    color = RaedError,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            val badgeColor = when (rec.status) {
                                "VALID" -> RaedSuccess
                                "CANCELLED" -> RaedError
                                else -> RaedWarning
                            }
                            Surface(color = badgeColor.copy(alpha = 0.12f), shape = MaterialTheme.shapes.medium) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StatusBadge(rec.status, rec.status)
                                    Text("المؤسسة المصدرة: ${rec.orgName}", fontWeight = FontWeight.Bold)
                                    Text("نوع الوثيقة: ${rec.docType}")
                                    Text("الرقم المرجعي: ${rec.refNumber}")
                                    Text("تاريخ الإصدار: ${rec.issuedDateLabel}")
                                }
                            }
                        }
                    }
                    null -> {}
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
