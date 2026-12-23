package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AlertModes
import com.example.data.DaysMask

data class ActivityColorOption(val key: String, val label: String, val color: Color)
data class ActivityIconOption(val key: String, val label: String, val icon: ImageVector)

val ActivityColors = listOf(
    ActivityColorOption("teal", "Forest", Color(0xFF1C4E42)),
    ActivityColorOption("sage", "Sage", Color(0xFF3E7A65)),
    ActivityColorOption("ocean", "Slate", Color(0xFF3B6E75)),
    ActivityColorOption("amber", "Amber", Color(0xFFD97736)),
    ActivityColorOption("terracotta", "Clay", Color(0xFFB85D43)),
    ActivityColorOption("plum", "Berry", Color(0xFF6E4B63)),
    ActivityColorOption("indigo", "Dusk", Color(0xFF42547A)),
    ActivityColorOption("olive", "Moss", Color(0xFF5C6B3C))
)

val ActivityIcons = listOf(
    ActivityIconOption("check", "Check", Icons.Outlined.CheckCircle),
    ActivityIconOption("water", "Water", Icons.Outlined.WaterDrop),
    ActivityIconOption("run", "Walk", Icons.Outlined.DirectionsRun),
    ActivityIconOption("book", "Read", Icons.Outlined.AutoStories),
    ActivityIconOption("calm", "Mindful", Icons.Outlined.SelfImprovement),
    ActivityIconOption("sleep", "Rest", Icons.Outlined.Bedtime),
    ActivityIconOption("sun", "Morning", Icons.Outlined.WbSunny),
    ActivityIconOption("fitness", "Move", Icons.Outlined.FitnessCenter),
    ActivityIconOption("journal", "Journal", Icons.Outlined.EditNote),
    ActivityIconOption("work", "Focus", Icons.Outlined.LaptopMac),
    ActivityIconOption("meds", "Care", Icons.Outlined.Medication),
    ActivityIconOption("tea", "Break", Icons.Outlined.LocalCafe),
    ActivityIconOption("music", "Music", Icons.Outlined.MusicNote),
    ActivityIconOption("create", "Create", Icons.Outlined.Brush)
)

val ActivityCategories = listOf(
    "Personal",
    "Wellness",
    "Focus",
    "Home",
    "Learning",
    "Evening"
)

fun resolveActivityColor(key: String): Color =
    ActivityColors.firstOrNull { it.key == key }?.color ?: ActivityColors.first().color

fun resolveActivityIcon(key: String): ImageVector =
    ActivityIcons.firstOrNull { it.key == key }?.icon ?: Icons.Outlined.CheckCircle

@Composable
fun ProgressRing(
    progress: Float,
    size: Dp = 76.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    progressColor: Color = MaterialTheme.colorScheme.primary,
    centerContent: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val clamped = progress.coerceIn(0f, 1f)
            if (clamped > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@Composable
fun AlertModeBadge(
    alertMode: String,
    timeText: String? = null,
    modifier: Modifier = Modifier
) {
    val isAlarm = alertMode == AlertModes.ALARM
    val container = if (isAlarm) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (isAlarm) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val icon = if (isAlarm) Icons.Outlined.Alarm else Icons.Outlined.NotificationsNone
    val label = timeText ?: if (isAlarm) "Sound alarm" else "Silent"

    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (isAlarm) "Sound alarm" else "Silent reminder",
                tint = content,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun WeekdayDotsRow(
    daysMask: Int,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    if (daysMask == 0) {
        Text(
            text = "One-time",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DaysMask.ordered.forEach { (bit, letter) ->
            val selected = DaysMask.isSelected(daysMask, bit)
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) activeColor.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}
