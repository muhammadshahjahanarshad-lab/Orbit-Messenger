package com.orbitmessenger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.orbitmessenger.app.data.ChatMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(chatId: String, onBack: () -> Unit) {
    val name = when (chatId) {
        "1" -> "Aisha Khan"
        "2" -> "Design Orbit"
        "3" -> "Hamza"
        "4" -> "Sarah"
        else -> "Travel Circle"
    }
    val messages = remember {
        mutableStateListOf(
            ChatMessage("1", "Hey! Are we still on for today?", false, "12:31"),
            ChatMessage("2", "Yes, absolutely. I have the final designs.", true, "12:34"),
            ChatMessage("3", "Perfect. Send me the link when you're ready.", false, "12:35"),
            ChatMessage("4", "The photos look amazing!", false, "12:45")
        )
    }
    var draft by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(42.dp)
                        ) { Avatar(name, 42.dp) }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text("Online", style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF34C759))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Default.Videocam, "Video call") }
                    IconButton(onClick = {}) { Icon(Icons.Default.Phone, "Voice call") }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(onClick = {}) { Icon(Icons.Default.Add, "Add attachment") }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(onClick = {
                        if (draft.trim().isNotEmpty()) {
                            messages.add(
                                ChatMessage(
                                    "local-${messages.size}",
                                    draft.trim(),
                                    true,
                                    "Now"
                                )
                            )
                            draft = ""
                        }
                    }) { Icon(Icons.Default.Send, "Send") }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                val bubbleColor = if (message.sentByMe)
                    MaterialTheme.colorScheme.primary else Color(0xFFF0EFF5)
                val textColor = if (message.sentByMe) Color.White else Color(0xFF1C1B25)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.sentByMe)
                        Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 280.dp)
                            .background(bubbleColor,
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (message.sentByMe) 18.dp else 4.dp,
                                    bottomEnd = if (message.sentByMe) 4.dp else 18.dp
                                ))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(message.text, color = textColor)
                        Text(message.time, modifier = Modifier.align(Alignment.End),
                            color = textColor.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
