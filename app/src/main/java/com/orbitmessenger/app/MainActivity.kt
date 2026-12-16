package com.orbitmessenger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.orbitmessenger.app.data.FirebaseRepository
import com.orbitmessenger.app.ui.screens.AuthScreen
import com.orbitmessenger.app.ui.screens.ChatDetailScreen
import com.orbitmessenger.app.ui.screens.MainShell
import com.orbitmessenger.app.ui.theme.OrbitMessengerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)?.let {
                FirebaseRepository(
                    com.google.firebase.auth.FirebaseAuth.getInstance(it),
                    FirebaseFirestore.getInstance(it)
                )
            }
        } else {
            val app = FirebaseApp.getInstance()
            FirebaseRepository(
                com.google.firebase.auth.FirebaseAuth.getInstance(app),
                FirebaseFirestore.getInstance(app)
            )
        }

        setContent {
            OrbitMessengerTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    OrbitApp(repository)
                }
            }
        }
    }
}

@Composable
private fun OrbitApp(repository: FirebaseRepository?) {
    if (repository == null) {
        FirebaseSetupScreen()
        return
    }

    val user by repository.authUser.collectAsState(initial = repository.currentUser)
    if (user == null) {
        AuthScreen(repository)
        return
    }

    SignedInNavigation(repository, user!!)
}

@Composable
private fun SignedInNavigation(repository: FirebaseRepository, user: FirebaseUser) {
    var profileReady by remember(user.uid) {
        androidx.compose.runtime.mutableStateOf(false)
    }
    var profileError by remember(user.uid) {
        androidx.compose.runtime.mutableStateOf<String?>(null)
    }
    var retry by remember(user.uid) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(user.uid, retry) {
        try {
            repository.ensureUserProfile(user)
            profileReady = true
            profileError = null
        } catch (exception: Exception) {
            profileError = exception.localizedMessage ?: "Couldn't load your account."
        }
    }
    if (!profileReady) {
        Column(
            modifier = androidx.compose.ui.Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            if (profileError == null) {
                androidx.compose.material3.CircularProgressIndicator()
            } else {
                androidx.compose.material3.Text(
                    profileError.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(androidx.compose.ui.Modifier.height(12.dp))
                androidx.compose.material3.Button(onClick = {
                    profileError = null
                    retry += 1
                }) { androidx.compose.material3.Text("Retry") }
                androidx.compose.material3.TextButton(onClick = {
                    scope.launch { repository.signOut() }
                }) {
                    androidx.compose.material3.Text("Sign out")
                }
            }
        }
        return
    }

    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "main") {
        composable("main") {
            MainShell(
                repository = repository,
                user = user,
                onOpenChat = { chatId -> navController.navigate("chat/$chatId") }
            )
        }
        composable("chat/{chatId}") { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
            ChatDetailScreen(
                chatId = chatId,
                userId = user.uid,
                repository = repository,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun FirebaseSetupScreen() {
    androidx.compose.foundation.layout.Column(
        modifier = androidx.compose.ui.Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        androidx.compose.material3.Text(
            "Connect Firebase",
            style = MaterialTheme.typography.headlineMedium
        )
        androidx.compose.foundation.layout.Spacer(
            androidx.compose.ui.Modifier.height(12.dp)
        )
        androidx.compose.material3.Text(
            "Add your Firebase project's google-services.json to the app folder, " +
                "then enable Email/Password Authentication and Cloud Firestore."
        )
    }
}
