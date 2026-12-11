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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.PlatformConfig
import com.example.ui.components.KpiCard
import com.example.ui.components.RaedLogoImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedWarning
import com.example.ui.viewmodel.RaedAppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminScreen(
    appVm: RaedAppViewModel
) {
    val adminOrgs by appVm.adminOrgs.collectAsStateWithLifecycle()
    val config by appVm.platformConfig.collectAsStateWithLifecycle()

    var platformName by remember(config.platformName) { mutableStateOf(config.platformName) }
    var tagline by remember(config.tagline) { mutableStateOf(config.tagline) }
    var announcement by remember(config.announcementText) { mutableStateOf(config.announcementText) }
    var announcementActive by remember(config.announcementActive) { mutableStateOf(config.announcementActive) }
    var starterPrice by remember(config.starterPriceDzd) { mutableStateOf(config.starterPriceDzd.toString()) }
    var businessPrice by remember(config.businessPriceDzd) { mutableStateOf(config.businessPriceDzd.toString()) }
    var proPrice by remember(config.proPriceDzd) { mutableStateOf(config.proPriceDzd.toString()) }
    var entPrice by remember(config.enterprisePriceDzd) { mutableStateOf(config.enterprisePriceDzd.toString()) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    val activeCount = adminOrgs.count { it.status == "ACTIVE" }
    val suspendedCount = adminOrgs.count { it.status == "SUSPENDED" }
    val trialCount = adminOrgs.count { it.subscriptionStatus == "TRIAL" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("لوحة مالك المنصة — Super Admin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("عزل تام عن واجهة العملاء — تحكم مركزي في المؤسسات والباقات والإعلانات", style = MaterialTheme.typography.bodySmall)
                }
                RaedLogoImage(height = 28.dp)
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("المؤسسات المسجلة", adminOrgs.size.toString(), subtitle = "نشطة: $activeCount", icon = Icons.Filled.Business, accentColor = RaedSuccess, modifier = Modifier.weight(1f))
                KpiCard("الفترة التجريبية / المعلقة", "$trialCount / $suspendedCount", icon = Icons.Filled.AdminPanelSettings, accentColor = RaedWarning, modifier = Modifier.weight(1f))
            }
        }

        // Global Platform Config & Pricing Editor
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إدارة المنصة المركزية والأسعار (DZD)", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = platformName, onValueChange = { platformName = it }, label = { Text("اسم المنصة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("الشعار التسويقي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تفعيل إعلان عام لجميع المؤسسات")
                        Switch(checked = announcementActive, onCheckedChange = { announcementActive = it })
                    }
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("نص الإعلان العام") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = starterPrice, onValueChange = { starterPrice = it }, label = { Text("Starter DZD") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = businessPrice, onValueChange = { businessPrice = it }, label = { Text("Business DZD") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = proPrice, onValueChange = { proPrice = it }, label = { Text("Pro DZD") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = entPrice, onValueChange = { entPrice = it }, label = { Text("Enterprise DZD") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            appVm.savePlatformConfig(
                                PlatformConfig(
                                    platformName = platformName,
                                    tagline = tagline,
                                    announcementText = announcement,
                                    announcementActive = announcementActive,
                                    starterPriceDzd = starterPrice.toDoubleOrNull() ?: 0.0,
                                    businessPriceDzd = businessPrice.toDoubleOrNull() ?: 4900.0,
                                    proPriceDzd = proPrice.toDoubleOrNull() ?: 12900.0,
                                    enterprisePriceDzd = entPrice.toDoubleOrNull() ?: 29900.0
                                )
                            ) { savedMsg = "تم حفظ إعدادات المنصة المركزية ✓" }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_config_btn")
                    ) { Text("حفظ الإعدادات العامة") }
                    if (!savedMsg.isNullOrBlank()) {
                        Text(savedMsg ?: "", color = RaedSuccess, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Text("إدارة المؤسسات والاشتراكات (${adminOrgs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(adminOrgs, key = { it.id }) { org ->
            AdminOrgControlCard(
                org = org,
                onUpdate = { newStatus, newPlan, newSubStatus ->
                    appVm.adminUpdateOrganization(org.id, newStatus, newPlan, newSubStatus)
                }
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrgControlCard(
    org: Organization,
    onUpdate: (status: String, planTier: String, subStatus: String) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(org.name, fontWeight = FontWeight.Bold)
                    Text("${org.industry} · ${org.city} · ${org.contactEmail}", style = MaterialTheme.typography.bodySmall)
                }
                StatusBadge(org.status, org.status)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("STARTER", "BUSINESS", "PROFESSIONAL", "ENTERPRISE").forEach { tier ->
                    FilterChip(
                        selected = org.planTier == tier,
                        onClick = { onUpdate(org.status, tier, "ACTIVE") },
                        label = { Text(tier) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (org.status == "ACTIVE") {
                    OutlinedButton(onClick = { onUpdate("SUSPENDED", org.planTier, org.subscriptionStatus) }) {
                        Text("تعليق الحساب", color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Button(onClick = { onUpdate("ACTIVE", org.planTier, "ACTIVE") }) {
                        Text("إعادة التفعيل")
                    }
                }
            }
        }
    }
}
