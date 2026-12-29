package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.ClinicalMonoStyle
import com.example.ui.theme.WardTheme

@Composable
fun roleAccentColor(role: UserRole): Color {
    val c = WardTheme.clinical
    return when (role) {
        UserRole.DOCTOR -> c.doctorAccent
        UserRole.NURSE -> c.nurseAccent
        UserRole.PHARMACIST -> c.pharmacistAccent
        UserRole.PARAMEDIC -> c.paramedicAccent
    }
}

@Composable
fun acuityColors(acuity: AcuityLevel): Pair<Color, Color> {
    val c = WardTheme.clinical
    return when (acuity) {
        AcuityLevel.HIGH -> c.criticalContainer to c.critical
        AcuityLevel.MEDIUM, AcuityLevel.LOW_MEDIUM -> c.urgentContainer to c.urgent
        AcuityLevel.LOW -> c.stableContainer to c.stable
        AcuityLevel.NONE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun News2Badge(news2: News2Result?, modifier: Modifier = Modifier, compact: Boolean = false) {
    if (news2 == null) {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "NO VITALS",
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                style = ClinicalMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        return
    }
    val (bg, fg) = acuityColors(news2.acuity)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = if (compact) "NEWS2 ${news2.total}" else "NEWS2 ${news2.total} · ${news2.acuity.label.uppercase()}",
                style = ClinicalMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PriorityTag(priority: Priority, modifier: Modifier = Modifier) {
    val c = WardTheme.clinical
    val (bg, fg) = when (priority) {
        Priority.STAT -> c.critical to Color.White
        Priority.URGENT -> c.urgentContainer to c.urgent
        Priority.ROUTINE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(modifier = modifier, color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = priority.label.uppercase(),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = ClinicalMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun AllergyBannerText(allergies: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val c = WardTheme.clinical
    val hasAllergy = allergies.isNotBlank() && !allergies.equals("NKDA", ignoreCase = true)
    val bg = when {
        allergies.isBlank() -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        !hasAllergy -> c.stableContainer.copy(alpha = 0.75f)
        else -> c.criticalContainer
    }
    val fg = when {
        allergies.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant
        !hasAllergy -> c.stable
        else -> c.critical
    }
    val label = when {
        allergies.isBlank() -> "Allergies: Not documented"
        !hasAllergy -> "NKDA (No known drug allergies)"
        else -> "ALLERGY: $allergies"
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = if (hasAllergy) BorderStroke(1.dp, c.critical.copy(alpha = 0.45f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (compact) 3.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (hasAllergy) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = "Allergy alert", modifier = Modifier.size(14.dp), tint = fg)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuditStampRow(signedBy: String, timestampLabel: String = "", modifier: Modifier = Modifier) {
    if (signedBy.isBlank() && timestampLabel.isBlank()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        )
        Text(
            text = if (signedBy.isNotBlank()) signedBy else timestampLabel,
            style = ClinicalMonoStyle.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, color = containerColor, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WardTheme.clinical.cardBorder),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(
                    text = value,
                    style = ClinicalMonoStyle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TrendSparkline(values: List<Double>, lineColor: Color, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    Canvas(modifier = modifier) {
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: 1.0
        val span = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0
        val padY = size.height * 0.16f
        val drawH = size.height - padY * 2
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
        val points = values.mapIndexed { idx, v ->
            Offset(idx * stepX, size.height - padY - (((v - minVal) / span).toFloat() * drawH))
        }
        drawLine(
            color = lineColor.copy(alpha = 0.18f),
            start = Offset(0f, size.height - padY),
            end = Offset(size.width, size.height - padY),
            strokeWidth = 1.dp.toPx()
        )
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        }
        drawPath(path, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEachIndexed { idx, pt ->
            drawCircle(
                color = if (idx == points.lastIndex) lineColor else lineColor.copy(alpha = 0.65f),
                radius = if (idx == points.lastIndex) 3.5.dp.toPx() else 2.2.dp.toPx(),
                center = pt
            )
        }
    }
}

@Composable
fun DisclaimerStrip(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Clinical workflow & decision-support prototype. Verify all dosages and AI guidance with licensed clinicians.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.LocalHospital,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WardTheme.clinical.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
