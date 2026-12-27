package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaperNote
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.ui.components.TornPaperNoteCard
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: UserProfile,
    notes: List<PaperNote>,
    tasks: List<StudyTask>,
    onOpenCustomizer: () -> Unit,
    onEditPreferences: () -> Unit,
    onEditNote: (PaperNote) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeNotes = notes.filter { !it.trashed }
    val pendingTasks = tasks.filter { it.statusEnum() == TaskStatus.PENDING }
    val completedTasks = tasks.filter { it.statusEnum() == TaskStatus.COMPLETED }
    val totalActiveTasks = pendingTasks.size + completedTasks.size
    val completionRatio = if (totalActiveTasks == 0) 0f else completedTasks.size.toFloat() / totalActiveTasks.toFloat()
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    // Weekly activity counts from real timestamps (notes created + tasks completed over past 7 days)
    val dayLabels = remember {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("E", Locale.getDefault())
        (6 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            fmt.format(c.time).take(2)
        }
    }
    val weeklyCounts = remember(notes, tasks) {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val counts = IntArray(7)
        notes.forEach { n ->
            val ts = n.createdAt?.toDate()?.time ?: return@forEach
            val daysAgo = ((now - ts) / dayMs).toInt()
            if (daysAgo in 0..6) counts[6 - daysAgo]++
        }
        tasks.filter { it.statusEnum() == TaskStatus.COMPLETED }.forEach { t ->
            val ts = if (t.completedAtMillis > 0L) t.completedAtMillis else t.updatedAt?.toDate()?.time ?: return@forEach
            val daysAgo = ((now - ts) / dayMs).toInt()
            if (daysAgo in 0..6) counts[6 - daysAgo]++
        }
        counts.toList()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hi, ${profile.displayName.ifBlank { "Scholar" }}",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "${profile.themePresetEnum().label} Room • ${profile.studyEnvironment}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign out", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }

        // KPI Grid
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Icons.Outlined.Description, "${activeNotes.size}", "Notes Created", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatCard(Icons.Outlined.PushPin, "${activeNotes.count { it.pinned }}", "Pinned Notes", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Icons.Outlined.PendingActions, "${pendingTasks.size}", "Pending Tasks", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                StatCard(Icons.Outlined.CheckCircle, "${completedTasks.size}", "Completed", SuccessGreen, Modifier.weight(1f))
            }
        }

        // Daily Progress Ring & Weekly Activity Bar Chart
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primary = MaterialTheme.colorScheme.primary
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(86.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 16f, cap = StrokeCap.Round)
                            drawArc(track, 0f, 360f, false, style = stroke)
                            drawArc(primary, -90f, 360f * completionRatio, false, style = stroke)
                        }
                        Text(
                            "${(completionRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("Task Completion", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${completedTasks.size} of $totalActiveTasks active tasks finished.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onOpenCustomizer, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Outlined.Palette, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Style Room")
                            }
                            OutlinedButton(onClick = onEditPreferences, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quiz")
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Weekly Activity", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Notes created & tasks completed (last 7 days)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    val barColor = MaterialTheme.colorScheme.secondary
                    val maxCount = (weeklyCounts.maxOrNull() ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val slotW = size.width / 7f
                        val barW = slotW * 0.52f
                        weeklyCounts.forEachIndexed { idx, value ->
                            val frac = value.toFloat() / maxCount.toFloat()
                            val h = (size.height * 0.85f * frac).coerceAtLeast(if (value > 0) 14f else 6f)
                            val x = idx * slotW + (slotW - barW) * 0.5f
                            val y = size.height - h
                            drawRoundRect(
                                color = if (value > 0) barColor else barColor.copy(alpha = 0.22f),
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        dayLabels.forEach { d ->
                            Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Upcoming Deadlines
        item {
            Text("Upcoming Deadlines", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val upcoming = pendingTasks.filter { it.dueDateMillis > 0L }.sortedBy { it.dueDateMillis }.take(4)
            if (upcoming.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No upcoming deadlines scheduled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcoming.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    dateFmt.format(Date(t.dueDateMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recently Created Notes
        if (activeNotes.isNotEmpty()) {
            item {
                Text("Recent Paper Notes", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    activeNotes.take(3).forEach { note ->
                        TornPaperNoteCard(
                            note = note,
                            showPin = note.pinned,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditNote(note) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
