package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppFeatureConfig
import com.example.data.model.PublicProfile
import com.example.data.model.SafetyReport
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalMastiColors

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    publicProfilesState: UiState<List<PublicProfile>>,
    publicVideosState: UiState<List<VideoPost>>,
    adminReportsState: UiState<List<SafetyReport>>,
    appConfigState: UiState<List<AppFeatureConfig>>,
    onUpdateReportStatus: (reportId: String, status: String) -> Unit,
    onToggleFeatureConfig: (key: String, label: String, enabled: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val masti = LocalMastiColors.current
    val profiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val videos = (publicVideosState as? UiState.Success)?.data.orEmpty()
    val reports = (adminReportsState as? UiState.Success)?.data.orEmpty()
    val configs = (appConfigState as? UiState.Success)?.data.orEmpty()

    val defaultToggles = listOf(
        Triple("ai_studio", "Masti AI Studio", configs.firstOrNull { it.key == "ai_studio" }?.enabled ?: true),
        Triple("watch_together", "Watch Together Parties", configs.firstOrNull { it.key == "watch_together" }?.enabled ?: true),
        Triple("game_rooms", "Multiplayer Game Rooms", configs.firstOrNull { it.key == "game_rooms" }?.enabled ?: true)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = masti.safeGreen)
            Spacer(Modifier.width(8.dp))
            Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        if (!isAdmin) {
            Column(modifier = Modifier.padding(16.dp)) {
                GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = masti.warnAmber)
                    Spacer(Modifier.height(8.dp))
                    Text("Restricted Server-Verified Access", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Admin access is strictly governed by Firestore Security Rules (/admins/{uid}). Provision an admin document via Firebase Console or Admin SDK for authorized moderators.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = masti.mutedText
                    )
                }
            }
            return
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Text("Community Analytics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        AdminMetric("Creators", profiles.size.toString())
                        AdminMetric("Videos", videos.size.toString())
                        AdminMetric("Reports", reports.size.toString())
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Feature Toggles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    defaultToggles.forEach { (key, label, enabled) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = enabled, onCheckedChange = { onToggleFeatureConfig(key, label, it) })
                        }
                    }
                }
            }

            item {
                Text("Safety Moderation Queue (${reports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (reports.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("All caught up — no submitted reports in queue.", color = masti.mutedText)
                    }
                }
            } else {
                items(reports, key = { it.id }) { report ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${report.targetType.uppercase()} • ${report.reason}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Status: ${report.status} • Target ID: ${report.targetId}", style = MaterialTheme.typography.labelSmall, color = masti.neonPurple)
                        if (report.details.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(report.details, style = MaterialTheme.typography.bodyMedium, color = masti.mutedText)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onUpdateReportStatus(report.id, "reviewed") }) {
                                Text("Mark Reviewed")
                            }
                            OutlinedButton(onClick = { onUpdateReportStatus(report.id, "dismissed") }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = LocalMastiColors.current.neonPurple)
        Text(label, style = MaterialTheme.typography.labelMedium, color = LocalMastiColors.current.mutedText)
    }
}
