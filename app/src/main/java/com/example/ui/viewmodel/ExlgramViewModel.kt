package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExlgramRepository
import com.example.data.LocalPrefsManager
import com.example.model.AdminEntry
import com.example.model.ChatFolder
import com.example.model.ChatListItem
import com.example.model.ChatMessage
import com.example.model.ChatPref
import com.example.model.ChatRoom
import com.example.model.Contact
import com.example.model.DevLogEntry
import com.example.model.ExlGift
import com.example.model.PremiumTransaction
import com.example.model.PremiumWallet
import com.example.model.PublicHandle
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.UserStory
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ExlgramViewModel(
    private val repository: ExlgramRepository,
    private val localPrefs: LocalPrefsManager,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser?
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _forwardSourceMessage = MutableStateFlow<ChatMessage?>(null)
    val forwardSourceMessage: StateFlow<ChatMessage?> = _forwardSourceMessage.asStateFlow()

    private val _devOverlayEnabled = MutableStateFlow(false)
    val devOverlayEnabled: StateFlow<Boolean> = _devOverlayEnabled.asStateFlow()

    val devLogs: StateFlow<List<DevLogEntry>> = repository.devLogs

    val draftsMap: StateFlow<Map<String, String>> = localPrefs.draftsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val currentUserEmail: String? get() = firebaseUser?.email
    val isEmailVerified: Boolean get() = firebaseUser?.isEmailVerified == true
    val authProviderId: String get() = firebaseUser?.providerData?.lastOrNull()?.providerId ?: "firebase"

    init {
        if (firebaseUser != null && firebaseUser.uid == currentUserId) {
            viewModelScope.launch {
                val res = repository.ensureUserInitialized(firebaseUser)
                res.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Ошибка синхронизации профиля")
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String, errorFallback: String): StateFlow<UiState<T>> {
        return map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, errorFallback, rootError)
                emit(UiState.Error(rootError.message ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    val myProfile: StateFlow<UiState<UserProfile?>> = repository.observeMyProfile(currentUserId)
        .toUiState("ExlgramVM", "Не удалось загрузить профиль")

    val userSettings: StateFlow<UserSettings> = repository.observeUserSettings(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("ExlgramVM", "Settings fallback", firestoreError ?: error)
            emit(UserSettings(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserSettings(userId = currentUserId)
        )

    val walletState: StateFlow<PremiumWallet> = repository.observeWallet(currentUserId)
        .catch { emit(PremiumWallet(userId = currentUserId)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PremiumWallet(userId = currentUserId)
        )

    val premiumTransactions: StateFlow<List<PremiumTransaction>> = repository.observePremiumTransactions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val adminEntry: StateFlow<AdminEntry?> = repository.observeAdminEntry(currentUserId)
        .catch { emit(null) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val isAdminOrDev: StateFlow<Boolean> = combine(
        adminEntry,
        myProfile
    ) { adminDoc, profileState ->
        val profile = (profileState as? UiState.Success)?.data
        repository.isFounderVerified(firebaseUser) ||
            adminDoc != null ||
            profile?.roleBadge in listOf("admin", "dev")
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = repository.isFounderVerified(firebaseUser)
    )

    val adminAllUsers: StateFlow<List<UserProfile>> = isAdminOrDev
        .flatMapLatest { allowed ->
            if (allowed) repository.observeAllUsersForAdmin(currentUserId) else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val adminListState: StateFlow<List<AdminEntry>> = isAdminOrDev
        .flatMapLatest { allowed ->
            if (allowed) repository.observeAllAdminsForAdmin(currentUserId) else flowOf(emptyList())
        }
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val storiesState: StateFlow<List<UserStory>> = repository.observeStories(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val myChatsRaw: Flow<List<ChatRoom>> = repository.observeMyChats(currentUserId)
    private val chatPrefsRaw: Flow<Map<String, ChatPref>> = repository.observeChatPrefs(currentUserId)

    val chatListState: StateFlow<UiState<List<ChatListItem>>> = combine(
        myChatsRaw,
        chatPrefsRaw
    ) { chats, prefs ->
        chats.map { chat ->
            val pref = prefs[chat.id]
            val lastMsgAt = chat.lastMessageAt ?: Timestamp(0, 0)
            val lastReadAt = pref?.lastReadAt ?: Timestamp(0, 0)
            val unread = chat.lastMessageSenderId != null &&
                chat.lastMessageSenderId != currentUserId &&
                lastMsgAt > lastReadAt
            ChatListItem(chat = chat, pref = pref, isUnread = unread)
        }.sortedWith(
            compareByDescending<ChatListItem> { it.pref?.pinned == true }
                .thenByDescending { it.chat.type == "saved" }
                .thenByDescending { it.chat.lastMessageAt ?: it.chat.createdAt ?: Timestamp(0, 0) }
        )
    }.toUiState("ExlgramVM", "Не удалось загрузить список чатов")

    val publicChatsState: StateFlow<UiState<List<ChatRoom>>> = repository.observePublicChats(currentUserId)
        .toUiState("ExlgramVM", "Не удалось загрузить публичные каналы")

    val foldersState: StateFlow<UiState<List<ChatFolder>>> = repository.observeFolders(currentUserId)
        .toUiState("ExlgramVM", "Не удалось загрузить папки")

    val contactsState: StateFlow<UiState<List<Contact>>> = repository.observeContacts(currentUserId)
        .toUiState("ExlgramVM", "Не удалось загрузить контакты")

    val discoverableHandlesState: StateFlow<UiState<List<PublicHandle>>> = repository.observeDiscoverableHandles(currentUserId)
        .toUiState("ExlgramVM", "Не удалось загрузить каталог пользователей")

    val activeChatState: StateFlow<UiState<ChatRoom?>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(null)
            else repository.observeChat(chatId, currentUserId)
        }
        .toUiState("ExlgramVM", "Не удалось открыть чат")

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = activeChatState
        .flatMapLatest { chatState ->
            when (chatState) {
                is UiState.Success -> {
                    val chat = chatState.data
                    if (chat == null) flowOf(emptyList())
                    else repository.observeMessages(
                        chatId = chat.id,
                        isPublic = chat.visibility == "public",
                        uid = currentUserId
                    )
                }
                is UiState.Loading -> flowOf(emptyList())
                is UiState.Error -> throw IllegalStateException(chatState.message)
            }
        }
        .toUiState("ExlgramVM", "Не удалось загрузить сообщения")

    val activeChatGifts: StateFlow<Map<String, ExlGift>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyMap())
            else repository.observeChatGifts(chatId, currentUserId)
        }
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveDraft(chatId: String, text: String) {
        viewModelScope.launch {
            localPrefs.saveDraft(chatId, text)
        }
    }

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
        if (!chatId.isNullOrBlank()) {
            val currentList = (chatListState.value as? UiState.Success)?.data.orEmpty()
            val pref = currentList.firstOrNull { it.chat.id == chatId }?.pref
            viewModelScope.launch {
                repository.updateChatPref(
                    chatId = chatId,
                    pinned = pref?.pinned ?: false,
                    muted = pref?.muted ?: false,
                    archived = pref?.archived ?: false,
                    markReadNow = true
                )
            }
        }
    }

    fun markActiveChatMessagesRead(chat: ChatRoom, messages: List<ChatMessage>) {
        val unread = messages.filter { currentUserId !in it.readByUids }
        if (unread.isNotEmpty()) {
            viewModelScope.launch {
                repository.markMessagesAsRead(chat.id, unread)
            }
        }
    }

    // --- STORIES ---
    fun publishStory(caption: String, imageBase64: String?, accentColor: String) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.publishStory(profile, caption, imageBase64, accentColor)
                .onSuccess { _events.emit("История опубликована на 24 часа") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось опубликовать историю") }
        }
    }

    fun markStoryViewed(story: UserStory) {
        viewModelScope.launch { repository.markStoryViewed(story) }
    }

    fun reactToStory(story: UserStory, emoji: String) {
        viewModelScope.launch {
            repository.reactToStory(story, emoji)
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка реакции") }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
                .onSuccess { _events.emit("История удалена") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка удаления") }
        }
    }

    // --- MESSAGES & GIFTS ---
    fun startForwarding(message: ChatMessage) {
        _forwardSourceMessage.value = message
    }

    fun clearForwarding() {
        _forwardSourceMessage.value = null
    }

    fun forwardMessageTo(targetChat: ChatRoom) {
        val source = _forwardSourceMessage.value ?: return
        val profile = (myProfile.value as? UiState.Success)?.data
        val myName = profile?.displayName ?: "Пользователь"
        viewModelScope.launch {
            val result = repository.sendMessage(
                chat = targetChat,
                senderName = myName,
                senderPhotoUrl = profile?.photoUrl,
                text = source.text,
                imageBase64 = source.imageBase64,
                forwardedFromName = source.forwardedFromName ?: source.senderName
            )
            result.onSuccess {
                _forwardSourceMessage.value = null
                _events.emit("Переслано в «${targetChat.displayTitleFor(currentUserId)}»")
            }.onFailure {
                _events.emit(it.localizedMessage ?: "Не удалось переслать сообщение")
            }
        }
    }

    fun sendTextOrImageMessage(
        chat: ChatRoom,
        text: String,
        imageBase64: String? = null,
        replyTo: ChatMessage? = null,
        silent: Boolean = false,
        onSent: () -> Unit = {}
    ) {
        val profile = (myProfile.value as? UiState.Success)?.data
        val senderName = profile?.displayName ?: "Пользователь"
        viewModelScope.launch {
            val result = repository.sendMessage(
                chat = chat,
                senderName = senderName,
                senderPhotoUrl = profile?.photoUrl,
                text = text,
                imageBase64 = imageBase64,
                replyTo = replyTo,
                silent = silent
            )
            result.onSuccess {
                localPrefs.saveDraft(chat.id, "")
                onSent()
            }.onFailure { _events.emit(it.localizedMessage ?: "Ошибка отправки") }
        }
    }

    fun sendPoll(chat: ChatRoom, question: String, options: List<String>, onSent: () -> Unit = {}) {
        val profile = (myProfile.value as? UiState.Success)?.data
        val senderName = profile?.displayName ?: "Пользователь"
        viewModelScope.launch {
            val result = repository.sendPoll(
                chat = chat,
                senderName = senderName,
                senderPhotoUrl = profile?.photoUrl,
                question = question,
                options = options
            )
            result.onSuccess { onSent() }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка создания опроса") }
        }
    }

    fun sendExlGift(chat: ChatRoom, recipientUid: String, amount: Long, note: String) {
        val profile = (myProfile.value as? UiState.Success)?.data
        val senderName = profile?.displayName ?: "Пользователь"
        viewModelScope.launch {
            repository.sendExlGiftInChat(chat, senderName, profile?.photoUrl, recipientUid, amount, note)
                .onSuccess { _events.emit("Подарок $amount Exl premium отправлен!") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось отправить подарок") }
        }
    }

    fun claimExlGift(giftId: String) {
        viewModelScope.launch {
            repository.claimExlGift(giftId)
                .onSuccess { amount -> _events.emit("Вы получили подарок +$amount Exl premium!") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось получить подарок") }
        }
    }

    fun editMessage(chatId: String, messageId: String, newText: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.editMessage(chatId, messageId, newText)
            result.onSuccess { onDone() }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка редактирования") }
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(chatId, messageId)
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось удалить сообщение") }
        }
    }

    fun toggleReaction(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(message, emoji)
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось поставить реакцию") }
        }
    }

    fun votePoll(message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(message, optionIndex)
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось проголосовать") }
        }
    }

    fun pinMessage(chatId: String, message: ChatMessage?) {
        viewModelScope.launch {
            repository.pinMessageInChat(chatId, message)
                .onSuccess {
                    _events.emit(if (message != null) "Сообщение закреплено" else "Сообщение откреплено")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось закрепить") }
        }
    }

    fun togglePinChat(item: ChatListItem) {
        viewModelScope.launch {
            val current = item.pref
            repository.updateChatPref(
                chatId = item.chat.id,
                pinned = !(current?.pinned ?: false),
                muted = current?.muted ?: false,
                archived = current?.archived ?: false
            ).onFailure { _events.emit(it.localizedMessage ?: "Ошибка закрепления чата") }
        }
    }

    fun toggleMuteChat(item: ChatListItem) {
        viewModelScope.launch {
            val current = item.pref
            repository.updateChatPref(
                chatId = item.chat.id,
                pinned = current?.pinned ?: false,
                muted = !(current?.muted ?: false),
                archived = current?.archived ?: false
            ).onFailure { _events.emit(it.localizedMessage ?: "Ошибка уведомлений") }
        }
    }

    fun toggleArchiveChat(item: ChatListItem) {
        viewModelScope.launch {
            val current = item.pref
            repository.updateChatPref(
                chatId = item.chat.id,
                pinned = current?.pinned ?: false,
                muted = current?.muted ?: false,
                archived = !(current?.archived ?: false)
            ).onFailure { _events.emit(it.localizedMessage ?: "Ошибка архивации") }
        }
    }

    // --- CHAT INFO / MANAGEMENT ---
    fun updateChatInfo(chatId: String, title: String, description: String) {
        viewModelScope.launch {
            repository.updateChatMetadata(chatId, title, description)
                .onSuccess { _events.emit("Информация о чате обновлена") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка обновления чата") }
        }
    }

    fun addMemberToChat(chat: ChatRoom, handle: PublicHandle) {
        viewModelScope.launch {
            repository.addMemberToChat(chat, handle.userId, handle.displayName)
                .onSuccess { _events.emit("${handle.displayName} добавлен(а) в чат") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка добавления") }
        }
    }

    fun removeMemberFromChat(chat: ChatRoom, targetUid: String) {
        viewModelScope.launch {
            repository.removeMemberFromChat(chat, targetUid)
                .onSuccess { _events.emit("Участник удалён") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка удаления участника") }
        }
    }

    fun toggleChatAdmin(chat: ChatRoom, targetUid: String) {
        viewModelScope.launch {
            repository.toggleChatAdmin(chat, targetUid)
                .onSuccess { _events.emit("Права администратора обновлены") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка смены прав") }
        }
    }

    fun openDirectChat(handle: PublicHandle, onOpened: (String) -> Unit) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = "Пользователь",
            username = "user"
        )
        viewModelScope.launch {
            repository.createOrOpenDirectChat(profile, handle)
                .onSuccess { chatId -> onOpened(chatId) }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось открыть чат") }
        }
    }

    fun openDirectChatFromContact(contact: Contact, onOpened: (String) -> Unit) {
        openDirectChat(
            PublicHandle(
                userId = contact.contactUid,
                username = contact.username,
                displayName = contact.displayName,
                bio = contact.bio,
                photoUrl = contact.photoUrl
            ),
            onOpened = onOpened
        )
    }

    fun createGroupOrChannel(
        type: String,
        isPublic: Boolean,
        title: String,
        description: String,
        selectedContacts: List<Contact>,
        onCreated: (String) -> Unit
    ) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = "Пользователь",
            username = "user"
        )
        viewModelScope.launch {
            repository.createGroupOrChannel(
                myProfile = profile,
                type = type,
                isPublic = isPublic,
                title = title,
                description = description,
                invitedMemberUids = selectedContacts.map { it.contactUid },
                invitedMemberNames = selectedContacts.associate { it.contactUid to it.displayName }
            ).onSuccess { chatId ->
                onCreated(chatId)
            }.onFailure {
                _events.emit(it.localizedMessage ?: "Ошибка создания")
            }
        }
    }

    fun joinOrLeaveChat(chat: ChatRoom, join: Boolean) {
        viewModelScope.launch {
            repository.joinOrLeavePublicChat(chat, join)
                .onSuccess {
                    _events.emit(if (join) "Вы присоединились к «${chat.title}»" else "Вы вышли из «${chat.title}»")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка обновления подписки") }
        }
    }

    fun boostChannel(chat: ChatRoom) {
        viewModelScope.launch {
            repository.boostPublicChat(chat, 25L)
                .onSuccess { _events.emit("Канал «${chat.title}» получил буст за 25 Exl premium!") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось бустнуть канал") }
        }
    }

    fun createFolder(title: String, iconKey: String, includedTypes: List<String>) {
        val existingCount = (foldersState.value as? UiState.Success)?.data?.size ?: 0
        viewModelScope.launch {
            repository.createFolder(title, iconKey, includedTypes, existingCount)
                .onSuccess { _events.emit("Папка «$title» создана") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось создать папку") }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось удалить папку") }
        }
    }

    fun addContact(handle: PublicHandle) {
        viewModelScope.launch {
            repository.addContact(handle)
                .onSuccess { _events.emit("${handle.displayName} добавлен(а) в контакты") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось добавить контакт") }
        }
    }

    fun removeContact(contactUid: String) {
        viewModelScope.launch {
            repository.removeContact(contactUid)
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось удалить контакт") }
        }
    }

    fun searchByHandle(query: String, onResult: (PublicHandle?) -> Unit) {
        viewModelScope.launch {
            repository.lookupHandle(query)
                .onSuccess(onResult)
                .onFailure {
                    _events.emit(it.localizedMessage ?: "Ошибка поиска по @username")
                    onResult(null)
                }
        }
    }

    fun updateProfile(displayName: String, username: String, bio: String, discoverable: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(displayName, username, bio, discoverable)
                .onSuccess { _events.emit("Профиль обновлён") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка сохранения профиля") }
        }
    }

    fun updateProfileAvatar(avatarBase64: String?) {
        viewModelScope.launch {
            repository.updateProfileAvatar(avatarBase64)
                .onSuccess { _events.emit("Фото профиля обновлено") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка обновления фото") }
        }
    }

    fun updateEmojiStatus(emoji: String?) {
        viewModelScope.launch {
            repository.updateEmojiStatus(emoji)
                .onSuccess {
                    _events.emit(if (emoji.isNullOrBlank()) "Статус скрыт" else "Эмодзи-статус: $emoji")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка смены статуса") }
        }
    }

    fun updateSettings(
        themeMode: String = userSettings.value.themeMode,
        dynamicColor: Boolean = userSettings.value.dynamicColor,
        compactBubbles: Boolean = userSettings.value.compactBubbles,
        compactMode: Boolean = userSettings.value.compactMode,
        motionEffects: Boolean = userSettings.value.motionEffects,
        chatWallpaper: String = userSettings.value.chatWallpaper,
        blurLevel: String = userSettings.value.blurLevel,
        showLastSeen: Boolean = userSettings.value.showLastSeen
    ) {
        viewModelScope.launch {
            localPrefs.setCompactMode(compactMode)
            localPrefs.setMotionEffects(motionEffects)
            repository.updateSettings(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                compactBubbles = compactBubbles,
                compactMode = compactMode,
                motionEffects = motionEffects,
                chatWallpaper = chatWallpaper,
                blurLevel = blurLevel,
                showLastSeen = showLastSeen
            ).onFailure { _events.emit(it.localizedMessage ?: "Ошибка сохранения настроек") }
        }
    }

    // --- EXL PREMIUM ACTIONS ---
    fun unlockPremiumVault(pin: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            repository.unlockPremiumVault(pin)
                .onSuccess { balance ->
                    _events.emit("Сейф Exl premium открыт! Баланс: $balance")
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Неверный пароль")
                }
        }
    }

    fun lockPremiumVault() {
        viewModelScope.launch {
            repository.lockPremiumVault()
                .onSuccess { _events.emit("Доступ к Exl premium заблокирован") }
        }
    }

    fun activatePremium(badgeKey: String) {
        viewModelScope.launch {
            repository.activatePremiumSubscription(100L, badgeKey)
                .onSuccess { _events.emit("Подписка Exl premium активирована!") }
                .onFailure { _events.emit(it.localizedMessage ?: "Не удалось активировать") }
        }
    }

    fun unlockPerk(perkKey: String, perkTitle: String, cost: Long) {
        viewModelScope.launch {
            repository.unlockPremiumPerk(perkKey, perkTitle, cost)
                .onSuccess { _events.emit("Привилегия «$perkTitle» разблокирована!") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка покупки") }
        }
    }

    // --- ADMIN & DEV ACTIONS ---
    fun adminGrantExlPremium(targetUid: String, targetName: String, amount: Long) {
        viewModelScope.launch {
            repository.adminGrantExlPremium(targetUid, targetName, amount)
                .onSuccess { _events.emit("Начислено +$amount Exl premium для $targetName") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка начисления") }
        }
    }

    fun adminSetUserRole(targetUid: String, targetUsername: String, newRole: String) {
        viewModelScope.launch {
            repository.adminSetUserRole(targetUid, targetUsername, newRole)
                .onSuccess { _events.emit("Роль @$targetUsername обновлена: $newRole") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка смены роли") }
        }
    }

    fun adminDeletePublicChat(chatId: String) {
        viewModelScope.launch {
            repository.adminDeletePublicChat(chatId)
                .onSuccess { _events.emit("Публичный чат удалён") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка удаления") }
        }
    }

    fun toggleDevOverlay(enabled: Boolean) {
        _devOverlayEnabled.value = enabled
        repository.addDevLog("DevTools", "Debug-оверлей: ${if (enabled) "ВКЛ" else "ВЫКЛ"}")
    }

    fun syncFounderAccount() {
        val user = firebaseUser ?: return
        viewModelScope.launch {
            repository.syncFounderPrivileges(user)
                .onSuccess { _events.emit("Профиль и права синхронизированы") }
                .onFailure { _events.emit(it.localizedMessage ?: "Ошибка синхронизации") }
        }
    }

    fun clearDevLogs() {
        repository.clearDevLogs()
    }

    fun setOnlineStatus(online: Boolean) {
        viewModelScope.launch {
            repository.setOnlineStatus(online)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
