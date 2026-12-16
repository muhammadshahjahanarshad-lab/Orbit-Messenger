package com.orbitmessenger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import com.orbitmessenger.app.data.Conversation
import com.orbitmessenger.app.data.FirebaseRepository
import com.orbitmessenger.app.data.Room
import kotlinx.coroutines.launch

private data class NavItem(val label: String, val icon: ImageVector)

@Composable
fun MainShell(
    repository: FirebaseRepository,
    user: FirebaseUser,
    onOpenChat: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val items = listOf(
        NavItem("Chats", Icons.Default.ChatBubble),
        NavItem("Discover", Icons.Default.VideoCall),
        NavItem("Rooms", Icons.Default.Dashboard),
        NavItem("Profile", Icons.Default.Person)
    )
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> ChatsScreen(repository, user.uid, onOpenChat)
                1 -> DiscoverScreen()
                2 -> RoomsScreen()
                3 -> ProfileScreen(user, repository)
            }
        }
    }
}

@Composable
fun ChatsScreen(repository: FirebaseRepository, userId: String, onOpenChat: (String) -> Unit) {
    var conversations by remember { mutableStateOf<List<Conversation>?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var showNewChat by remember { mutableStateOf(false) }
    var peerId by remember { mutableStateOf("") }
    var createError by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val filtered = conversations.orEmpty().filter {
        it.name.contains(search, ignoreCase = true)
    }

    LaunchedEffect(repository, userId) {
        try {
            repository.listenConversations(userId).collect {
                conversations = it
                loadError = null
            }
        } catch (exception: Exception) {
            loadError = exception.localizedMessage ?: "Couldn't load conversations."
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                peerId = ""
                createError = null
                showNewChat = true
            }) { Icon(Icons.Default.Edit, "New chat") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(20.dp))
            Text("Messages", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search conversations") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            when {
                loadError != null -> Text(loadError.orEmpty(), color = MaterialTheme.colorScheme.error)
                conversations == null -> Box(
                    Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                filtered.isEmpty() -> Text(
                    if (search.isBlank()) "No conversations yet. Start a chat with a user ID."
                    else "No conversations match your search.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(filtered, key = { it.id }) { chat ->
                        ConversationRow(chat) { onOpenChat(chat.id) }
                    }
                }
            }
        }
    }

    if (showNewChat) {
        AlertDialog(
            onDismissRequest = { if (!creating) showNewChat = false },
            title = { Text("Start a conversation") },
            text = {
                Column {
                    Text("Enter the other person's Orbit user ID. They can find theirs on their Profile tab.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = peerId,
                        onValueChange = { peerId = it },
                        label = { Text("User ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    createError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !creating, onClick = {
                    creating = true
                    createError = null
                    scope.launch {
                        try {
                            onOpenChat(repository.createConversation(userId, peerId))
                            showNewChat = false
                        } catch (exception: Exception) {
                            createError = exception.localizedMessage ?: "Couldn't start this conversation."
                        } finally {
                            creating = false
                        }
                    }
                }) {
                    if (creating) CircularProgressIndicator(Modifier.size(20.dp))
                    else Text("Start chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChat = false }, enabled = !creating) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ConversationRow(chat: Conversation, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(chat.name, 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(chat.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(chat.time, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8E8B99))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                chat.message.ifBlank { "Start your conversation" },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF777480),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DiscoverScreen() {
    var searching by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (searching) {
            CircularProgressIndicator(modifier = Modifier.size(112.dp), strokeWidth = 8.dp)
            Spacer(Modifier.height(24.dp))
            Text("Searching for someone...", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text("This feature needs matching and WebRTC setup.", color = Color(0xFF777480))
            Spacer(Modifier.height(24.dp))
            OutlinedButton(onClick = { searching = false }) { Text("Cancel") }
        } else {
            Box(
                Modifier.size(132.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.VideoCall, null, modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(24.dp))
            Text("Meet someone new", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text("Start a random private video chat", color = Color(0xFF777480))
            Spacer(Modifier.height(28.dp))
            Button(onClick = { searching = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Default.VideoCall, null)
                Spacer(Modifier.width(8.dp))
                Text("Start random call")
            }
        }
    }
}

@Composable
fun Avatar(name: String, size: androidx.compose.ui.unit.Dp) {
    val initial = name.firstOrNull()?.uppercase().orEmpty()
    val colorIndex = name.sumOf { it.code }.mod(5)
    val colors = listOf(
        Color(0xFF7567F8), Color(0xFFFF8A65), Color(0xFF26A69A),
        Color(0xFFEC6F91), Color(0xFF5C9CEC)
    )
    Box(
        Modifier.size(size).clip(CircleShape).background(colors[colorIndex]),
        contentAlignment = Alignment.Center
    ) {
        Text(initial, color = Color.White, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun RoomsScreen() {
    val rooms = remember {
        listOf(
            Room("1", "Late Night Stories", "Chill", 128),
            Room("2", "Tech Talk", "Technology", 84),
            Room("3", "Urdu Poetry", "Culture", 256),
            Room("4", "Indie Music Club", "Music", 63)
        )
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Live Rooms", style = MaterialTheme.typography.headlineMedium)
            FilledTonalIconButton(onClick = {}) { Icon(Icons.Default.Add, "Create room") }
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(rooms) { room ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Color(0xFFFFECEC), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "  LIVE  ",
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = Color(0xFFE5484D),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.Group, null, tint = Color(0xFF777480), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${room.listeners}", color = Color(0xFF777480))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(room.title, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(room.category, color = Color(0xFF777480))
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Mic, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Join room")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(user: FirebaseUser, repository: FirebaseRepository) {
    var status by remember { mutableStateOf("Available") }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var signOutError by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(36.dp))
        Avatar(user.displayName ?: user.email ?: "Orbit User", 96.dp)
        Spacer(Modifier.height(12.dp))
        Text(user.displayName ?: user.email?.substringBefore('@') ?: "Orbit User",
            style = MaterialTheme.typography.titleLarge)
        Text(user.email.orEmpty(), color = Color(0xFF777480))
        Spacer(Modifier.height(20.dp))
        OutlinedCard(onClick = { clipboard.setText(AnnotatedString(user.uid)) }) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text("Your user ID (tap to copy)", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(4.dp))
                Text(user.uid, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp)) {
                ProfileRow(Icons.Default.WbSunny, "Status", status) {
                    status = if (status == "Available") "Busy" else "Available"
                }
                HorizontalDivider()
                ProfileRow(Icons.Default.Notifications, "Notifications", "On") {}
                HorizontalDivider()
                ProfileRow(Icons.Default.Lock, "Privacy", "Everyone") {}
                HorizontalDivider()
                ProfileRow(Icons.Default.Info, "Sign out", "") {
                    scope.launch {
                        try {
                            repository.signOut()
                        } catch (exception: Exception) {
                            signOutError = exception.localizedMessage ?: "Couldn't sign out."
                        }
                    }
                }
            }
        }
        signOutError?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (value.isNotEmpty()) {
            Text(value, color = Color(0xFF777480))
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFAAA7B2))
    }
}
