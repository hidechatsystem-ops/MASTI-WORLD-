package com.example.ui.screens

import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.LocalMastiColors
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
    val clipboard = LocalClipboardManager.current

    val chatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val browserUrl by aiViewModel.browserUrl.collectAsStateWithLifecycle()
    val browserTitle by aiViewModel.browserTitle.collectAsStateWithLifecycle()
    val browserLoading by aiViewModel.browserLoading.collectAsStateWithLifecycle()
    val mcpServers by aiViewModel.mcpServers.collectAsStateWithLifecycle()
    val toolSearchResults by aiViewModel.toolSearchResults.collectAsStateWithLifecycle()
    val toolQuery by aiViewModel.toolQuery.collectAsStateWithLifecycle()
    val selectedCategory by aiViewModel.selectedCategory.collectAsStateWithLifecycle()
    val pendingConfirmationTool by aiViewModel.pendingConfirmationTool.collectAsStateWithLifecycle()

    var selectedSubTab by remember { mutableStateOf("chat") } // "chat", "registry", "browser", "settings"
    var chatInput by remember { mutableStateOf("") }
    var browserAddressInput by remember { mutableStateOf(browserUrl) }
    var searchQueryInput by remember { mutableStateOf(toolQuery) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(masti.neonPurple, masti.electricPurple)))
                ) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("MASTI AI Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("10k+ MCP Gateway • Multi-Server Registry", style = MaterialTheme.typography.labelSmall, color = masti.neonPurple)
                }
            }
            IconButton(onClick = { aiViewModel.clearChat() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Clear Chat", tint = masti.mutedText)
            }
        }

        // Sub-Tab Navigation
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            val tabs = listOf(
                "chat" to "AI Chat",
                "registry" to "MCP Tool Registry (${aiViewModel.totalDiscoveredTools})",
                "browser" to "In-App Browser",
                "settings" to "Gateway Status"
            )
            items(tabs) { (key, label) ->
                FilterChip(
                    selected = selectedSubTab == key,
                    onClick = { selectedSubTab = key },
                    label = { Text(label) },
                    leadingIcon = {
                        when (key) {
                            "chat" -> Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            "registry" -> Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            "browser" -> Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            else -> Icon(Icons.Filled.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                )
            }
        }

        // Tab Content
        when (selectedSubTab) {
            "chat" -> {
                Column(modifier = Modifier.fillMaxSize().weight(1f)) {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val suggestions = listOf(
                                    "Open Instagram",
                                    "Open YouTube",
                                    "Search tool Firebase",
                                    "Search tool GitHub",
                                    "Explain MCP Gateway"
                                )
                                items(suggestions) { prompt ->
                                    OutlinedButton(
                                        onClick = { aiViewModel.sendChatMessage(prompt, onRecordAiUsage) },
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(prompt, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        items(chatMessages) { msg ->
                            val isUser = msg.sender == "user"
                            val isTool = msg.sender == "tool"
                            Row(
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = when {
                                        isUser -> masti.electricPurple.copy(alpha = 0.3f)
                                        isTool -> masti.secondaryBackground
                                        else -> masti.glassSurface
                                    },
                                    border = BorderStroke(1.dp, if (isTool) masti.neonPurple.copy(alpha = 0.5f) else masti.subtleBorder),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = when (msg.sender) {
                                                "user" -> "You"
                                                "tool" -> "MCP Tool Gateway"
                                                else -> "MASTI AI"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isTool) masti.neonPurple else masti.mutedText
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                        if (!isUser && !isTool) {
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    onClick = { clipboard.setText(AnnotatedString(msg.text)) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Text("Copy", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = masti.secondaryBackground,
                        border = BorderStroke(1.dp, masti.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                placeholder = { Text("Ask AI or search tools ('Search tool firebase')...") },
                                maxLines = 3,
                                modifier = Modifier.weight(1f).testTag("ai_chat_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (chatInput.isNotBlank()) {
                                        val text = chatInput
                                        chatInput = ""
                                        aiViewModel.sendChatMessage(text, onRecordAiUsage)
                                    }
                                },
                                modifier = Modifier.testTag("ai_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = masti.neonPurple)
                            }
                        }
                    }
                }
            }
            "registry" -> {
                Column(modifier = Modifier.fillMaxSize().weight(1f)) {
                    // Search & Category Filters
                    Surface(
                        color = masti.secondaryBackground,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            OutlinedTextField(
                                value = searchQueryInput,
                                onValueChange = {
                                    searchQueryInput = it
                                    aiViewModel.searchTools(it, selectedCategory)
                                },
                                label = { Text("Search 10,000+ MCP Tools (Name, Description, Category)...") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            val categories = listOf("All", "Browser", "Coding", "Firebase", "Google", "GitHub", "Files", "Search", "Productivity", "APIs")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(categories) { cat ->
                                    val isSelected = if (cat == "All") selectedCategory == null else selectedCategory == cat
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            val newCat = if (cat == "All") null else cat
                                            aiViewModel.searchTools(searchQueryInput, newCat)
                                        },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }
                    }

                    // Tool Results List
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize().weight(1f)
                    ) {
                        item {
                            Text(
                                "Discovered Tools (${toolSearchResults.size} shown)",
                                style = MaterialTheme.typography.labelMedium,
                                color = masti.mutedText
                            )
                        }
                        items(toolSearchResults) { tool ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = masti.neonPurple.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(tool.category, style = MaterialTheme.typography.labelSmall, color = masti.neonPurple, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(tool.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(tool.description, style = MaterialTheme.typography.bodySmall, color = masti.mutedText)
                                        Spacer(Modifier.height(4.dp))
                                        Text("Server: ${tool.serverName}", style = MaterialTheme.typography.labelSmall, color = masti.safeGreen)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { aiViewModel.requestExecuteTool(tool) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Execute")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "browser" -> {
                Column(modifier = Modifier.fillMaxSize().weight(1f)) {
                    Surface(
                        color = masti.secondaryBackground,
                        border = BorderStroke(1.dp, masti.subtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = browserAddressInput,
                                    onValueChange = { browserAddressInput = it },
                                    label = { Text("URL / Search") },
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(onClick = { aiViewModel.navigateToUrl(browserAddressInput) }) {
                                    Icon(Icons.Filled.Search, contentDescription = "Go")
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🔒 $browserTitle", style = MaterialTheme.typography.bodySmall, color = masti.neonPurple, maxLines = 1)
                                if (browserLoading) {
                                    LinearProgressIndicator(color = masti.neonPurple, modifier = Modifier.width(100.dp).height(3.dp))
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            super.onPageStarted(view, url, favicon)
                                            if (url != null) {
                                                aiViewModel.updateBrowserState(url, view?.title.orEmpty(), true)
                                                browserAddressInput = url
                                            }
                                        }
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            if (url != null) {
                                                aiViewModel.updateBrowserState(url, view?.title.orEmpty(), false)
                                            }
                                        }
                                    }
                                    loadUrl(browserUrl)
                                }
                            },
                            update = { webView ->
                                if (webView.url != browserUrl) {
                                    webView.loadUrl(browserUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            "settings" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().weight(1f)
                ) {
                    item {
                        GlassCard(glowingBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Text("MCP Multi-Server Gateway Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            DiagnosticRow("Total Discovered Tools", "${aiViewModel.totalDiscoveredTools}+ tools across servers")
                            DiagnosticRow("Active Connected Servers", "${aiViewModel.connectedServersCount} of ${mcpServers.size} online")
                            DiagnosticRow("Gemini AI Engine", "Firebase AI Logic (Active)")
                            DiagnosticRow("Credential Protection", "Encrypted BuildConfig & App Check")
                        }
                    }
                    items(mcpServers) { server ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Icon(
                                    imageVector = if (server.connected) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (server.connected) masti.safeGreen else masti.warnAmber
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(server.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${server.endpoint} • ${server.toolCount} tools", style = MaterialTheme.typography.labelSmall, color = masti.mutedText)
                                }
                                OutlinedButton(
                                    onClick = { aiViewModel.toggleServer(server.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(if (server.connected) "Disconnect" else "Connect", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Dialog before sensitive operations
    pendingConfirmationTool?.let { tool ->
        AlertDialog(
            onDismissRequest = { aiViewModel.dismissConfirmation() },
            title = { Text("Authorize Sensitive Tool Execution") },
            text = {
                Column {
                    Text("You are about to execute a sensitive or privileged MCP tool:")
                    Spacer(Modifier.height(8.dp))
                    Text("• Tool: ${tool.name}", fontWeight = FontWeight.Bold, color = masti.neonPurple)
                    Text("• Server: ${tool.serverName}", style = MaterialTheme.typography.bodySmall)
                    Text("• Category: ${tool.category}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Do you want to authorize this action?")
                }
            },
            confirmButton = {
                Button(onClick = { aiViewModel.confirmExecuteTool() }) {
                    Text("Authorize & Execute")
                }
            },
            dismissButton = {
                TextButton(onClick = { aiViewModel.dismissConfirmation() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, status: String) {
    val masti = LocalMastiColors.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(status, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = masti.safeGreen)
    }
}
