package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.AnimatedFrameAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.frameLabel
import com.example.ui.components.profileThemePalette
import com.example.ui.theme.LocalMastiColors

@Composable
fun MembershipScreen(
    profileState: UiState<PublicProfile?>,
    settingsState: UiState<UserSettings?>,
    profilePhotoUrl: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val masti = LocalMastiColors.current
    val profile = (profileState as? UiState.Success)?.data
    val settings = (settingsState as? UiState.Success)?.data
    val currentTier = settings?.membershipTier ?: "free"

    var previewFrame by remember { mutableStateOf(profile?.profileFrame ?: "neon_halo") }
    var previewTheme by remember { mutableStateOf(profile?.profileTheme ?: "cyber_magenta") }
    val palette = profileThemePalette(previewTheme)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("membership_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Masti+ Membership", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = masti.warnAmber, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Current Plan: ${currentTier.uppercase()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Preview exclusive animated frames & custom themes below", style = MaterialTheme.typography.bodyMedium, color = masti.mutedText)
                        }
                    }
                }
            }

            item {
                GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Text("Live Avatar Frame & Theme Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedFrameAvatar(
                            profileFrame = previewFrame,
                            avatarKey = profile?.avatarKey ?: "emblem",
                            photoUrl = profilePhotoUrl,
                            size = 80.dp,
                            contentDescription = "Membership preview avatar"
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(profile?.displayName?.ifBlank { "Creator" } ?: "Creator", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                            Text("${palette.label} • ${frameLabel(previewFrame)}", style = MaterialTheme.typography.labelMedium, color = masti.mutedText)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Frames", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("neon_halo" to "Neon Halo", "cyber_ring" to "Cyber Ring", "solar_flare" to "Solar").forEach { (k, lbl) ->
                            FilterChip(selected = previewFrame == k, onClick = { previewFrame = k }, label = { Text(lbl) })
                        }
                    }
                    Text("Themes", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cyber_magenta" to "Magenta", "midnight_cyan" to "Cyan", "aurora_gold" to "Aurora").forEach { (k, lbl) ->
                            FilterChip(selected = previewTheme == k, onClick = { previewTheme = k }, label = { Text(lbl) })
                        }
                    }
                }
            }

            item {
                PlanComparisonCard(
                    title = "Free Creator",
                    price = "$0 / forever",
                    perks = listOf("Unlimited public & private video drops", "24h Stories & Close Friends", "6 Arcade Mini-Games + Watch Rooms", "15 Masti AI requests / day")
                )
            }

            item {
                PlanComparisonCard(
                    title = "Masti+ Premium",
                    price = "Google Play Billing Subscription",
                    highlighted = true,
                    perks = listOf("100 Masti AI requests / day + priority Nano Banana art", "Exclusive Solar Flare & Animated Halo frames", "Custom Watch Together host badges", "Server-verified Play Billing entitlement")
                )
            }

            item {
                Surface(
                    color = masti.electricPurple.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, masti.glowBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = masti.cyanPulse)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "To protect account integrity, membership tier upgrades cannot be forged from the app client. Connect Google Play Billing Library + a Firebase Cloud Function purchase verifier in production to activate Masti+.",
                            style = MaterialTheme.typography.bodySmall,
                            color = masti.mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanComparisonCard(title: String, price: String, perks: List<String>, highlighted: Boolean = false) {
    val masti = LocalMastiColors.current
    GlassCard(glowingBorder = highlighted, modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(price, style = MaterialTheme.typography.labelLarge, color = if (highlighted) masti.warnAmber else masti.neonPurple)
        Spacer(Modifier.height(8.dp))
        perks.forEach { perk ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = masti.safeGreen, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(perk, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
