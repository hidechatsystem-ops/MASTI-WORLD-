package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.LocalMastiColors
import com.example.ui.viewmodel.MastiAiImageState
import com.example.ui.viewmodel.MastiAiTextState
import com.example.ui.viewmodel.MastiAiViewModel

@Composable
fun MastiAiScreen(
    aiViewModel: MastiAiViewModel,
    settingsState: UiState<UserSettings?>,
    onRecordAiUsage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val masti = LocalMastiColors.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val textState by aiViewModel.textState.collectAsStateWithLifecycle()
    val imageState by aiViewModel.imageState.collectAsStateWithLifecycle()
    val settings = (settingsState as? UiState.Success)?.data
    val dailyLimit = if (settings?.membershipTier == "premium") 100L else 15L
    val usedToday = settings?.aiUsageToday ?: 0L

    val tools = listOf(
        "caption" to "Captions",
        "bio" to "Bio Gen",
        "replies" to "AI Replies",
        "emoji" to "Emoji Ideas",
        "poster" to "Poster Art",
        "photofx" to "Photo FX"
    )
    var selectedTool by remember { mutableStateOf("caption") }
    var promptInput by remember { mutableStateOf("") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var fxStyle by remember { mutableStateOf("Neon cyberpunk portrait glow") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedPhotoUri = uri
        pickedBitmap = uri?.let { selected ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, selected)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ -> decoder.isMutableRequired = true }
                } else {
                    context.contentResolver.openInputStream(selected)?.use { BitmapFactory.decodeStream(it) }
                }
            }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Masti AI Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Powered by Gemini • Quota $usedToday / $dailyLimit today", style = MaterialTheme.typography.labelSmall, color = masti.neonPurple)
                }
            }
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = masti.neonPurple, modifier = Modifier.padding(end = 12.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tools) { (key, label) ->
                        FilterChip(
                            selected = selectedTool == key,
                            onClick = { selectedTool = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (selectedTool == "photofx") {
                item {
                    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Text("Creative Photo Effects", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Pick a photo with Android Photo Picker and apply a Gemini Nano Banana creative style.", style = MaterialTheme.typography.bodyMedium, color = masti.mutedText)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (pickedPhotoUri != null) "Photo Loaded (Change)" else "Select Photo")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = fxStyle,
                            onValueChange = { fxStyle = it },
                            label = { Text("Creative Effect Prompt") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonGlowButton(
                            text = "Transform Photo",
                            enabled = pickedBitmap != null && imageState !is MastiAiImageState.Loading,
                            onClick = {
                                pickedBitmap?.let { bmp ->
                                    aiViewModel.applyPhotoEffect(bmp, fxStyle, onRecordAiUsage)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                item {
                    val labelText = when (selectedTool) {
                        "caption" -> "Describe your video clip (e.g. midnight rooftop dance)"
                        "bio" -> "Describe your creator style & hobbies"
                        "replies" -> "Paste a friend's message to get smart replies"
                        "emoji" -> "Describe the mood or event for emoji combos"
                        else -> "Describe a poster concept (e.g. Neon Gaming Night)"
                    }
                    GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { if (it.length <= 280) promptInput = it },
                            label = { Text(labelText) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        NeonGlowButton(
                            text = if (selectedTool == "poster") "Generate AI Poster" else "Generate with Masti AI",
                            enabled = (textState !is MastiAiTextState.Loading && imageState !is MastiAiImageState.Loading),
                            onClick = {
                                val topic = promptInput.trim()
                                when (selectedTool) {
                                    "caption" -> aiViewModel.generateStreamText(
                                        "Create 3 trendy, upbeat social video captions with hashtags for: $topic",
                                        onRecordAiUsage
                                    )
                                    "bio" -> aiViewModel.generateStreamText(
                                        "Write 3 short, memorable MASTI WORLD creator profile bios based on: $topic",
                                        onRecordAiUsage
                                    )
                                    "replies" -> aiViewModel.generateStructuredSuggestions(
                                        "Suggest 4 natural, friendly chat replies to: \"$topic\"",
                                        onRecordAiUsage
                                    )
                                    "emoji" -> aiViewModel.generateStructuredSuggestions(
                                        "Suggest 5 fun emoji combinations with short meanings for: $topic",
                                        onRecordAiUsage
                                    )
                                    "poster" -> aiViewModel.generatePoster(topic, onRecordAiUsage)
                                }
                            },
                            testTag = "ai_generate_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (selectedTool == "poster" || selectedTool == "photofx") {
                item {
                    when (val st = imageState) {
                        is MastiAiImageState.Idle -> Unit
                        is MastiAiImageState.Loading -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = masti.neonPurple, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("Creating artwork with Gemini Nano Banana...")
                            }
                        }
                        is MastiAiImageState.Error -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(st.message, color = masti.warnAmber)
                        }
                        is MastiAiImageState.Success -> GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = st.bitmap.asImageBitmap(),
                                contentDescription = st.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Generated for: ${st.caption}", style = MaterialTheme.typography.bodySmall, color = masti.mutedText)
                        }
                    }
                }
            } else {
                item {
                    when (val st = textState) {
                        is MastiAiTextState.Idle -> Unit
                        is MastiAiTextState.Loading -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = masti.neonPurple, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("Masti AI is thinking...")
                            }
                        }
                        is MastiAiTextState.Streaming -> GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Text(st.text, style = MaterialTheme.typography.bodyLarge)
                        }
                        is MastiAiTextState.Error -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(st.message, color = masti.dangerRose)
                        }
                        is MastiAiTextState.Success -> GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Text(st.text, style = MaterialTheme.typography.bodyLarge)
                            if (st.structuredItems.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                st.structuredItems.forEach { itemText ->
                                    Surface(
                                        color = masti.secondaryBackground,
                                        border = BorderStroke(1.dp, masti.subtleBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Text(itemText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(itemText)) }) {
                                                Text("Copy")
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(st.text)) }) {
                                    Text("Copy Output")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
