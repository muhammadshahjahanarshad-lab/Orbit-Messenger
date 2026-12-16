package com.orbitmessenger.app.data

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    val authUser: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }
    val currentUser: FirebaseUser? get() = auth.currentUser

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).awaitResult()
        ensureUserProfile(auth.currentUser ?: error("Authentication returned no user"))
    }

    suspend fun register(name: String, email: String, password: String) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).awaitResult()
        val user = result.user ?: error("Account creation returned no user")
        user.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
        ).awaitResult()
        ensureUserProfile(user, name.trim())
    }

    suspend fun signOut() = auth.signOut()

    suspend fun ensureUserProfile(user: FirebaseUser, displayName: String? = null) {
        val ref = firestore.collection("users").document(user.uid)
        val snapshot = ref.get().awaitResult()
        val resolvedName = displayName?.takeIf(String::isNotBlank)
            ?: user.displayName?.takeIf(String::isNotBlank)
            ?: user.email?.substringBefore('@')
            ?: "Orbit user"
        if (!snapshot.exists()) {
            ref.set(
                mapOf(
                    "uid" to user.uid,
                    "displayName" to resolvedName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).awaitResult()
        } else if (snapshot.getString("displayName") != resolvedName) {
            ref.update("displayName", resolvedName).awaitResult()
        }
    }

    fun listenConversations(userId: String): Flow<List<Conversation>> = callbackFlow {
        var registration: ListenerRegistration? = null
        registration = firestore.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    val conversations = snapshot.documents.map { document ->
                        val participants = document.get("participantIds") as? List<*>
                            ?: emptyList<Any>()
                        val peerId = participants.filterIsInstance<String>()
                            .firstOrNull { it != userId }.orEmpty()
                        val names = document.get("participantNames") as? Map<*, *>
                        val updatedAt = document.getTimestamp("updatedAt")?.toDate()
                        Conversation(
                            id = document.id,
                            name = names?.get(peerId) as? String ?: "Orbit user",
                            message = document.getString("lastMessage").orEmpty(),
                            time = updatedAt?.let {
                                java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                    .format(it)
                            }.orEmpty(),
                            peerId = peerId,
                            updatedAtMillis = updatedAt?.time ?: 0
                        )
                    }.sortedByDescending(Conversation::updatedAtMillis)
                    trySend(conversations).isFailure
                }
            }
        awaitClose { registration?.remove() }
    }

    suspend fun createConversation(userId: String, peerIdInput: String): String {
        val peerId = peerIdInput.trim()
        require(peerId.isNotBlank()) { "Enter the other person's user ID." }
        require(peerId != userId) { "You cannot start a chat with yourself." }

        val peerSnapshot = firestore.collection("users").document(peerId).get().awaitResult()
        require(peerSnapshot.exists()) { "No Orbit account was found for that user ID." }

        val existing = firestore.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .get().awaitResult()
            .documents.firstOrNull { document ->
                (document.get("participantIds") as? List<*>)?.contains(peerId) == true
            }
        if (existing != null) return existing.id

        val currentProfile = firestore.collection("users").document(userId).get().awaitResult()
        val currentName = currentProfile.getString("displayName") ?: "Orbit user"
        val peerName = peerSnapshot.getString("displayName") ?: "Orbit user"
        val conversation = firestore.collection("conversations").document()
        conversation.set(
            mapOf(
                "participantIds" to listOf(userId, peerId),
                "participantNames" to mapOf(userId to currentName, peerId to peerName),
                "createdBy" to userId,
                "lastMessage" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).awaitResult()
        return conversation.id
    }

    fun listenMessages(conversationId: String): Flow<List<ChatMessage>> = callbackFlow {
        var registration: ListenerRegistration? = null
        registration = firestore.collection("conversations").document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    val messages = snapshot.documents.map { document ->
                        ChatMessage(
                            id = document.id,
                            text = document.getString("text").orEmpty(),
                            senderId = document.getString("senderId").orEmpty(),
                            time = document.getTimestamp("createdAt")?.toDate()?.let {
                                java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                    .format(it)
                            }.orEmpty()
                        )
                    }
                    trySend(messages).isFailure
                }
            }
        awaitClose { registration?.remove() }
    }

    suspend fun getConversationName(conversationId: String, userId: String): String {
        val snapshot = firestore.collection("conversations").document(conversationId)
            .get().awaitResult()
        val participants = snapshot.get("participantIds") as? List<*>
            ?: return "Conversation"
        val peerId = participants.filterIsInstance<String>().firstOrNull { it != userId }
            ?: return "Conversation"
        val names = snapshot.get("participantNames") as? Map<*, *>
        return names?.get(peerId) as? String ?: "Orbit user"
    }

    suspend fun sendMessage(conversationId: String, senderId: String, text: String) {
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Message cannot be empty." }
        require(cleanText.length <= 4000) { "Messages must be 4,000 characters or fewer." }
        val conversation = firestore.collection("conversations").document(conversationId)
        val batch = firestore.batch()
        batch.set(
            conversation.collection("messages").document(),
            mapOf(
                "text" to cleanText,
                "senderId" to senderId,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            conversation,
            mapOf("lastMessage" to cleanText, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.commit().awaitResult()
    }

}

private suspend fun <T> Task<T>.awaitResult(): T =
    suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }
