package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.RaedError
import com.example.ui.theme.RaedErrorSoft
import com.example.ui.theme.RaedPurpleDeep
import com.example.ui.theme.RaedPurpleLight
import com.example.ui.theme.RaedPurplePrimary
import com.example.ui.theme.RaedPurpleSoft
import com.example.ui.theme.RaedPurpleVibrant
import com.example.ui.theme.RaedSuccess
import com.example.ui.theme.RaedSuccessSoft
import com.example.ui.theme.RaedWarning
import com.example.ui.theme.RaedWarningSoft

@Composable
fun RaedLogoImage(
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isDark) Color.White.copy(alpha = 0.94f) else Color.Transparent,
        modifier = modifier
    ) {
        Image(
            painter = painterResource(id = R.drawable.raed_logo),
            contentDescription = "RAED Official Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(height)
                .padding(horizontal = if (isDark) 8.dp else 0.dp, vertical = if (isDark) 4.dp else 0.dp)
        )
    }
}

@Composable
fun RaedAiMascot(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp
) {
    val transition = rememberInfiniteTransition(label = "mascot_float")
    val bob by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "bob"
    )
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val yOff = bob

        // Antenna
        drawLine(
            color = RaedPurpleVibrant,
            start = Offset(w * 0.5f, h * 0.08f + yOff),
            end = Offset(w * 0.5f, h * 0.22f + yOff),
            strokeWidth = w * 0.055f
        )
        drawCircle(
            color = RaedPurplePrimary,
            radius = w * 0.065f,
            center = Offset(w * 0.5f, h * 0.08f + yOff)
        )

        // Outer white-purple robot head
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White, RaedPurpleSoft)),
            topLeft = Offset(w * 0.14f, h * 0.2f + yOff),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        // Side ear pods
        drawRoundRect(
            color = RaedPurplePrimary,
            topLeft = Offset(w * 0.07f, h * 0.37f + yOff),
            size = Size(w * 0.09f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = RaedPurplePrimary,
            topLeft = Offset(w * 0.84f, h * 0.37f + yOff),
            size = Size(w * 0.09f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Dark violet face visor
        drawRoundRect(
            color = RaedPurpleDeep,
            topLeft = Offset(w * 0.22f, h * 0.29f + yOff),
            size = Size(w * 0.56f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        // Friendly glowing eyes
        drawCircle(
            color = Color.White,
            radius = w * 0.06f,
            center = Offset(w * 0.37f, h * 0.44f + yOff)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.06f,
            center = Offset(w * 0.63f, h * 0.44f + yOff)
        )
        drawCircle(
            color = RaedPurpleLight,
            radius = w * 0.025f,
            center = Offset(w * 0.38f, h * 0.43f + yOff)
        )
        drawCircle(
            color = RaedPurpleLight,
            radius = w * 0.025f,
            center = Offset(w * 0.64f, h * 0.43f + yOff)
        )

        // Subtle torso base
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(RaedPurplePrimary, RaedPurpleVibrant)),
            topLeft = Offset(w * 0.26f, h * 0.77f + yOff * 0.5f),
            size = Size(w * 0.48f, h * 0.17f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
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
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    tone: String = "INFO" // SUCCESS, ERROR, WARNING, INFO
) {
    val (bg, fg) = when (tone.uppercase()) {
        "SUCCESS", "PAID", "ACTIVE", "VALID", "DONE", "WON", "APPROVED", "PRESENT" ->
            RaedSuccessSoft to RaedSuccess
        "ERROR", "OVERDUE", "CANCELLED", "EXPIRED", "SUSPENDED", "LOST", "REJECTED", "ABSENT" ->
            RaedErrorSoft to RaedError
        "WARNING", "PARTIAL", "PENDING", "TRIAL", "IN_PROGRESS", "LATE", "NEGOTIATION" ->
            RaedWarningSoft to RaedWarning
        else ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = CircleShape,
        color = bg.copy(alpha = 0.85f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

fun formatMoney(amount: Double, currency: String = "DZD"): String =
    "${"%,.2f".format(amount)} $currency"
