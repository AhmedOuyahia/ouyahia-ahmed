package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Organization
import com.example.ui.components.RaedAiMascot
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.RaedAiViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RaedAiScreen(
    activeOrg: Organization,
    workspaceVm: WorkspaceViewModel,
    aiVm: RaedAiViewModel
) {
    val messages by aiVm.messages.collectAsStateWithLifecycle()
    val aiState by aiVm.uiState.collectAsStateWithLifecycle()
    val metrics by workspaceVm.dashboardMetrics.collectAsStateWithLifecycle()
    val invState by workspaceVm.invoicesState.collectAsStateWithLifecycle()
    val custState by workspaceVm.customersState.collectAsStateWithLifecycle()
    val prodState by workspaceVm.productsState.collectAsStateWithLifecycle()
    val projState by workspaceVm.projectsState.collectAsStateWithLifecycle()
    val taskState by workspaceVm.tasksState.collectAsStateWithLifecycle()

    val invoices = (invState as? UiState.Success)?.data.orEmpty()
    val customers = (custState as? UiState.Success)?.data.orEmpty()
    val products = (prodState as? UiState.Success)?.data.orEmpty()
    val projects = (projState as? UiState.Success)?.data.orEmpty()
    val tasks = (taskState as? UiState.Success)?.data.orEmpty()

    var input by remember { mutableStateOf("") }
    var lastPrompt by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = listOf(
        "ما هو الوضع المالي الحالي للمؤسسة؟",
        "ما الفواتير المتأخرة أو المستحقة حالياً؟",
        "ما هي المنتجات الأعلى ربحية وما تنبيهات المخزون؟",
        "ما المهام المتأخرة في المشاريع؟",
        "لخّص تقرير أداء شامل لليوم واقترح خطة تحسين."
    )

    LaunchedEffect(messages.size, aiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun send(prompt: String) {
        val q = prompt.trim()
        if (q.isBlank()) return
        lastPrompt = q
        input = ""
        aiVm.askQuestion(
            userPrompt = q,
            org = activeOrg,
            metrics = metrics,
            invoices = invoices,
            customers = customers,
            products = products,
            projects = projects,
            tasks = tasks
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Mascot & Intelligence Header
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    RaedAiMascot(size = 56.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("مساعد رائد الذكي — RAED AI", fontWeight = FontWeight.Bold)
                        Text(
                            "محلل مالي وإداري مرتبط بالبيانات الحقيقية لمؤسسة ${activeOrg.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { aiVm.clearConversation() },
                        modifier = Modifier.testTag("ai_clear_chat_btn")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear AI Chat")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (messages.isEmpty()) {
            Text(
                "اسأل رائد أو اختر سؤالاً تحليلياً جاهزاً:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickPrompts.forEachIndexed { idx, qp ->
                    AssistChip(
                        onClick = { send(qp) },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(qp, style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.testTag("ai_quick_prompt_$idx")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.widthIn(max = 520.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            when (val st = aiState) {
                is AiUiState.Loading -> {
                    item(key = "ai_loading") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("جاري تحليل بيانات ${activeOrg.name}...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is AiUiState.Streaming -> {
                    item(key = "ai_streaming") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.widthIn(max = 520.dp)
                        ) {
                            Text(
                                text = st.partialText,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                is AiUiState.Error -> {
                    item(key = "ai_error") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = st.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (lastPrompt.isNotBlank()) {
                                    TextButton(onClick = { send(lastPrompt) }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إعادة المحاولة")
                                    }
                                }
                            }
                        }
                    }
                }
                AiUiState.Idle -> {}
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("اكتب سؤالك الإداري أو المالي لرائد...") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { send(input) },
                    enabled = input.isNotBlank() && aiState !is AiUiState.Loading && aiState !is AiUiState.Streaming,
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to RAED AI",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
