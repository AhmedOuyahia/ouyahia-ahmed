package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedPurplePrimary
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedWarning

data class ChartBarPoint(
    val label: String,
    val primaryValue: Double,
    val secondaryValue: Double
)

@Composable
fun InteractiveRevenueExpenseChart(
    title: String,
    points: List<ChartBarPoint>,
    currency: String,
    primaryLabel: String,
    secondaryLabel: String,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val primaryColor = RaedPurplePrimary
    val secondaryColor = RaedWarning

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot(primaryColor, primaryLabel)
                    LegendDot(secondaryColor, secondaryLabel)
                }
            }

            if (points.isEmpty() || points.all { it.primaryValue == 0.0 && it.secondaryValue == 0.0 }) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "أضف إيرادات أو مصروفات حقيقية لعرض الرسم البياني التفاعلي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Card
            }

            Spacer(modifier = Modifier.height(12.dp))
            val maxVal = points.maxOf { maxOf(it.primaryValue, it.secondaryValue) }.coerceAtLeast(1.0)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
            ) {
                val w = size.width
                val h = size.height
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
                val slotW = w / points.size.coerceAtLeast(1)
                val barW = (slotW * 0.26f).coerceIn(8f, 26f)
                points.forEachIndexed { idx, pt ->
                    val cx = slotW * idx + slotW / 2f
                    val h1 = ((pt.primaryValue / maxVal) * (h * 0.9f)).toFloat()
                    val h2 = ((pt.secondaryValue / maxVal) * (h * 0.9f)).toFloat()
                    val alpha = if (idx == selectedIdx) 1f else 0.65f
                    drawRoundRect(
                        color = primaryColor.copy(alpha = alpha),
                        topLeft = Offset(cx - barW - 2f, h - h1),
                        size = Size(barW, h1),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = secondaryColor.copy(alpha = alpha),
                        topLeft = Offset(cx + 2f, h - h2),
                        size = Size(barW, h2),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEachIndexed { idx, pt ->
                    val selected = idx == selectedIdx
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { selectedIdx = idx }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            val current = points.getOrNull(selectedIdx)
            if (current != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${current.label}: $primaryLabel ${formatMoney(current.primaryValue, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor
                    )
                    Text(
                        text = "$secondaryLabel ${formatMoney(current.secondaryValue, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor
                    )
                }
            }
        }
    }
}

@Composable
fun ProfitTrendChart(
    title: String,
    values: List<Pair<String, Double>>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val lineColor = RaedSuccess
    val negColor = RaedError
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (values.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "بانتظار تسجيل عمليات لحساب تطور الأرباح.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Card
            }
            Spacer(modifier = Modifier.height(12.dp))
            val minV = values.minOf { it.second }
            val maxV = values.maxOf { it.second }
            val span = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
            val lastV = values.last().second
            val activeColor = if (lastV >= 0) lineColor else negColor

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val w = size.width
                val h = size.height
                val path = Path()
                val step = if (values.size > 1) w / (values.size - 1) else w
                values.forEachIndexed { idx, (_, v) ->
                    val x = idx * step
                    val y = h - (((v - minV) / span) * (h * 0.8f) + h * 0.1f).toFloat()
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(activeColor, radius = 6f, center = Offset(x, y))
                }
                if (values.size > 1) {
                    drawPath(path, color = activeColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${values.last().first}: ${formatMoney(lastV, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = activeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HorizontalBreakdownCard(
    title: String,
    items: List<Pair<String, Double>>,
    currency: String = "",
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            if (items.isEmpty()) {
                Text(
                    text = "لا توجد بيانات مصنفة حتى الآن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Card
            }
            val maxV = items.maxOf { it.second }.coerceAtLeast(1.0)
            items.forEach { (label, value) ->
                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = if (currency.isNotBlank()) formatMoney(value, currency) else value.toInt().toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((value / maxV).toFloat().coerceIn(0.03f, 1f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
