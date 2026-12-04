package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatThread
import com.example.data.model.PublicProfile
import com.example.ui.theme.LocalMastiColors

@Composable
fun GroupChatDialog(
    candidates: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreateGroup: (title: String, members: List<PublicProfile>) -> Unit
) {
    val masti = LocalMastiColors.current
    var groupTitle by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = { Text("New Group Squad", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = groupTitle,
                    onValueChange = { if (it.length <= 40) groupTitle = it },
                    label = { Text("Group Name (e.g. Weekend Gamers)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select Members (${selected.size})", style = MaterialTheme.typography.labelMedium)
                if (candidates.isEmpty()) {
                    Text("No public friends available yet. Add friends via Search!", color = masti.mutedText)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)
                    ) {
                        items(candidates, key = { it.userId }) { user ->
                            val isChecked = user.userId in selected
                            Surface(
                                color = masti.glassSurface,
                                border = BorderStroke(1.dp, masti.subtleBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (isChecked) selected.remove(user.userId) else selected.add(user.userId)
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = {
                                            if (it) selected.add(user.userId) else selected.remove(user.userId)
                                        }
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text(user.displayName, style = MaterialTheme.typography.bodyMedium)
                                        Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = masti.neonPurple)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            NeonGlowButton(
                text = "Create Group",
                enabled = groupTitle.trim().isNotEmpty() && selected.isNotEmpty(),
                onClick = {
                    val chosen = candidates.filter { it.userId in selected }
                    onCreateGroup(groupTitle.trim(), chosen)
                    onDismiss()
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ForwardMessageDialog(
    messagePreview: String,
    threads: List<ChatThread>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSelectThread: (ChatThread) -> Unit
) {
    val masti = LocalMastiColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = masti.secondaryBackground,
        title = { Text("Forward Message", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("\"$messagePreview\"", style = MaterialTheme.typography.bodySmall, color = masti.neonPurple, maxLines = 2)
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
                ) {
                    items(threads, key = { it.id }) { thread ->
                        val title = if (thread.groupChat && thread.groupTitle.isNotBlank()) {
                            thread.groupTitle
                        } else {
                            thread.participantNames.lastOrNull() ?: "Masti Friend"
                        }
                        Surface(
                            color = masti.glassSurface,
                            border = BorderStroke(1.dp, masti.subtleBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectThread(thread)
                                onDismiss()
                            }
                        ) {
                            Text(title, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
