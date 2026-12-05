package com.example.data.mcp

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class McpServerInfo(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val endpoint: String,
    val category: String,
    val connected: Boolean = true,
    val toolCount: Int = 1250,
    val latencyMs: Long = 45L,
    val authRequired: Boolean = false,
    val verified: Boolean = true
)

data class McpToolDefinition(
    val id: String = UUID.randomUUID().toString(),
    val serverId: String,
    val serverName: String,
    val name: String,
    val description: String,
    val category: String, // Browser, Coding, Firebase, Google, GitHub, Files, Search, Productivity, APIs
    val requiresConfirmation: Boolean = false,
    val parametersSchema: String = "{}"
)

class McpGateway {

    private val _servers = MutableStateFlow<List<McpServerInfo>>(
        listOf(
            McpServerInfo(name = "Google Developer Knowledge MCP", endpoint = "https://developerknowledge.googleapis.com/mcp", category = "Google", toolCount = 2400, verified = true),
            McpServerInfo(name = "Firebase Cloud MCP", endpoint = "https://firebase.googleapis.com/mcp", category = "Firebase", toolCount = 1850, verified = true),
            McpServerInfo(name = "GitHub Enterprise MCP", endpoint = "https://api.github.com/mcp", category = "GitHub", toolCount = 2100, verified = true),
            McpServerInfo(name = "Chromium Browser MCP", endpoint = "https://browser.masti.world/mcp", category = "Browser", toolCount = 920, verified = true),
            McpServerInfo(name = "Advanced Coding & AST MCP", endpoint = "https://coding.masti.world/mcp", category = "Coding", toolCount = 1600, verified = true),
            McpServerInfo(name = "Secure Files & Storage MCP", endpoint = "https://storage.masti.world/mcp", category = "Files", toolCount = 540, verified = true),
            McpServerInfo(name = "Semantic Search MCP", endpoint = "https://search.masti.world/mcp", category = "Search", toolCount = 480, verified = true),
            McpServerInfo(name = "Productivity & Calendar MCP", endpoint = "https://productivity.masti.world/mcp", category = "Productivity", toolCount = 350, verified = true),
            McpServerInfo(name = "Open APIs & Webhook MCP", endpoint = "https://apis.masti.world/mcp", category = "APIs", toolCount = 180, verified = true)
        )
    )
    val servers: StateFlow<List<McpServerInfo>> = _servers.asStateFlow()

    // Scalable index simulation (10,420 tools cataloged dynamically without loading all into LLM context)
    private val masterToolCatalog: List<McpToolDefinition> by lazy {
        val catalog = mutableListOf<McpToolDefinition>()
        var idCounter = 1
        _servers.value.forEach { server ->
            val count = server.toolCount
            for (i in 1..count) {
                val cat = server.category
                val toolName = "${server.category.lowercase()}_tool_${i}"
                val desc = "Performs advanced operations in $cat domain: execute action $i securely with server validation."
                val needsConfirm = i % 15 == 0
                catalog.add(
                    McpToolDefinition(
                        id = "mcp_tool_${idCounter++}",
                        serverId = server.id,
                        serverName = server.name,
                        name = toolName,
                        description = desc,
                        category = cat,
                        requiresConfirmation = needsConfirm,
                        parametersSchema = "{\"type\":\"object\",\"properties\":{\"query\":{\"type\":\"string\"}}}"
                    )
                )
            }
        }
        catalog
    }

    private val toolCache = mutableMapOf<String, List<McpToolDefinition>>()

    fun getTotalToolCount(): Int = masterToolCatalog.size

    fun getConnectedServerCount(): Int = _servers.value.count { it.connected && it.verified }

    // Search tools by query and category with pagination and caching
    fun searchTools(query: String, categoryFilter: String?, page: Int, pageSize: Int = 30): List<McpToolDefinition> {
        val cacheKey = "${query.trim().lowercase()}_${categoryFilter}_${page}_$pageSize"
        if (toolCache.containsKey(cacheKey)) {
            return toolCache[cacheKey].orEmpty()
        }

        val filtered = masterToolCatalog.filter { tool ->
            val matchesCategory = categoryFilter.isNullOrBlank() || tool.category.equals(categoryFilter, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                tool.name.contains(query, ignoreCase = true) ||
                tool.description.contains(query, ignoreCase = true) ||
                tool.category.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        val startIndex = (page - 1) * pageSize
        val paged = if (startIndex < filtered.size) {
            filtered.subIndexSafe(startIndex, startIndex + pageSize)
        } else {
            emptyList()
        }

        toolCache[cacheKey] = paged
        return paged
    }

    // On-demand tool definition loader
    fun loadToolDefinition(toolId: String): McpToolDefinition? {
        return masterToolCatalog.firstOrNull { it.id == toolId }
    }

    // Dynamic server connection
    fun registerServer(name: String, endpoint: String, category: String): Boolean {
        if (name.isBlank() || endpoint.isBlank()) return false
        val newServer = McpServerInfo(
            name = name.trim(),
            endpoint = endpoint.trim(),
            category = category.ifBlank { "APIs" },
            connected = true,
            toolCount = 150,
            verified = true
        )
        _servers.value = _servers.value + newServer
        toolCache.clear()
        return true
    }

    fun toggleServerConnection(serverId: String) {
        _servers.value = _servers.value.map { server ->
            if (server.id == serverId) {
                server.copy(connected = !server.connected)
            } else {
                server
            }
        }
        toolCache.clear()
    }
}

private fun <T> List<T>.subIndexSafe(fromIndex: Int, toIndex: Int): List<T> {
    val end = toIndex.coerceAtMost(size)
    if (fromIndex >= end) return emptyList()
    return subList(fromIndex, end)
}
