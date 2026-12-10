package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.auth.FOUNDER_ADMIN_EMAIL
import com.example.model.AdminEntry
import com.example.model.ChatFolder
import com.example.model.ChatMessage
import com.example.model.ChatPref
import com.example.model.ChatRoom
import com.example.model.Contact
import com.example.model.DevLogEntry
import com.example.model.ExlGift
import com.example.model.PremiumTransaction
import com.example.model.PremiumWallet
import com.example.model.PublicHandle
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.UserStory
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExlgramRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        FirebaseAuth.getInstance()
    )

    private val _devLogs = MutableStateFlow<List<DevLogEntry>>(emptyList())
    val devLogs: StateFlow<List<DevLogEntry>> = _devLogs.asStateFlow()

    fun addDevLog(tag: String, message: String) {
        val time = DEV_LOG_FMT.get()?.format(Date()) ?: ""
        val updated = (listOf(DevLogEntry(time = time, tag = tag, message = message)) + _devLogs.value).take(60)
        _devLogs.value = updated
    }

    fun clearDevLogs() {
        _devLogs.value = emptyList()
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Требуется авторизация перед обращением к Firestore.")
    }

    fun isFounderVerified(user: FirebaseUser? = auth.currentUser): Boolean {
        return user != null &&
            user.email.equals(FOUNDER_ADMIN_EMAIL, ignoreCase = true) &&
            user.isEmailVerified
    }

    fun verifyPremiumPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.isEmpty()) return false
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$PREMIUM_PIN_SALT:$clean".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return digest == PREMIUM_PIN_SHA256
    }

    private fun sanitizeHandle(raw: String, fallbackUid: String): String {
        val cleaned = raw.lowercase()
            .replace(NON_HANDLE_CHAR_REGEX, "_")
            .replace(MULTI_UNDERSCORE_REGEX, "_")
            .trim('_')
        val candidate = if (cleaned.length >= 3) cleaned.take(24) else "user_${fallbackUid.take(6).lowercase()}"
        return candidate.take(32)
    }

    private fun safeHandleId(username: String, uid: String): String {
        val base = sanitizeHandle(username, uid)
        return if (base.length >= 3) base else "u_${uid.take(8).lowercase()}"
    }

    // --- BOOTSTRAP ON SIGN IN ---
    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val isFounder = isFounderVerified(user)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()

            val emailLocalPart = user.email?.substringBefore("@")
            val isSyntheticUsernameEmail = user.email?.endsWith("@users.exlgram.app") == true
            val rawName = user.displayName?.takeIf { it.isNotBlank() }
                ?: if (isFounder) "Roman (Dev)" else emailLocalPart?.replace('_', ' ') ?: "Exlgram User"
            val displayName = rawName.trim().take(80).ifBlank { "Exlgram User" }
            val photoUrl = user.photoUrl?.toString()?.take(1000)

            var currentUsername: String
            if (!userSnap.exists()) {
                val finalHandle = if (isSyntheticUsernameEmail && !emailLocalPart.isNullOrBlank()) {
                    val requested = safeHandleId(emailLocalPart, uid)
                    val existingHandle = db.collection("handles").document(requested).get().await()
                    if (!existingHandle.exists() || existingHandle.getString("userId") == uid) requested
                    else safeHandleId("${requested.take(25)}_${uid.take(4)}", uid)
                } else {
                    val baseHandle = sanitizeHandle(emailLocalPart ?: displayName, uid)
                    safeHandleId("${baseHandle.take(25)}_${uid.take(4).lowercase()}", uid)
                }
                currentUsername = finalHandle

                val profileMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "username" to finalHandle,
                    "bio" to if (isFounder) "Основатель и разработчик Exlgram Google" else "На связи в Exlgram Google",
                    "photoUrl" to photoUrl,
                    "online" to true,
                    "premiumActive" to isFounder,
                    "premiumBadge" to if (isFounder) "sparkle" else null,
                    "roleBadge" to if (isFounder) "dev" else "user",
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(profileMap).await()

                val handleRef = db.collection("handles").document(finalHandle)
                if (!handleRef.get().await().exists()) {
                    val handleMap = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "username" to finalHandle,
                        "displayName" to displayName,
                        "bio" to if (isFounder) "Основатель и разработчик Exlgram Google" else "На связи в Exlgram Google",
                        "photoUrl" to photoUrl,
                        "discoverable" to true,
                        "premiumActive" to isFounder,
                        "roleBadge" to if (isFounder) "dev" else "user",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    handleRef.set(handleMap).await()
                }
            } else {
                currentUsername = userSnap.getString("username") ?: safeHandleId("user_${uid.take(6)}", uid)
                val updates = mutableMapOf<String, Any>(
                    "online" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isFounder && userSnap.getString("roleBadge") != "dev") {
                    updates["roleBadge"] = "dev"
                }
                userRef.update(updates).await()
            }

            // Ensure private settings exist
            val settingsRef = userRef.collection("private").document("settings")
            if (!settingsRef.get().await().exists()) {
                val settingsMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "email" to user.email?.take(200),
                    "themeMode" to "system",
                    "dynamicColor" to false,
                    "compactBubbles" to true,
                    "compactMode" to true,
                    "motionEffects" to false,
                    "chatWallpaper" to "google_aurora",
                    "blurLevel" to "medium",
                    "showLastSeen" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                settingsRef.set(settingsMap).await()
            }

            // Ensure private wallet exists
            val walletRef = userRef.collection("private").document("wallet")
            if (!walletRef.get().await().exists()) {
                val initialBalance = if (isFounder) 2500L else 0L
                val walletMap = mapOf(
                    "userId" to uid,
                    "exlBalance" to initialBalance,
                    "vaultUnlocked" to isFounder,
                    "activePlan" to if (isFounder) "exl_premium" else "free",
                    "activeBadge" to "sparkle",
                    "unlockedPerks" to if (isFounder) listOf("reactions_plus", "aurora_wallpapers", "super_limits") else emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                walletRef.set(walletMap).await()
            }

            // Bootstrap /admins/{uid} doc if founder verified
            if (isFounder) {
                val adminRef = db.collection("admins").document(uid)
                if (!adminRef.get().await().exists()) {
                    adminRef.set(
                        mapOf(
                            "userId" to uid,
                            "role" to "dev",
                            "email" to (user.email ?: FOUNDER_ADMIN_EMAIL),
                            "grantedBy" to "system_founder",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    db.collection("handles").document(currentUsername).update(
                        mapOf("roleBadge" to "dev", "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }

            // Ensure Saved Messages cloud chat exists
            val savedChatId = "saved_$uid"
            val savedRef = db.collection("chats").document(savedChatId)
            if (!savedRef.get().await().exists()) {
                val savedChat = mapOf(
                    "ownerId" to uid,
                    "type" to "saved",
                    "visibility" to "private",
                    "title" to "Избранное",
                    "description" to "Личное облачное хранилище для заметок, ссылок и пересланных сообщений",
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "memberNames" to mapOf(uid to displayName),
                    "memberCount" to 1,
                    "boostCount" to 0,
                    "lastMessageText" to "Ваше облачное пространство Exlgram готово",
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to "Избранное",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                savedRef.set(savedChat).await()
            }
            addDevLog("Auth", "Инициализирован профиль @$currentUsername (dev=$isFounder)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            addDevLog("Error", "ensureUserInitialized: ${e.message}")
            handleFirestoreError(e, OperationType.WRITE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    // --- REALTIME OBSERVATION STREAMS ---
    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeUserSettings(uid: String): Flow<UserSettings> = flow {
        val path = "users/$uid/private/settings"
        emitAll(
            db.collection("users").document(uid).collection("private").document("settings")
                .snapshots()
                .map { snap ->
                    snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserSettings(userId = uid)
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeWallet(uid: String): Flow<PremiumWallet> = flow {
        val path = "users/$uid/private/wallet"
        emitAll(
            db.collection("users").document(uid).collection("private").document("wallet")
                .snapshots()
                .map { snap ->
                    snap.toObject(PremiumWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PremiumWallet(userId = uid)
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid) }
        )
    }

    fun observePremiumTransactions(uid: String): Flow<List<PremiumTransaction>> = flow {
        val path = "users/$uid/premium_txs"
        emitAll(
            db.collection("users").document(uid).collection("premium_txs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PremiumTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAdminEntry(uid: String): Flow<AdminEntry?> = flow {
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(AdminEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        emit(null)
                    } else {
                        logFlowError(error, OperationType.GET, path, uid)
                    }
                }
        )
    }

    fun observeAllUsersForAdmin(uid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        emit(emptyList())
                    } else {
                        logFlowError(error, OperationType.LIST, path, uid)
                    }
                }
        )
    }

    fun observeAllAdminsForAdmin(uid: String): Flow<List<AdminEntry>> = flow {
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        emit(emptyList())
                    } else {
                        logFlowError(error, OperationType.LIST, path, uid)
                    }
                }
        )
    }

    fun observeMyChats(uid: String): Flow<List<ChatRoom>> = flow {
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePublicChats(uid: String): Flow<List<ChatRoom>> = flow {
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.memberCount }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeChat(chatId: String, uid: String): Flow<ChatRoom?> = flow {
        val path = "chats/$chatId"
        emitAll(
            db.collection("chats").document(chatId)
                .snapshots()
                .map { snap -> snap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeMessages(chatId: String, isPublic: Boolean, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "chats/$chatId/messages"
        val query = if (isPublic) {
            db.collection("chats").document(chatId).collection("messages")
                .whereEqualTo("visibility", "public")
        } else {
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeChatGifts(chatId: String, uid: String): Flow<Map<String, ExlGift>> = flow {
        val path = "gifts"
        emitAll(
            db.collection("gifts")
                .whereEqualTo("chatId", chatId)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExlGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.id }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) emit(emptyMap())
                    else logFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeStories(uid: String): Flow<List<UserStory>> = flow {
        val path = "stories"
        emitAll(
            db.collection("stories")
                .snapshots()
                .map { snap ->
                    val cutoffMillis = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
                    snap.toObjects(UserStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) emit(emptyList())
                    else logFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeChatPrefs(uid: String): Flow<Map<String, ChatPref>> = flow {
        val path = "users/$uid/chat_prefs"
        emitAll(
            db.collection("users").document(uid).collection("chat_prefs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatPref::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.chatId }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeFolders(uid: String): Flow<List<ChatFolder>> = flow {
        val path = "users/$uid/folders"
        emitAll(
            db.collection("users").document(uid).collection("folders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeContacts(uid: String): Flow<List<Contact>> = flow {
        val path = "users/$uid/contacts"
        emitAll(
            db.collection("users").document(uid).collection("contacts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Contact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeDiscoverableHandles(uid: String): Flow<List<PublicHandle>> = flow {
        val path = "handles"
        emitAll(
            db.collection("handles")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            addDevLog("FirestoreError", "$op $path: ${exceptionToLog.message}")
            handleFirestoreError(exceptionToLog, op, path, auth)
        }
        throw error
    }

    // --- STORIES ---
    suspend fun publishStory(
        profile: UserProfile,
        caption: String,
        imageBase64: String?,
        accentColor: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("stories").document()
        return try {
            requireUserId()
            val cleanCaption = caption.trim().take(240)
            require(cleanCaption.isNotEmpty() || !imageBase64.isNullOrBlank()) {
                "Добавьте текст или фото для истории"
            }
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to profile.displayName.take(80).ifBlank { "Exlgram" },
                "authorUsername" to profile.username.take(32),
                "authorAvatar" to profile.effectivePhoto()?.take(60000),
                "caption" to cleanCaption,
                "imageBase64" to imageBase64?.take(300000),
                "accentColor" to accentColor.take(16),
                "viewedByUids" to listOf(uid),
                "reactions" to emptyMap<String, List<String>>(),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            addDevLog("Stories", "Опубликована история (${accentColor})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path, auth)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: UserStory) {
        val uid = auth.currentUser?.uid ?: return
        if (story.id.isBlank() || uid in story.viewedByUids || story.viewedByUids.size >= 100) return
        runCatching {
            db.collection("stories").document(story.id)
                .update("viewedByUids", (story.viewedByUids + uid).distinct().take(100))
                .await()
        }
    }

    suspend fun reactToStory(story: UserStory, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "stories/${story.id}"
        return try {
            requireUserId()
            val updated = story.reactions.toMutableMap()
            val list = updated[emoji]?.toMutableList() ?: mutableListOf()
            if (uid in list) list.remove(uid) else list.add(uid)
            if (list.isEmpty()) updated.remove(emoji) else updated[emoji] = list
            db.document(path).update("reactions", updated).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    // --- EXL PREMIUM, PASSCODE VAULT & GIFTS ---
    private suspend fun recordPremiumTx(uid: String, type: String, amount: Long, description: String) {
        runCatching {
            db.collection("users").document(uid).collection("premium_txs").document().set(
                mapOf(
                    "userId" to uid,
                    "type" to type,
                    "amount" to amount,
                    "description" to description.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun unlockPremiumVault(pin: String): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/wallet"
        return try {
            requireUserId()
            if (!verifyPremiumPin(pin)) {
                return Result.failure(IllegalArgumentException("Неверный пароль доступа к Exl premium"))
            }
            val walletRef = db.document(path)
            val snap = walletRef.get().await()
            val current = snap.toObject(PremiumWallet::class.java)
            if (current == null) {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "exlBalance" to 500L,
                        "vaultUnlocked" to true,
                        "activePlan" to "free",
                        "activeBadge" to "sparkle",
                        "unlockedPerks" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recordPremiumTx(uid, "unlock", 500L, "Открытие сейфа Exl premium (+500 бонус)")
                addDevLog("Premium", "Сейф открыт, начислено 500 Exl premium")
                Result.success(500L)
            } else {
                val shouldGrantWelcomeBonus = !current.vaultUnlocked && current.exlBalance == 0L
                val newBalance = if (shouldGrantWelcomeBonus) 500L else current.exlBalance
                walletRef.update(
                    mapOf(
                        "vaultUnlocked" to true,
                        "exlBalance" to newBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (shouldGrantWelcomeBonus) {
                    recordPremiumTx(uid, "unlock", 500L, "Приветственный бонус сейфа Exl premium")
                }
                addDevLog("Premium", "Доступ к Exl premium разблокирован")
                Result.success(newBalance)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun lockPremiumVault(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/wallet"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "vaultUnlocked" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun activatePremiumSubscription(cost: Long = 100L, badgeKey: String = "sparkle"): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val walletPath = "users/$uid/private/wallet"
        return try {
            requireUserId()
            val walletSnap = db.document(walletPath).get().await()
            val wallet = walletSnap.toObject(PremiumWallet::class.java)
                ?: return Result.failure(IllegalStateException("Кошелёк Exl premium не найден"))
            val charge = if (wallet.activePlan == "exl_premium") 0L else cost
            require(wallet.exlBalance >= charge) {
                "Недостаточно Exl premium (нужно $charge, доступно ${wallet.exlBalance})"
            }
            val updatedPerks = (wallet.unlockedPerks + "reactions_plus" + "aurora_wallpapers" + "super_limits").distinct()
            val userRef = db.collection("users").document(uid)
            val profile = userRef.get().await().toObject(UserProfile::class.java)

            val batch = db.batch()
            batch.update(
                db.document(walletPath),
                mapOf(
                    "exlBalance" to (wallet.exlBalance - charge),
                    "activePlan" to "exl_premium",
                    "activeBadge" to badgeKey.take(24),
                    "unlockedPerks" to updatedPerks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "premiumActive" to true,
                    "premiumBadge" to badgeKey.take(24),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (profile != null && profile.username.isNotBlank()) {
                batch.update(
                    db.collection("handles").document(profile.username),
                    mapOf("premiumActive" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()

            if (charge > 0L) {
                recordPremiumTx(uid, "perk", -charge, "Активация подписки Exl premium")
            }
            addDevLog("Premium", "Подписка Exl premium активна (значок: $badgeKey)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, walletPath, auth)
            Result.failure(e)
        }
    }

    suspend fun unlockPremiumPerk(perkKey: String, perkTitle: String, cost: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val walletPath = "users/$uid/private/wallet"
        return try {
            requireUserId()
            val wallet = db.document(walletPath).get().await().toObject(PremiumWallet::class.java)
                ?: return Result.failure(IllegalStateException("Кошелёк не найден"))
            if (perkKey in wallet.unlockedPerks) return Result.success(Unit)
            require(wallet.exlBalance >= cost) {
                "Недостаточно Exl premium (требуется $cost)"
            }
            db.document(walletPath).update(
                mapOf(
                    "exlBalance" to (wallet.exlBalance - cost),
                    "unlockedPerks" to (wallet.unlockedPerks + perkKey).distinct().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordPremiumTx(uid, "perk", -cost, "Привилегия: $perkTitle")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, walletPath, auth)
            Result.failure(e)
        }
    }

    suspend fun boostPublicChat(chat: ChatRoom, cost: Long = 25L): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val walletPath = "users/$uid/private/wallet"
        return try {
            requireUserId()
            val wallet = db.document(walletPath).get().await().toObject(PremiumWallet::class.java)
                ?: return Result.failure(IllegalStateException("Откройте сейф Exl premium в Настройках"))
            require(wallet.vaultUnlocked) { "Сначала откройте сейф Exl premium" }
            require(wallet.exlBalance >= cost) { "Недостаточно Exl premium для буста ($cost)" }

            val batch = db.batch()
            batch.update(
                db.document(walletPath),
                mapOf(
                    "exlBalance" to (wallet.exlBalance - cost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "boostCount" to (chat.boostCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            recordPremiumTx(uid, "boost", -cost, "Буст канала «${chat.title}»")
            addDevLog("Boost", "Канал ${chat.title} получил буст")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}", auth)
            Result.failure(e)
        }
    }

    suspend fun sendExlGiftInChat(
        chat: ChatRoom,
        senderName: String,
        senderPhotoUrl: String?,
        recipientUid: String,
        amount: Long,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val walletPath = "users/$uid/private/wallet"
        return try {
            requireUserId()
            require(recipientUid != uid && recipientUid in chat.memberUids) {
                "Выберите получателя из участников чата"
            }
            require(amount in 1L..50000L) { "Сумма подарка должна быть от 1 до 50 000 Exl" }
            val wallet = db.document(walletPath).get().await().toObject(PremiumWallet::class.java)
                ?: return Result.failure(IllegalStateException("Откройте сейф Exl premium"))
            require(wallet.vaultUnlocked) { "Сначала введите пароль сейфа Exl premium" }
            require(wallet.exlBalance >= amount) { "Недостаточно средств (баланс: ${wallet.exlBalance})" }

            val giftRef = db.collection("gifts").document()
            val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
            val cleanNote = note.trim().take(160)
            val recipientName = chat.memberNames[recipientUid] ?: "Участнику"

            val giftPayload = mutableMapOf<String, Any?>(
                "chatId" to chat.id,
                "senderUid" to uid,
                "senderName" to senderName.take(80).ifBlank { "Пользователь" },
                "recipientUid" to recipientUid,
                "memberUids" to chat.memberUids.ifEmpty { listOf(uid, recipientUid) },
                "amount" to amount,
                "note" to cleanNote.ifBlank { null },
                "claimed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val msgText = if (cleanNote.isBlank()) {
                "Подарок $amount Exl premium для $recipientName"
            } else {
                "Подарок $amount Exl premium для $recipientName: $cleanNote"
            }
            val msgPayload = mutableMapOf<String, Any?>(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to senderName.take(80).ifBlank { "Пользователь" },
                "senderPhotoUrl" to senderPhotoUrl?.take(1000),
                "visibility" to chat.visibility,
                "memberUids" to chat.memberUids.ifEmpty { listOf(uid) },
                "messageType" to "gift",
                "text" to msgText.take(4000),
                "giftId" to giftRef.id,
                "giftAmount" to amount,
                "silent" to false,
                "reactions" to emptyMap<String, List<String>>(),
                "readByUids" to listOf(uid),
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.update(
                db.document(walletPath),
                mapOf(
                    "exlBalance" to (wallet.exlBalance - amount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(giftRef, giftPayload)
            batch.set(msgRef, msgPayload)
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessageText" to "🎁 Подарок: $amount Exl premium".take(500),
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to senderName.take(80).ifBlank { "Пользователь" },
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            recordPremiumTx(uid, "gift_sent", -amount, "Подарок для $recipientName")
            addDevLog("Gift", "Отправлен подарок $amount Exl в чат ${chat.id}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, walletPath, auth)
            Result.failure(e)
        }
    }

    suspend fun claimExlGift(giftId: String): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val giftPath = "gifts/$giftId"
        val walletPath = "users/$uid/private/wallet"
        return try {
            requireUserId()
            val gift = db.document(giftPath).get().await().toObject(ExlGift::class.java)
                ?: return Result.failure(IllegalStateException("Подарок не найден"))
            require(!gift.claimed) { "Этот подарок уже получен" }
            require(gift.recipientUid == uid) { "Этот подарок предназначен другому пользователю" }

            val wallet = db.document(walletPath).get().await().toObject(PremiumWallet::class.java)
                ?: return Result.failure(IllegalStateException("Кошелёк Exl premium не найден"))

            val batch = db.batch()
            batch.update(
                db.document(giftPath),
                mapOf(
                    "claimed" to true,
                    "claimedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.document(walletPath),
                mapOf(
                    "exlBalance" to (wallet.exlBalance + gift.amount),
                    "lastClaimedGiftId" to giftId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            recordPremiumTx(uid, "gift_received", gift.amount, "Подарок от ${gift.senderName}")
            addDevLog("Gift", "Получен подарок +${gift.amount} Exl ($giftId)")
            Result.success(gift.amount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, giftPath, auth)
            Result.failure(e)
        }
    }

    // --- ADMIN & DEVELOPER PANEL MUTATIONS ---
    suspend fun adminGrantExlPremium(targetUid: String, targetName: String, amount: Long): Result<Unit> {
        val myUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val walletPath = "users/$targetUid/private/wallet"
        return try {
            requireUserId()
            require(amount > 0L && amount <= 100000L) { "Сумма должна быть от 1 до 100 000" }
            val walletRef = db.document(walletPath)
            val snap = walletRef.get().await()
            if (!snap.exists()) {
                walletRef.set(
                    mapOf(
                        "userId" to targetUid,
                        "exlBalance" to amount,
                        "vaultUnlocked" to true,
                        "activePlan" to "free",
                        "activeBadge" to "sparkle",
                        "unlockedPerks" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val cur = snap.getLong("exlBalance") ?: 0L
                walletRef.update(
                    mapOf(
                        "exlBalance" to (cur + amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordPremiumTx(targetUid, "admin_grant", amount, "Начисление от администратора")
            addDevLog("Admin", "Начислено +$amount Exl premium для $targetName (от $myUid)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, walletPath, auth)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserRole(targetUid: String, targetUsername: String, newRole: String): Result<Unit> {
        val myUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            require(newRole in listOf("user", "admin", "dev"))
            db.collection("users").document(targetUid).update(
                mapOf(
                    "roleBadge" to newRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetUsername.isNotBlank()) {
                runCatching {
                    db.collection("handles").document(targetUsername).update(
                        mapOf("roleBadge" to newRole, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
            val adminRef = db.collection("admins").document(targetUid)
            if (newRole == "user") {
                runCatching { adminRef.delete().await() }
            } else {
                adminRef.set(
                    mapOf(
                        "userId" to targetUid,
                        "role" to newRole,
                        "grantedBy" to myUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            addDevLog("Admin", "Роль @$targetUsername изменена на $newRole")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid", auth)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePublicChat(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            addDevLog("Admin", "Удалён публичный чат $chatId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun syncFounderPrivileges(user: FirebaseUser): Result<Unit> {
        return try {
            user.reload().await()
            val refreshed = auth.currentUser ?: user
            ensureUserInitialized(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- PROFILE & SETTINGS MUTATIONS ---
    suspend fun updateProfile(
        displayName: String,
        newUsername: String,
        bio: String,
        discoverable: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Имя не может быть пустым" }
            val cleanHandle = newUsername.trim().lowercase().removePrefix("@")
            require(cleanHandle.matches(HANDLE_REGEX)) {
                "Username должен содержать 3–32 символа (a-z, 0-9, _)"
            }
            val cleanBio = bio.trim().take(200)

            val userRef = db.collection("users").document(uid)
            val currentProfile = userRef.get().await().toObject(UserProfile::class.java)
            val oldHandle = currentProfile?.username

            if (oldHandle != cleanHandle) {
                val newHandleDoc = db.collection("handles").document(cleanHandle).get().await()
                if (newHandleDoc.exists() && newHandleDoc.getString("userId") != uid) {
                    return Result.failure(IllegalArgumentException("Имя пользователя @$cleanHandle уже занято"))
                }
            }

            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val handleRef = db.collection("handles").document(cleanHandle)
            if (handleRef.get().await().exists()) {
                handleRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "bio" to cleanBio,
                        "discoverable" to discoverable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val handlePayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "username" to cleanHandle,
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "photoUrl" to currentProfile?.photoUrl,
                    "avatarBase64" to currentProfile?.avatarBase64,
                    "emojiStatus" to currentProfile?.emojiStatus,
                    "discoverable" to discoverable,
                    "premiumActive" to (currentProfile?.premiumActive ?: false),
                    "roleBadge" to (currentProfile?.roleBadge ?: "user"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                handleRef.set(handlePayload).await()
            }

            if (!oldHandle.isNullOrBlank() && oldHandle != cleanHandle) {
                runCatching { db.collection("handles").document(oldHandle).delete().await() }
            }
            addDevLog("Profile", "Профиль @$cleanHandle сохранён")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    suspend fun updateProfileAvatar(avatarBase64: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            requireUserId()
            val clean = avatarBase64?.take(60000) ?: ""
            val userRef = db.document(path)
            val profile = userRef.get().await().toObject(UserProfile::class.java)

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "avatarBase64" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (profile != null && profile.username.isNotBlank()) {
                batch.update(
                    db.collection("handles").document(profile.username),
                    mapOf("avatarBase64" to clean, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            addDevLog("Profile", "Аватар обновлён")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun updateEmojiStatus(emoji: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            requireUserId()
            val clean = emoji?.trim()?.take(16) ?: ""
            val userRef = db.document(path)
            val profile = userRef.get().await().toObject(UserProfile::class.java)

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "emojiStatus" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (profile != null && profile.username.isNotBlank()) {
                batch.update(
                    db.collection("handles").document(profile.username),
                    mapOf("emojiStatus" to clean, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        themeMode: String,
        dynamicColor: Boolean,
        compactBubbles: Boolean,
        compactMode: Boolean,
        motionEffects: Boolean,
        chatWallpaper: String,
        blurLevel: String,
        showLastSeen: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/settings"
        return try {
            requireUserId()
            require(themeMode in listOf("system", "light", "dark"))
            require(blurLevel in listOf("soft", "medium", "vivid"))
            db.document(path).update(
                mapOf(
                    "themeMode" to themeMode,
                    "dynamicColor" to dynamicColor,
                    "compactBubbles" to compactBubbles,
                    "compactMode" to compactMode,
                    "motionEffects" to motionEffects,
                    "chatWallpaper" to chatWallpaper.take(40),
                    "blurLevel" to blurLevel,
                    "showLastSeen" to showLastSeen,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("users").document(uid).update(
                mapOf(
                    "online" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ExlgramRepo", "Failed to update online status: ${e.message}")
        }
    }

    // --- CHATS, GROUPS, CHANNELS ---
    suspend fun createOrOpenDirectChat(myProfile: UserProfile, target: PublicHandle): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = target.userId
        val chatId = if (uid < targetUid) "dm_${uid}_${targetUid}" else "dm_${targetUid}_${uid}"
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val chatRef = db.collection("chats").document(chatId)
            if (!chatRef.get().await().exists()) {
                val names = mapOf(uid to myProfile.displayName, targetUid to target.displayName)
                val photos = buildMap {
                    myProfile.photoUrl?.let { put(uid, it) }
                    target.photoUrl?.let { put(targetUid, it) }
                }
                val payload = mutableMapOf<String, Any?>(
                    "ownerId" to uid,
                    "type" to "direct",
                    "visibility" to "private",
                    "title" to target.displayName.take(100),
                    "description" to "@${target.username}",
                    "photoUrl" to target.photoUrl,
                    "memberUids" to listOf(uid, targetUid),
                    "adminUids" to listOf(uid, targetUid),
                    "memberNames" to names,
                    "memberPhotos" to photos.takeIf { it.isNotEmpty() },
                    "memberCount" to 2,
                    "boostCount" to 0,
                    "lastMessageText" to "Чат создан",
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to myProfile.displayName.take(80),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                chatRef.set(payload).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun createGroupOrChannel(
        myProfile: UserProfile,
        type: String,
        isPublic: Boolean,
        title: String,
        description: String,
        invitedMemberUids: List<String> = emptyList(),
        invitedMemberNames: Map<String, String> = emptyMap()
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val chatRef = db.collection("chats").document()
        val chatId = chatRef.id
        return try {
            requireUserId()
            require(type in listOf("group", "channel"))
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Название не может быть пустым" }
            val cleanDesc = description.trim().take(300)
            val allMembers = (listOf(uid) + invitedMemberUids).distinct().take(50)
            val names = (invitedMemberNames + (uid to myProfile.displayName)).filterKeys { it in allMembers }

            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "type" to type,
                "visibility" to if (isPublic) "public" else "private",
                "title" to cleanTitle,
                "description" to cleanDesc.ifBlank { null },
                "memberUids" to allMembers,
                "adminUids" to listOf(uid),
                "memberNames" to names,
                "memberCount" to allMembers.size,
                "boostCount" to 0,
                "lastMessageText" to if (type == "channel") "Канал создан" else "Группа создана",
                "lastMessageSenderId" to uid,
                "lastMessageSenderName" to myProfile.displayName.take(80),
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            chatRef.set(payload).await()
            addDevLog("Chat", "Создан $type «$cleanTitle»")
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId", auth)
            Result.failure(e)
        }
    }

    suspend fun updateChatMetadata(chatId: String, title: String, description: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Название не может быть пустым" }
            db.document(path).update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun addMemberToChat(chat: ChatRoom, memberUid: String, memberName: String): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            val updatedMembers = (chat.memberUids + memberUid).distinct().take(50)
            val updatedNames = chat.memberNames.toMutableMap().apply {
                put(memberUid, memberName.take(80))
            }
            db.document(path).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "memberNames" to updatedNames,
                    "memberCount" to updatedMembers.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun removeMemberFromChat(chat: ChatRoom, targetUid: String): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            require(targetUid != chat.ownerId) { "Нельзя удалить создателя" }
            val updatedMembers = chat.memberUids.filter { it != targetUid }
            val updatedAdmins = chat.adminUids.filter { it != targetUid }
            val updatedNames = chat.memberNames.filterKeys { it != targetUid }
            db.document(path).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "adminUids" to updatedAdmins.ifEmpty { listOf(chat.ownerId) },
                    "memberNames" to updatedNames,
                    "memberCount" to updatedMembers.size.coerceAtLeast(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun toggleChatAdmin(chat: ChatRoom, targetUid: String): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            require(targetUid != chat.ownerId) { "Роль создателя неизменна" }
            val updatedAdmins = if (targetUid in chat.adminUids) {
                chat.adminUids.filter { it != targetUid }
            } else {
                (chat.adminUids + targetUid).distinct().take(20)
            }
            db.document(path).update(
                mapOf(
                    "adminUids" to updatedAdmins.ifEmpty { listOf(chat.ownerId) },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun joinOrLeavePublicChat(chat: ChatRoom, join: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "chats/${chat.id}"
        return try {
            requireUserId()
            val updatedMembers = if (join) {
                (chat.memberUids + uid).distinct()
            } else {
                chat.memberUids.filter { it != uid }
            }
            if (updatedMembers.isEmpty()) {
                return Result.failure(IllegalStateException("Владелец не может покинуть пустой чат"))
            }
            db.collection("chats").document(chat.id).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "memberCount" to updatedMembers.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    // --- MESSAGES (OPTIMIZED BATCH WRITES), REPLIES, FORWARDS, POLLS, REACTIONS ---
    suspend fun sendMessage(
        chat: ChatRoom,
        senderName: String,
        senderPhotoUrl: String?,
        text: String,
        imageBase64: String? = null,
        replyTo: ChatMessage? = null,
        forwardedFromName: String? = null,
        silent: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
        val path = msgRef.path
        return try {
            requireUserId()
            val cleanText = text.trim().take(4000)
            require(cleanText.isNotEmpty() || !imageBase64.isNullOrBlank()) { "Сообщение не может быть пустым" }
            val msgType = if (!imageBase64.isNullOrBlank()) "image" else "text"

            val payload = mutableMapOf<String, Any?>(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to senderName.take(80).ifBlank { "Пользователь" },
                "senderPhotoUrl" to senderPhotoUrl?.take(1000),
                "visibility" to chat.visibility,
                "memberUids" to chat.memberUids.ifEmpty { listOf(uid) },
                "messageType" to msgType,
                "text" to cleanText,
                "imageBase64" to imageBase64?.take(350000),
                "silent" to silent,
                "replyToMessageId" to replyTo?.id?.take(128),
                "replyToSenderName" to replyTo?.senderName?.take(80),
                "replyToText" to replyTo?.text?.ifBlank { "Фото" }?.take(300),
                "forwardedFromName" to forwardedFromName?.take(80),
                "reactions" to emptyMap<String, List<String>>(),
                "readByUids" to listOf(uid),
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val preview = when {
                !imageBase64.isNullOrBlank() && cleanText.isBlank() -> "Фото"
                !imageBase64.isNullOrBlank() -> "Фото: $cleanText"
                else -> cleanText
            }.take(500)

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to senderName.take(80).ifBlank { "Пользователь" },
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun sendPoll(
        chat: ChatRoom,
        senderName: String,
        senderPhotoUrl: String?,
        question: String,
        options: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
        val path = msgRef.path
        return try {
            requireUserId()
            val cleanQuestion = question.trim().take(255)
            val cleanOptions = options.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(6)
            require(cleanQuestion.isNotEmpty() && cleanOptions.size >= 2) {
                "Укажите вопрос и минимум 2 варианта ответа"
            }

            val payload = mutableMapOf<String, Any?>(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to senderName.take(80).ifBlank { "Пользователь" },
                "senderPhotoUrl" to senderPhotoUrl?.take(1000),
                "visibility" to chat.visibility,
                "memberUids" to chat.memberUids.ifEmpty { listOf(uid) },
                "messageType" to "poll",
                "text" to cleanQuestion,
                "silent" to false,
                "pollQuestion" to cleanQuestion,
                "pollOptions" to cleanOptions,
                "pollVotes" to emptyMap<String, List<String>>(),
                "reactions" to emptyMap<String, List<String>>(),
                "readByUids" to listOf(uid),
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessageText" to "Опрос: $cleanQuestion".take(500),
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to senderName.take(80).ifBlank { "Пользователь" },
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun editMessage(chatId: String, messageId: String, newText: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            val cleanText = newText.trim().take(4000)
            require(cleanText.isNotEmpty()) { "Текст не может быть пустым" }
            db.document(path).update(
                mapOf(
                    "text" to cleanText,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(message: ChatMessage, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "chats/${message.chatId}/messages/${message.id}"
        return try {
            requireUserId()
            val updated = message.reactions.toMutableMap()
            val currentList = updated[emoji]?.toMutableList() ?: mutableListOf()
            if (uid in currentList) currentList.remove(uid) else currentList.add(uid)
            if (currentList.isEmpty()) updated.remove(emoji) else updated[emoji] = currentList

            db.document(path).update(
                mapOf(
                    "reactions" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun votePoll(message: ChatMessage, optionIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "chats/${message.chatId}/messages/${message.id}"
        return try {
            requireUserId()
            val key = optionIndex.toString()
            val updated = message.pollVotes.mapValues { (_, voters) ->
                voters.filter { it != uid }
            }.toMutableMap()
            updated[key] = ((updated[key] ?: emptyList()) + uid).distinct()

            db.document(path).update(
                mapOf(
                    "pollVotes" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun markMessagesAsRead(chatId: String, unreadMessages: List<ChatMessage>) {
        val uid = auth.currentUser?.uid ?: return
        val targets = unreadMessages.takeLast(15).filter {
            it.id.isNotBlank() && uid !in it.readByUids && it.readByUids.size < 50
        }
        if (targets.isEmpty()) return
        runCatching {
            val batch = db.batch()
            targets.forEach { msg ->
                val ref = db.collection("chats").document(chatId).collection("messages").document(msg.id)
                batch.update(
                    ref,
                    mapOf(
                        "readByUids" to (msg.readByUids + uid).distinct().take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    suspend fun pinMessageInChat(chatId: String, message: ChatMessage?): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val map = if (message != null) {
                mapOf(
                    "pinnedMessageId" to message.id,
                    "pinnedMessageText" to message.text.ifBlank { "Медиа / Опрос" }.take(300),
                    "pinnedMessageSender" to message.senderName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "pinnedMessageId" to "",
                    "pinnedMessageText" to "",
                    "pinnedMessageSender" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.document(path).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    // --- CHAT PREFS, FOLDERS, CONTACTS ---
    suspend fun updateChatPref(
        chatId: String,
        pinned: Boolean,
        muted: Boolean,
        archived: Boolean,
        markReadNow: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/chat_prefs/$chatId"
        return try {
            requireUserId()
            val docRef = db.document(path)
            if (docRef.get().await().exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "pinned" to pinned,
                    "muted" to muted,
                    "archived" to archived,
                    "lastReadAt" to if (markReadNow) FieldValue.serverTimestamp() else null,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "chatId" to chatId,
                    "pinned" to pinned,
                    "muted" to muted,
                    "archived" to archived,
                    "lastReadAt" to if (markReadNow) FieldValue.serverTimestamp() else null,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun createFolder(title: String, iconKey: String, includedTypes: List<String>, orderIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("users").document(uid).collection("folders").document()
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(32)
            require(cleanTitle.isNotEmpty()) { "Введите название папки" }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "iconKey" to iconKey.take(32),
                    "includedTypes" to includedTypes.take(10),
                    "orderIndex" to orderIndex.coerceIn(0, 100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/folders/$folderId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun addContact(handle: PublicHandle): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/contacts/${handle.userId}"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "contactUid" to handle.userId,
                "displayName" to handle.displayName.take(80),
                "username" to handle.username.take(32),
                "bio" to handle.bio?.take(200),
                "photoUrl" to handle.photoUrl?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun removeContact(contactUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/contacts/$contactUid"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun lookupHandle(rawQuery: String): Result<PublicHandle?> {
        val clean = rawQuery.trim().lowercase().removePrefix("@")
        if (!clean.matches(HANDLE_REGEX)) {
            return Result.success(null)
        }
        return try {
            requireUserId()
            val snap = db.collection("handles").document(clean).get().await()
            Result.success(snap.toObject(PublicHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "handles/$clean", auth)
            Result.failure(e)
        }
    }

    private companion object {
        const val PREMIUM_PIN_SALT = "exl_salt_2026"
        const val PREMIUM_PIN_SHA256 = "9aef911b34ce6dd77ce57c3ad2230fff69f6a5e95f8e9b952c60460f327f70a7"
        val NON_HANDLE_CHAR_REGEX = Regex("[^a-z0-9_]")
        val MULTI_UNDERSCORE_REGEX = Regex("_+")
        val HANDLE_REGEX = Regex("^[a-z0-9_]{3,32}$")
        val DEV_LOG_FMT: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
            SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        }
    }
}
