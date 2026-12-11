package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.LocalAppLanguage
import com.example.core.LocalAppStrings
import com.example.data.repository.AuthRepository
import com.example.ui.components.RaedAiMascot
import com.example.ui.components.RaedLogoImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicLandingAndAuthScreen(
    authRepo: AuthRepository,
    themeMode: AppThemeMode,
    onChangeLanguage: (AppLanguage) -> Unit,
    onToggleTheme: (AppThemeMode) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Features & AI, 2=Solutions & Pricing, 3=FAQ & Contact

    val tabs = listOf(
        strings.publicShowcase,
        strings.raedAi,
        strings.pricingPlans,
        "FAQ"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
            // Top Brand Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RaedLogoImage(height = 38.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = lang == language,
                            onClick = { onChangeLanguage(lang) },
                            label = { Text(lang.code.uppercase(), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                    IconButton(onClick = {
                        onToggleTheme(if (themeMode == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK)
                    }) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = strings.darkMode
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Public Site Navigation Pills
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { index, label ->
                    FilterChip(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Sign-In Card
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.brandTagline,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.platformDescription,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        RaedAiMascot(size = 76.dp)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            isLoading = true
                            authError = null
                            scope.launch {
                                when (val res = authRepo.signInWithGoogleInteractive(context)) {
                                    is AuthRepository.SignInOutcome.Success -> {
                                        isLoading = false
                                        onAuthSuccess()
                                    }
                                    is AuthRepository.SignInOutcome.Cancelled -> {
                                        isLoading = false
                                    }
                                    is AuthRepository.SignInOutcome.Error -> {
                                        isLoading = false
                                        authError = res.message
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.signingIn)
                        } else {
                            Icon(Icons.Filled.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.signInWithGoogle, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authError ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Tab Content (Public Showcase Pages)
            when (activeTab) {
                0 -> {
                    ShowcaseSectionCard(
                        icon = Icons.Filled.AccountBalance,
                        title = "نظام SaaS متكامل للمؤسسات المتعددة",
                        body = "إدارة مالية وفواتير بالدينار الجزائري DZD والعملات الأجنبية، عملاء CRM، موردين، مخزون ذكي، موارد بشرية، مشاريع، ومركز وثائق معتمد برمز QR."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ShowcaseSectionCard(
                        icon = Icons.Filled.Description,
                        title = "مركز الوثائق والتحقق الرقمي QR",
                        body = "إنشاء ومعاينة وتصدير PDF وDOCX وExcel وCSV وPNG مع ترويسة المؤسسة وشعار RAED ورمز QR حقيقي للتحقق من الأصالة."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ShowcaseSectionCard(
                        icon = Icons.Filled.Security,
                        title = "عزل تام للمؤسسات وصلاحيات RBAC دقيقة",
                        body = "كل مؤسسة معزولة بالكامل في قاعدة البيانات مع صلاحيات على مستوى القسم والصفحة والعملية وسجل تدقيق Audit Log."
                    )
                }
                1 -> {
                    ShowcaseSectionCard(
                        icon = Icons.Filled.AutoAwesome,
                        title = "مساعد رائد الذكي (RAED AI)",
                        body = "مساعد مالي وتشغيلي مدمج يحلل الإيرادات والمصروفات، يكتشف الفواتير المتأخرة، يحدد المنتجات الأعلى ربحية، ويقترح خطط تحسين مبنية على بيانات مؤسستك الحقيقية فقط."
                    )
                }
                2 -> {
                    val plans = listOf(
                        Triple("STARTER", "0 DZD / شهر", "للمشاريع الناشئة · مؤسسة واحدة · إدارة أساسية"),
                        Triple("BUSINESS", "4,900 DZD / شهر", "للمؤسسات الصغيرة والمتوسطة · فروع متعددة · فواتير ومخزون"),
                        Triple("PROFESSIONAL", "12,900 DZD / شهر", "للمؤسسات المتنامية · ذكاء اصطناعي وتقارير BI متقدمة"),
                        Triple("ENTERPRISE", "29,900 DZD / شهر", "للشركات الكبرى · صلاحيات مخصصة غير محدودة وتكاملات")
                    )
                    plans.forEach { (tier, price, desc) ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tier, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(desc, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(price, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                3 -> {
                    ShowcaseSectionCard(
                        icon = Icons.Filled.QrCodeScanner,
                        title = "الأسئلة الشائعة والتواصل",
                        body = "• هل يدعم النظام العملات والضرائب المحلية؟ نعم، الدينار الجزائري DZD افتراضياً مع قابلية تهيئة الضرائب والعملات.\n• هل بيانات مؤسستي معزولة؟ نعم، عبر قواعد أمان Firebase Multi-Tenant.\n• للتواصل والدعم: support@raed-saas.com"
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowcaseSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
