package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.Organization
import com.example.data.model.ProductRecord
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
fun InventoryScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    canCreate: Boolean,
    canEdit: Boolean,
    canDelete: Boolean
) {
    val productsState by workspaceVm.productsState.collectAsStateWithLifecycle()
    val movementsState by workspaceVm.stockMovementsState.collectAsStateWithLifecycle()

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val movements = (movementsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var warehouseFilter by remember { mutableStateOf("ALL") }
    var lowStockOnly by remember { mutableStateOf(false) }

    var editingProduct by remember { mutableStateOf<ProductRecord?>(null) }
    var movementTarget by remember { mutableStateOf<ProductRecord?>(null) }

    val warehouses = remember(products) {
        products.map { it.warehouse }.filter { it.isNotBlank() }.distinct()
    }
    val lowStockCount = products.count { it.stockQuantity <= it.minStockAlert }
    val inventoryCostValue = products.sumOf { it.costPriceDzd * it.stockQuantity }
    val inventoryRetailValue = products.sumOf { it.unitPriceDzd * it.stockQuantity }

    Scaffold(
        floatingActionButton = {
            if (canCreate && selectedTab == 0) {
                FloatingActionButton(
                    onClick = { editingProduct = ProductRecord(taxRatePercent = activeOrg.taxRatePercent) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("inventory_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Product")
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
                    title = "قيمة المخزون (سعر البيع)",
                    value = formatMoney(inventoryRetailValue, activeOrg.currency),
                    subtitle = "التكلفة: ${formatMoney(inventoryCostValue, activeOrg.currency)}",
                    icon = Icons.Filled.Inventory2,
                    accentColor = RaedSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "تنبيهات انخفاض المخزون",
                    value = lowStockCount.toString(),
                    subtitle = "من أصل ${products.size} منتج",
                    icon = Icons.Filled.Warning,
                    accentColor = if (lowStockCount > 0) RaedError else RaedSuccess,
                    onClick = { lowStockOnly = !lowStockOnly; selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("المنتجات (${products.size})") },
                    modifier = Modifier.testTag("inventory_products_tab")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("حركات المخزون (${movements.size})") },
                    modifier = Modifier.testTag("inventory_movements_tab")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("بحث بالاسم، الرمز SKU، الفئة أو الدفعة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = warehouseFilter == "ALL" && !lowStockOnly,
                        onClick = { warehouseFilter = "ALL"; lowStockOnly = false },
                        label = { Text("كل المخازن") }
                    )
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text("منخفض فقط ($lowStockCount)") }
                    )
                    warehouses.forEach { wh ->
                        FilterChip(
                            selected = warehouseFilter == wh,
                            onClick = { warehouseFilter = if (warehouseFilter == wh) "ALL" else wh },
                            label = { Text(wh) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                val filtered = products.filter { p ->
                    (warehouseFilter == "ALL" || p.warehouse == warehouseFilter) &&
                        (!lowStockOnly || p.stockQuantity <= p.minStockAlert) &&
                        (search.isBlank() || p.name.contains(search, true) || p.sku.contains(search, true) ||
                            p.category.contains(search, true) || (p.batchCode ?: "").contains(search, true))
                }

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Inventory2,
                        title = "لا توجد منتجات مطابقة",
                        description = "أضف المنتجات والمستودعات لتتبع الكميات، الأسعار، وتنبيهات الحد الأدنى.",
                        actionLabel = if (canCreate) "إضافة منتج جديد" else null,
                        onAction = if (canCreate) ({ editingProduct = ProductRecord(taxRatePercent = activeOrg.taxRatePercent) }) else null
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { prod ->
                            val isLow = prod.stockQuantity <= prod.minStockAlert
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (isLow) RaedWarning else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("product_card_${prod.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "SKU: ${prod.sku} · ${prod.warehouse} · ${prod.category}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(
                                            label = "${prod.stockQuantity} ${prod.unit}",
                                            tone = if (isLow) "ERROR" else "SUCCESS"
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                "سعر البيع: ${formatMoney(prod.unitPriceDzd, activeOrg.currency)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "التكلفة: ${formatMoney(prod.costPriceDzd, activeOrg.currency)} · حد التنبيه: ${prod.minStockAlert}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (canEdit) {
                                                OutlinedButton(
                                                    onClick = { movementTarget = prod },
                                                    modifier = Modifier.testTag("stock_move_btn_${prod.id}")
                                                ) {
                                                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Stock Movement")
                                                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                                                    Text("حركة")
                                                }
                                                IconButton(onClick = { editingProduct = prod }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Product")
                                                }
                                            }
                                            if (canDelete) {
                                                IconButton(onClick = {
                                                    workspaceVm.deleteEntity("products", prod.id, activeOrg.memberUids)
                                                }) {
                                                    Icon(
                                                        Icons.Filled.Delete,
                                                        contentDescription = "Delete Product",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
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
                if (movements.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.SwapHoriz,
                        title = "لا توجد حركات مخزون مسجلة",
                        description = "كل عملية إدخال أو إخراج أو تحويل بين المستودعات تسجل هنا ذرياً مع منع الرصيد السالب."
                    )
                } else {
                    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(movements, key = { it.id }) { mv ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mv.productName, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${mv.warehouse} · ${mv.referenceNote.ifBlank { "-" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        mv.createdAt?.toDate()?.let {
                                            Text(
                                                fmt.format(it),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    val deltaStr = if (mv.quantityDelta >= 0) "+${mv.quantityDelta}" else "${mv.quantityDelta}"
                                    StatusBadge(
                                        label = "${mv.movementType} ($deltaStr)",
                                        tone = if (mv.quantityDelta >= 0) "SUCCESS" else "WARNING"
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }

    editingProduct?.let { target ->
        ProductEditDialog(
            initial = target,
            currency = activeOrg.currency,
            onDismiss = { editingProduct = null },
            onSave = { updated ->
                workspaceVm.saveProduct(activeOrg.memberUids, updated) { editingProduct = null }
            }
        )
    }

    movementTarget?.let { target ->
        StockMovementDialog(
            product = target,
            onDismiss = { movementTarget = null },
            onSubmit = { type, qtyDelta, warehouse, note ->
                workspaceVm.recordStockMovement(
                    memberUids = activeOrg.memberUids,
                    productId = target.id,
                    movementType = type,
                    quantityDelta = qtyDelta,
                    warehouse = warehouse,
                    note = note
                ) { movementTarget = null }
            }
        )
    }
}

@Composable
private fun ProductEditDialog(
    initial: ProductRecord,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (ProductRecord) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var sku by remember { mutableStateOf(initial.sku.ifBlank { "SKU-${(1000..9999).random()}" }) }
    var category by remember { mutableStateOf(initial.category.ifBlank { "عام" }) }
    var warehouse by remember { mutableStateOf(initial.warehouse.ifBlank { "المخزن الرئيسي" }) }
    var unit by remember { mutableStateOf(initial.unit.ifBlank { "قطعة" }) }
    var priceText by remember { mutableStateOf(initial.unitPriceDzd.toString()) }
    var costText by remember { mutableStateOf(initial.costPriceDzd.toString()) }
    var taxText by remember { mutableStateOf(initial.taxRatePercent.toString()) }
    var stockText by remember { mutableStateOf(initial.stockQuantity.toString()) }
    var minAlertText by remember { mutableStateOf(initial.minStockAlert.toString()) }
    var batchCode by remember { mutableStateOf(initial.batchCode ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "إضافة منتج جديد" else "تعديل بيانات المنتج") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("اسم المنتج *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("الفئة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = warehouse, onValueChange = { warehouse = it }, label = { Text("المستودع") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("الوحدة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("سعر البيع ($currency)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("سعر التكلفة") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("الكمية الحالية") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minAlertText, onValueChange = { minAlertText = it }, label = { Text("حد التنبيه") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = taxText, onValueChange = { taxText = it }, label = { Text("الضريبة %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = batchCode, onValueChange = { batchCode = it }, label = { Text("رقم الدفعة (اختياري)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (!error.isNullOrBlank()) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stock = stockText.toIntOrNull()
                    if (name.isBlank() || sku.isBlank()) {
                        error = "اسم المنتج والرمز SKU مطلوبان"
                        return@Button
                    }
                    if (stock == null || stock < 0) {
                        error = "لا يمكن أن تكون كمية المخزون سالبة"
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            sku = sku.trim(),
                            category = category.trim().ifBlank { "عام" },
                            warehouse = warehouse.trim().ifBlank { "المخزن الرئيسي" },
                            unit = unit.trim().ifBlank { "قطعة" },
                            unitPriceDzd = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            costPriceDzd = costText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            taxRatePercent = taxText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 19.0,
                            stockQuantity = stock,
                            minStockAlert = minAlertText.toIntOrNull()?.coerceAtLeast(0) ?: 5,
                            batchCode = batchCode.trim().ifBlank { null }
                        )
                    )
                },
                modifier = Modifier.testTag("save_product_button")
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StockMovementDialog(
    product: ProductRecord,
    onDismiss: () -> Unit,
    onSubmit: (movementType: String, quantityDelta: Int, warehouse: String, note: String) -> Unit
) {
    var moveType by remember { mutableStateOf("IN") }
    var qtyText by remember { mutableStateOf("1") }
    var warehouse by remember { mutableStateOf(product.warehouse) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حركة مخزون: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "الرصيد الحالي: ${product.stockQuantity} ${product.unit}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("IN" to "إدخال (+)", "OUT" to "إخراج (-)", "TRANSFER" to "تحويل مخزن", "ADJUST" to "تسوية جرد").forEach { (code, lbl) ->
                        FilterChip(
                            selected = moveType == code,
                            onClick = { moveType = code; error = null },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; error = null },
                    label = { Text(if (moveType == "ADJUST") "فرق الكمية (+ أو -)" else "الكمية *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = warehouse,
                    onValueChange = { warehouse = it },
                    label = { Text("المستودع الوجهة/المصدر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("المرجع / السبب") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val raw = qtyText.toIntOrNull()
                if (raw == null || raw == 0) {
                    error = "أدخل كمية صحيحة غير صفرية"
                    return@Button
                }
                val delta = when (moveType) {
                    "IN" -> kotlin.math.abs(raw)
                    "OUT" -> -kotlin.math.abs(raw)
                    "TRANSFER" -> 0 // transfers warehouse without reducing total stock or adjust if needed
                    else -> raw
                }
                if (moveType != "TRANSFER" && product.stockQuantity + delta < 0) {
                    error = "الكمية غير متوفرة في المخزون (لا يُسمح بالرصيد السالب)"
                    return@Button
                }
                onSubmit(moveType, delta, warehouse.trim().ifBlank { product.warehouse }, note.trim())
            }) { Text("تنفيذ الحركة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
