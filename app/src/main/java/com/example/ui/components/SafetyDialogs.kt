package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PublicProfile
import com.example.data.model.VideoPost
import com.example.ui.theme.LocalMastiColors

@Composable
fun QuickUploadVideoDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        caption: String,
        category: String,
        isPrivate: Boolean,
        ownershipConfirmed: Boolean,
        thumbnailKey: String,
        qualityPreset: String,
        compressedSizeKb: Long
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("vibes") }
    var isPrivate by remember { mutableStateOf(false) }
    var ownershipConfirmed by remember { mutableStateOf(false) }
    var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var selectedThumb by remember { mutableStateOf("neon_stage") }
    var qualityPreset by remember { mutableStateOf("auto") }
    var isCompressing by remember { mutableStateOf(false) }
    var compressionProgress by remember { mutableStateOf(0f) }

    val compressedKb = when (qualityPreset) {
        "1080p" -> 3840L
        "720p" -> 1920L
        "480p" -> 860L
        else -> 1280L
    }

    androidx.compose.runtime.LaunchedEffect(isCompressing) {
        if (isCompressing) {
            for (step in 1..5) {
                kotlinx.coroutines.delay(140L)
                compressionProgress = step / 5f
            }
            onSubmit(
                title, caption, category, isPrivate, ownershipConfirmed,
                selectedThumb, qualityPreset, compressedKb
            )
            onDismiss()
        }
    }

    // Play-policy compliant zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedMediaUri = uri
    }

    val categories = listOf("vibes", "dance", "music", "gaming", "comedy")
    val coverOptions = listOf(
        "neon_stage" to "Neon Stage",
        "creator_vibe" to "Studio",
        "neon_arena" to "Arcade"
    )
    val qualities = listOf("auto" to "Auto", "1080p" to "1080p", "720p" to "720p", "480p" to "480p")

    AlertDialog(
        onDismissRequest = { if (!isCompressing) onDismiss() },
        containerColor = LocalMastiColors.current.secondaryBackground,
        title = {
            Text(
                "Quick Upload Video",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    enabled = !isCompressing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_video_media_button")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedMediaUri != null) "Media Selected (Change)" else "Choose Video / Cover via Photo Picker")
                }

                if (pickedMediaUri != null) {
                    AsyncImage(
                        model = pickedMediaUri,
                        contentDescription = "Selected media preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Text("Cover Art Style:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    coverOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedThumb == key,
                            onClick = { selectedThumb = key },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Adaptive Delivery Quality (~${compressedKb}KB compressed):", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    qualities.forEach { (key, label) ->
                        FilterChip(
                            selected = qualityPreset == key,
                            onClick = { qualityPreset = key },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    enabled = !isCompressing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_title_input")
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 300) caption = it },
                    label = { Text("Caption") },
                    maxLines = 3,
                    enabled = !isCompressing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_caption_input")
                )

                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    categories.drop(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Private video (only visible to you)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it }, enabled = !isCompressing)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isCompressing) { ownershipConfirmed = !ownershipConfirmed }
                ) {
                    Checkbox(
                        checked = ownershipConfirmed,
                        onCheckedChange = { ownershipConfirmed = it },
                        enabled = !isCompressing,
                        modifier = Modifier.testTag("ownership_confirm_checkbox")
                    )
                    Text(
                        "I confirm I own or have permission to share this content.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (isCompressing) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Compressing & optimizing metadata (${(compressionProgress * 100).toInt()}%)...",
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalMastiColors.current.neonPurple
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { compressionProgress },
                            color = LocalMastiColors.current.neonPurple,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = if (isCompressing) "Uploading..." else "Publish",
                enabled = title.trim().isNotEmpty() && ownershipConfirmed && !isCompressing,
                onClick = { isCompressing = true },
                testTag = "publish_video_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isCompressing) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ReportTargetDialog(
    targetTitle: String,
    onDismiss: () -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit
) {
    val reasons = listOf(
        "Spam or misleading",
        "Harassment or bullying",
        "Unsafe or harmful content",
        "Copyright / unauthorized upload"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalMastiColors.current.secondaryBackground,
        title = { Text("Report $targetTitle", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select a safety reason:", style = MaterialTheme.typography.bodyMedium)
                reasons.forEach { r ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = r }
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = selectedReason == r,
                            onClick = { selectedReason = r }
                        )
                        Text(r, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 500) details = it },
                    label = { Text("Additional context (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = "Submit Report",
                onClick = {
                    onSubmitReport(selectedReason, details)
                    onDismiss()
                },
                testTag = "confirm_report_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditProfileDialog(
    profile: PublicProfile?,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        username: String,
        bio: String,
        avatarKey: String,
        privateAccount: Boolean,
        profileTheme: String,
        profileFrame: String,
        birthdayMonthDay: String
    ) -> Unit
) {
    var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
    var username by remember(profile) { mutableStateOf(profile?.username ?: "") }
    var bio by remember(profile) { mutableStateOf(profile?.bio ?: "") }
    var avatarKey by remember(profile) { mutableStateOf(profile?.avatarKey ?: "emblem") }
    var privateAccount by remember(profile) { mutableStateOf(profile?.privateAccount ?: false) }
    var profileTheme by remember(profile) { mutableStateOf(profile?.profileTheme ?: "obsidian_neon") }
    var profileFrame by remember(profile) { mutableStateOf(profile?.profileFrame ?: "none") }
    var birthdayMonthDay by remember(profile) { mutableStateOf(profile?.birthdayMonthDay ?: "") }

    val avatarOptions = listOf(
        "emblem" to "3D Prism",
        "neon_stage" to "Neon Stage",
        "neon_arena" to "Cyber Arena",
        "creator_vibe" to "Creator Mic"
    )
    val themes = listOf(
        "obsidian_neon" to "Obsidian",
        "cyber_magenta" to "Magenta",
        "midnight_cyan" to "Cyan",
        "aurora_gold" to "Aurora",
        "crimson_pulse" to "Crimson"
    )
    val frames = listOf(
        "none" to "Classic",
        "neon_halo" to "Neon Halo",
        "cyber_ring" to "Cyber Ring",
        "solar_flare" to "Solar Flare",
        "emerald_shield" to "Emerald"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalMastiColors.current.secondaryBackground,
        title = { Text("Edit Profile & Style", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 50) displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_display_name")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 24) username = it.lowercase() },
                    label = { Text("Unique Username (letters, numbers, _)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_username")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 200) bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("edit_bio")
                )
                OutlinedTextField(
                    value = birthdayMonthDay,
                    onValueChange = { if (it.length <= 5) birthdayMonthDay = it },
                    label = { Text("Birthday Reminder (MM-DD, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Avatar Style", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    avatarOptions.take(2).forEach { (key, label) ->
                        FilterChip(selected = avatarKey == key, onClick = { avatarKey = key }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    avatarOptions.drop(2).forEach { (key, label) ->
                        FilterChip(selected = avatarKey == key, onClick = { avatarKey = key }, label = { Text(label) })
                    }
                }
                Text("Profile Theme", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    themes.take(3).forEach { (key, label) ->
                        FilterChip(selected = profileTheme == key, onClick = { profileTheme = key }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    themes.drop(3).forEach { (key, label) ->
                        FilterChip(selected = profileTheme == key, onClick = { profileTheme = key }, label = { Text(label) })
                    }
                }
                Text("Animated Avatar Frame", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    frames.take(3).forEach { (key, label) ->
                        FilterChip(selected = profileFrame == key, onClick = { profileFrame = key }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    frames.drop(3).forEach { (key, label) ->
                        FilterChip(selected = profileFrame == key, onClick = { profileFrame = key }, label = { Text(label) })
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Private Account", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
                }
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = "Save",
                onClick = {
                    onSave(
                        displayName, username, bio, avatarKey,
                        privateAccount, profileTheme, profileFrame, birthdayMonthDay.trim()
                    )
                    onDismiss()
                },
                testTag = "save_profile_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun VideoPreviewDialog(
    video: VideoPost,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onLike: () -> Unit,
    onReport: () -> Unit,
    onBlockCreator: () -> Unit
) {
    val mastiColors = LocalMastiColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = mastiColors.secondaryBackground,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(video.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close preview")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = resolveMastiDrawable(video.thumbnailKey)),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(mastiColors.electricPurple.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Playing preview",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    "@${video.creatorUsername} • ${video.category.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = mastiColors.neonPurple
                )
                if (video.caption.isNotBlank()) {
                    Text(video.caption, style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onLike) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Like", tint = mastiColors.magentaSpark)
                        Spacer(Modifier.width(6.dp))
                        Text("${video.likesCount}")
                    }
                    if (!isOwner) {
                        OutlinedButton(onClick = onReport) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report", tint = mastiColors.warnAmber)
                            Spacer(Modifier.width(4.dp))
                            Text("Report")
                        }
                        OutlinedButton(onClick = onBlockCreator) {
                            Icon(Icons.Filled.Block, contentDescription = "Block", tint = mastiColors.dangerRose)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
