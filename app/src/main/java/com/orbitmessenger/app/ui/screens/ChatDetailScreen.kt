package com.orbitmessenger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.orbitmessenger.app.data.FirebaseRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    chatId: String,
    userId: String,
    repository: FirebaseRepository,
    onBack: () -> Unit
) {
    var name by remember(chatId) { mutableStateOf("Conversation") }
    var messages by remember(chatId) { mutableStateOf<List<ChatMessage>?>(null) }
    var loadError by remember(chatId) { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(chatId, userId, repository) {
        try {
            name = repository.getConversationName(chatId, userId)
            repository.listenMessages(chatId).collect {
                messages = it
                loadError = null
            }
        } catch (exception: Exception) {
            loadError = exception.localizedMessage ?: "Couldn't load this conversation."
        }
    }

    LaunchedEffect(messages?.size) {
        val lastIndex = messages?.lastIndex ?: return@LaunchedEffect
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }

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
                        Box(Modifier.size(42.dp)) { Avatar(name, 42.dp) }
                        Spacer(Modifier.width(10.dp))
                        Text(name, style = MaterialTheme.typography.titleMedium)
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
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        enabled = !sending
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(
                        enabled = !sending && draft.isNotBlank(),
                        onClick = {
                            val text = draft
                            sending = true
                            scope.launch {
                                try {
                                    repository.sendMessage(chatId, userId, text)
                                    draft = ""
                                    loadError = null
                                } catch (exception: Exception) {
                                    loadError = exception.localizedMessage ?: "Couldn't send the message."
                                } finally {
                                    sending = false
                                }
                            }
                        }
                    ) {
                        if (sending) CircularProgressIndicator(Modifier.size(20.dp))
                        else Icon(Icons.Default.Send, "Send")
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            loadError?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            when {
                messages == null && loadError == null -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                messages?.isEmpty() == true -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { Text("Say hello to start the conversation.") }
                messages != null -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    items(messages.orEmpty(), key = { it.id }) { message ->
                        MessageBubble(message, sentByMe = message.senderId == userId)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, sentByMe: Boolean) {
    val bubbleColor = if (sentByMe) MaterialTheme.colorScheme.primary else Color(0xFFF0EFF5)
    val textColor = if (sentByMe) Color.White else Color(0xFF1C1B25)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (sentByMe) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 280.dp)
                .background(
                    bubbleColor,
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (sentByMe) 18.dp else 4.dp,
                        bottomEnd = if (sentByMe) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(message.text, color = textColor)
            if (message.time.isNotBlank()) {
                Text(
                    message.time,
                    modifier = Modifier.align(Alignment.End),
                    color = textColor.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
