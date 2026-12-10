package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ExlGift
import com.example.model.PublicHandle
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.ui.components.ChatInfoSheet
import com.example.ui.components.CreatePollDialog
import com.example.ui.components.ExlPremiumEmblem
import com.example.ui.components.ExlgramAvatar
import com.example.ui.components.RichFormattedMessageText
import com.example.ui.components.SendGiftDialog
import com.example.ui.components.compressImageUriToBase64
import com.example.ui.components.decodeBase64ImageBitmap
import com.example.ui.components.formatClockOnly
import com.example.ui.components.formatDayHeader
import com.example.ui.components.messageDayKey
import com.example.ui.theme.ExlPremiumViolet
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow
import kotlinx.coroutines.launch

private val QUICK_REACTIONS = listOf("👍", "❤️", "🔥", "😂", "😮", "🎉")
private val PREMIUM_REACTIONS = listOf("⚡", "💎", "🚀", "👑", "✨")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    currentUid: String,
    chatState: UiState<ChatRoom?>,
    messagesState: UiState<List<ChatMessage>>,
    giftsById: Map<String, ExlGift>,
    discoverableUsers: List<PublicHandle>,
    initialDraft: String,
    walletBalance: Long,
    vaultUnlocked: Boolean,
    settings: UserSettings,
    isPremiumActive: Boolean = false,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onDraftChange: (chatId: String, text: String) -> Unit,
    onSendMessage: (chat: ChatRoom, text: String, imageBase64: String?, replyTo: ChatMessage?, silent: Boolean) -> Unit,
    onSendPoll: (chat: ChatRoom, question: String, options: List<String>) -> Unit,
    onSendGift: (chat: ChatRoom, recipientUid: String, amount: Long, note: String) -> Unit,
    onClaimGift: (giftId: String) -> Unit,
    onEditMessage: (chatId: String, messageId: String, newText: String) -> Unit,
    onDeleteMessage: (chatId: String, messageId: String) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onPinMessage: (chatId: String, message: ChatMessage?) -> Unit,
    onForwardMessage: (ChatMessage) -> Unit,
    onJoinOrLeave: (ChatRoom, Boolean) -> Unit,
    onUpdateChatInfo: (chatId: String, title: String, description: String) -> Unit,
    onAddMember: (ChatRoom, PublicHandle) -> Unit,
    onRemoveMember: (ChatRoom, String) -> Unit,
    onToggleAdmin: (ChatRoom, String) -> Unit,
    onBoostChannel: (ChatRoom) -> Unit,
    onMessagesVisible: (ChatRoom, List<ChatMessage>) -> Unit
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val chat = (chatState as? UiState.Success)?.data
    var inputText by remember(chat?.id) { mutableStateOf(initialDraft) }
    var pendingImageBase64 by remember(chat?.id) { mutableStateOf<String?>(null) }
    var replyTarget by remember(chat?.id) { mutableStateOf<ChatMessage?>(null) }
    var editTarget by remember(chat?.id) { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showGiftDialog by remember { mutableStateOf(false) }
    var showChatInfoSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFormatToolbar by remember { mutableStateOf(false) }
    var silentMode by remember { mutableStateOf(false) }
    var inChatSearchActive by remember { mutableStateOf(false) }
    var inChatSearchQuery by remember { mutableStateOf("") }

    // Sync initialDraft when DataStore loads shortly after opening
    LaunchedEffect(chat?.id, initialDraft) {
        if (inputText.isEmpty() && initialDraft.isNotEmpty() && editTarget == null) {
            inputText = initialDraft
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = compressImageUriToBase64(context, uri)
                if (base64 != null) {
                    pendingImageBase64 = base64
                } else {
                    Toast.makeText(context, "Не удалось сжать фото", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val displayedMessages = remember(allMessages, inChatSearchQuery) {
        if (inChatSearchQuery.isBlank()) allMessages
        else allMessages.filter { it.text.contains(inChatSearchQuery, ignoreCase = true) }
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 4 && lastVisible < total - 2
        }
    }

    LaunchedEffect(chat?.id, allMessages.size) {
        if (chat != null && allMessages.isNotEmpty()) {
            onMessagesVisible(chat, allMessages)
            listState.animateScrollToItem(allMessages.lastIndex)
        }
    }

    val wallpaperBrush = wallpaperBrushFor(settings.chatWallpaper)
    val compact = settings.compactMode || settings.compactBubbles

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (chat != null) {
                val chatTitle = chat.displayTitleFor(currentUid)
                val subtitle = when (chat.type) {
                    "saved" -> "облачное хранилище"
                    "channel" -> "${chat.memberCount} подписч."
                    "group" -> "${chat.memberCount} участн."
                    else -> "в сети • Exlgram"
                }

                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.84f)
                    ),
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("chat_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                            }
                        }
                    },
                    title = {
                        if (inChatSearchActive) {
                            OutlinedTextField(
                                value = inChatSearchQuery,
                                onValueChange = { inChatSearchQuery = it },
                                placeholder = { Text("Поиск по чату...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showChatInfoSheet = true }
                                    .testTag("chat_header_info_button")
                            ) {
                                ExlgramAvatar(
                                    name = chatTitle,
                                    photoUrl = chat.displayPhotoFor(currentUid),
                                    chatType = chat.type,
                                    size = 38.dp,
                                    online = chat.type == "direct"
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = chatTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            inChatSearchActive = !inChatSearchActive
                            if (!inChatSearchActive) inChatSearchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (inChatSearchActive) Icons.Filled.Close else Icons.Outlined.Search,
                                contentDescription = "Поиск"
                            )
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Ещё")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Информация о чате") },
                                    leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showChatInfoSheet = true
                                    }
                                )
                                if (chat.type in listOf("direct", "group") && chat.memberUids.size > 1) {
                                    DropdownMenuItem(
                                        text = { Text("Подарить Exl premium") },
                                        leadingIcon = { Icon(Icons.Outlined.CardGiftcard, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showGiftDialog = true
                                        }
                                    )
                                }
                                if (chat.type in listOf("group", "channel") &&
                                    (chat.type != "channel" || currentUid in chat.adminUids)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Создать опрос") },
                                        leadingIcon = { Icon(Icons.Outlined.Poll, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showPollDialog = true
                                        }
                                    )
                                }
                                if (chat.visibility == "public" && chat.ownerId != currentUid) {
                                    val isMember = currentUid in chat.memberUids
                                    DropdownMenuItem(
                                        text = { Text(if (isMember) "Покинуть" else "Присоединиться") },
                                        onClick = {
                                            showOverflowMenu = false
                                            onJoinOrLeave(chat, !isMember)
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(wallpaperBrush)
                .imePadding()
        ) {
            when {
                chatState is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                chat == null -> {
                    Text(
                        text = "Выберите чат слева, чтобы начать общение",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Pinned Message Banner
                        val pinnedId = chat.pinnedMessageId
                        if (!pinnedId.isNullOrBlank() && !chat.pinnedMessageText.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val idx = allMessages.indexOfFirst { it.id == pinnedId }
                                        if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(26.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Закреп • ${chat.pinnedMessageSender ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = chat.pinnedMessageText,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (currentUid in chat.adminUids) {
                                        IconButton(
                                            onClick = { onPinMessage(chat.id, null) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Открепить", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Messages List + Scroll-To-Bottom FAB
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    horizontal = if (compact) 8.dp else 12.dp,
                                    vertical = if (compact) 6.dp else 10.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 7.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(displayedMessages, key = { _, msg -> msg.id }) { index, msg ->
                                    val showDayHeader = index == 0 ||
                                        messageDayKey(displayedMessages[index - 1].createdAt) != messageDayKey(msg.createdAt)
                                    if (showDayHeader) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = if (compact) 4.dp else 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                                            ) {
                                                Text(
                                                    text = formatDayHeader(msg.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    val linkedGift = msg.giftId?.let { giftsById[it] }
                                    MessageBubbleRow(
                                        message = msg,
                                        linkedGift = linkedGift,
                                        isMine = msg.senderId == currentUid && chat.type != "channel",
                                        isChannelPost = chat.type == "channel",
                                        showSenderName = chat.type == "group" || chat.type == "channel",
                                        compact = compact,
                                        currentUid = currentUid,
                                        onLongPress = { selectedMessage = msg },
                                        onReplyClick = { replyId ->
                                            val targetIdx = displayedMessages.indexOfFirst { it.id == replyId }
                                            if (targetIdx >= 0) {
                                                scope.launch { listState.animateScrollToItem(targetIdx) }
                                            }
                                        },
                                        onReactionClick = { emoji -> onToggleReaction(msg, emoji) },
                                        onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                                        onClaimGift = onClaimGift
                                    )
                                }
                            }

                            if (showScrollToBottom && displayedMessages.isNotEmpty()) {
                                SmallFloatingActionButton(
                                    onClick = {
                                        scope.launch { listState.animateScrollToItem(displayedMessages.lastIndex) }
                                    },
                                    shape = CircleShape,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                ) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Вниз")
                                }
                            }
                        }

                        // Bottom Composer OR Channel Subscribe Bar
                        val canPost = chat.type != "channel" || currentUid in chat.adminUids
                        val isMember = currentUid in chat.memberUids

                        if (!canPost) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    if (!isMember && chat.visibility == "public") {
                                        Button(
                                            onClick = { onJoinOrLeave(chat, true) },
                                            shape = CircleShape,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Подписаться на канал")
                                        }
                                    } else {
                                        Text(
                                            text = "Вы подписаны • Публиковать могут только администраторы",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f))
                                    .navigationBarsPadding()
                            ) {
                                // Collapsible Quick Telegram Formatting Bar
                                AnimatedVisibility(visible = showFormatToolbar) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val formats = listOf(
                                            "Жирный" to { t: String -> "$t**текст**" },
                                            "Курсив" to { t: String -> "${t}__текст__" },
                                            "Зачёрк" to { t: String -> "$t~~текст~~" },
                                            "Код" to { t: String -> "$t`код`" },
                                            "Спойлер" to { t: String -> "$t||скрыто||" }
                                        )
                                        items(formats.size) { idx ->
                                            val (label, transform) = formats[idx]
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                onClick = {
                                                    val next = transform(if (inputText.isEmpty() || inputText.endsWith(" ")) inputText else "$inputText ").take(4000)
                                                    inputText = next
                                                    if (editTarget == null) onDraftChange(chat.id, next)
                                                }
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Reply or Edit Preview Bar
                                AnimatedVisibility(visible = replyTarget != null || editTarget != null) {
                                    val isEditing = editTarget != null
                                    val previewSender = if (isEditing) "Редактирование" else replyTarget?.senderName.orEmpty()
                                    val previewBody = if (isEditing) editTarget?.text.orEmpty() else replyTarget?.text.orEmpty()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isEditing) Icons.Outlined.Edit else Icons.AutoMirrored.Filled.Reply,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = previewSender,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = previewBody,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = {
                                            replyTarget = null
                                            if (editTarget != null) {
                                                editTarget = null
                                                inputText = initialDraft
                                            }
                                        }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Отмена")
                                        }
                                    }
                                }

                                // Pending Photo Attachment Preview
                                AnimatedVisibility(visible = pendingImageBase64 != null) {
                                    val bmp = remember(pendingImageBase64) {
                                        pendingImageBase64?.let { decodeBase64ImageBitmap(it) }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "Прикреплённое фото",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Фото готово к отправке",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { pendingImageBase64 = null }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Удалить фото")
                                        }
                                    }
                                }

                                // Compact Pill Composer
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = if (compact) 5.dp else 8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("pick_image_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = "Прикрепить фото",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { showFormatToolbar = !showFormatToolbar },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.TextFormat,
                                            contentDescription = "Форматирование текста",
                                            tint = if (showFormatToolbar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }

                                    if (chat.type in listOf("direct", "group") && chat.memberUids.size > 1) {
                                        IconButton(
                                            onClick = { showGiftDialog = true },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CardGiftcard,
                                                contentDescription = "Подарить Exl premium",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = inputText,
                                        onValueChange = {
                                            val next = it.take(4000)
                                            inputText = next
                                            if (editTarget == null) onDraftChange(chat.id, next)
                                        },
                                        placeholder = {
                                            Text(
                                                text = if (silentMode) "Без звука..." else if (chat.type == "channel") "Новость..." else "Сообщение...",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        maxLines = 4,
                                        shape = RoundedCornerShape(24.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("message_input_field")
                                    )

                                    IconButton(
                                        onClick = { silentMode = !silentMode },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (silentMode) Icons.Filled.NotificationsOff else Icons.Outlined.NotificationsOff,
                                            contentDescription = "Тихая отправка",
                                            tint = if (silentMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    val canSend = inputText.trim().isNotEmpty() || !pendingImageBase64.isNullOrBlank()
                                    Surface(
                                        shape = CircleShape,
                                        color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        onClick = {
                                            if (canSend) {
                                                val activeEdit = editTarget
                                                if (activeEdit != null) {
                                                    onEditMessage(chat.id, activeEdit.id, inputText)
                                                    editTarget = null
                                                    inputText = ""
                                                } else {
                                                    onSendMessage(chat, inputText, pendingImageBase64, replyTarget, silentMode)
                                                    inputText = ""
                                                    pendingImageBase64 = null
                                                    replyTarget = null
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("send_message_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (editTarget != null) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Отправить",
                                                tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Message Action Bottom Sheet
    selectedMessage?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { selectedMessage = null },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                val availableReactions = if (isPremiumActive) QUICK_REACTIONS + PREMIUM_REACTIONS else QUICK_REACTIONS
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(availableReactions.size) { rIdx ->
                        val emoji = availableReactions[rIdx]
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                onToggleReaction(msg, emoji)
                                selectedMessage = null
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }

                ListItem(
                    headlineContent = { Text("Ответить") },
                    leadingContent = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    modifier = Modifier.clickable {
                        replyTarget = msg
                        editTarget = null
                        selectedMessage = null
                    }
                )
                ListItem(
                    headlineContent = { Text("Переслать") },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.Forward, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onForwardMessage(msg)
                        selectedMessage = null
                    }
                )
                if (msg.text.isNotBlank()) {
                    ListItem(
                        headlineContent = { Text("Копировать текст") },
                        leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(msg.text))
                            Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                            selectedMessage = null
                        }
                    )
                }
                if (chat != null && (chat.type != "channel" || currentUid in chat.adminUids)) {
                    ListItem(
                        headlineContent = { Text("Закрепить в чате") },
                        leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                        modifier = Modifier.clickable {
                            onPinMessage(chat.id, msg)
                            selectedMessage = null
                        }
                    )
                }
                if (msg.senderId == currentUid && msg.messageType !in listOf("poll", "gift")) {
                    ListItem(
                        headlineContent = { Text("Редактировать") },
                        leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        modifier = Modifier.clickable {
                            editTarget = msg
                            replyTarget = null
                            inputText = msg.text
                            selectedMessage = null
                        }
                    )
                }
                if (msg.senderId == currentUid || (chat != null && currentUid in chat.adminUids)) {
                    ListItem(
                        headlineContent = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                        leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.clickable {
                            onDeleteMessage(msg.chatId, msg.id)
                            selectedMessage = null
                        }
                    )
                }
            }
        }
    }

    if (showPollDialog && chat != null) {
        CreatePollDialog(
            onCreatePoll = { q, opts ->
                onSendPoll(chat, q, opts)
                showPollDialog = false
            },
            onDismiss = { showPollDialog = false }
        )
    }

    if (showGiftDialog && chat != null) {
        SendGiftDialog(
            chat = chat,
            currentUid = currentUid,
            walletBalance = walletBalance,
            vaultUnlocked = vaultUnlocked,
            onDismiss = { showGiftDialog = false },
            onSendGift = { recipientUid, amount, note ->
                onSendGift(chat, recipientUid, amount, note)
            }
        )
    }

    if (showChatInfoSheet && chat != null) {
        ChatInfoSheet(
            chat = chat,
            currentUid = currentUid,
            discoverableUsers = discoverableUsers,
            onDismiss = { showChatInfoSheet = false },
            onUpdateInfo = { title, desc -> onUpdateChatInfo(chat.id, title, desc) },
            onAddMember = { handle -> onAddMember(chat, handle) },
            onRemoveMember = { targetUid -> onRemoveMember(chat, targetUid) },
            onToggleAdmin = { targetUid -> onToggleAdmin(chat, targetUid) },
            onBoostChannel = onBoostChannel
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubbleRow(
    message: ChatMessage,
    linkedGift: ExlGift?,
    isMine: Boolean,
    isChannelPost: Boolean,
    showSenderName: Boolean,
    compact: Boolean,
    currentUid: String,
    onLongPress: () -> Unit,
    onReplyClick: (String) -> Unit,
    onReactionClick: (String) -> Unit,
    onVotePoll: (Int) -> Unit,
    onClaimGift: (String) -> Unit
) {
    val alignment = when {
        isChannelPost -> Alignment.CenterStart
        isMine -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    val bubbleColor = when {
        message.messageType == "gift" -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
        isMine -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor = when {
        message.messageType == "gift" -> MaterialTheme.colorScheme.onTertiaryContainer
        isMine -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val bubbleShape = when {
        isChannelPost -> RoundedCornerShape(18.dp)
        isMine -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp)
        else -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 5.dp, bottomEnd = 18.dp)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Surface(
            color = bubbleColor,
            contentColor = contentColor,
            shape = bubbleShape,
            tonalElevation = if (isMine) 0.dp else 1.dp,
            shadowElevation = if (isMine) 0.dp else 0.5.dp,
            modifier = Modifier
                .widthIn(min = 90.dp, max = if (isChannelPost) 356.dp else 308.dp)
                .clip(bubbleShape)
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongPress
                )
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 13.dp,
                    vertical = if (compact) 6.dp else 9.dp
                )
            ) {
                if (showSenderName && !isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                }

                if (!message.forwardedFromName.isNullOrBlank()) {
                    Text(
                        text = "Переслано от ${message.forwardedFromName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }

                if (!message.replyToMessageId.isNullOrBlank() && !message.replyToText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        onClick = { onReplyClick(message.replyToMessageId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = message.replyToSenderName ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (!message.imageBase64.isNullOrBlank()) {
                    val bmp = remember(message.imageBase64) { decodeBase64ImageBitmap(message.imageBase64) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Изображение",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        if (message.text.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                when {
                    message.messageType == "gift" -> {
                        val giftAmt = linkedGift?.amount ?: message.giftAmount ?: 0L
                        val isRecipient = linkedGift?.recipientUid == currentUid
                        val isClaimed = linkedGift?.claimed == true
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExlPremiumEmblem(size = 24.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "+$giftAmt Exl premium",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ExlPremiumViolet
                                    )
                                }
                                if (message.text.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                when {
                                    isClaimed -> {
                                        Text(
                                            text = "Подарок получен ✓",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GoogleBrandGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    isRecipient && !message.giftId.isNullOrBlank() -> {
                                        Button(
                                            onClick = { onClaimGift(message.giftId) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = GoogleBrandBlue),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Получить +$giftAmt Exl")
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = "Ожидает получения получателем",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    message.messageType == "poll" && !message.pollQuestion.isNullOrBlank() -> {
                        Text(
                            text = message.pollQuestion,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val totalVotes = message.pollVotes.values.sumOf { it.size }.coerceAtLeast(1)
                        message.pollOptions.forEachIndexed { idx, optLabel ->
                            val voters = message.pollVotes[idx.toString()].orEmpty()
                            val votedByMe = currentUid in voters
                            val fraction = if (message.pollVotes.values.sumOf { it.size } == 0) 0f
                            else voters.size.toFloat() / totalVotes.toFloat()

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (votedByMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                onClick = { onVotePoll(idx) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = optLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (votedByMe) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${(fraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }

                    message.text.isNotBlank() -> {
                        RichFormattedMessageText(
                            text = message.text,
                            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                // Reactions Row
                if (message.reactions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        message.reactions.forEach { (emoji, uids) ->
                            val reactedByMe = currentUid in uids
                            Surface(
                                shape = CircleShape,
                                color = if (reactedByMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                onClick = { onReactionClick(emoji) }
                            ) {
                                Text(
                                    text = "$emoji ${uids.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Timestamp, Silent, Edited & Read Ticks
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 2.dp)
                ) {
                    if (message.silent) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsOff,
                            contentDescription = "Без звука",
                            tint = contentColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    if (message.edited) {
                        Text(
                            text = "изм. ",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.65f)
                        )
                    }
                    Text(
                        text = formatClockOnly(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.7f)
                    )
                    if (isMine) {
                        Spacer(modifier = Modifier.width(3.dp))
                        val readByOthers = message.readByUids.any { it != currentUid }
                        Icon(
                            imageVector = if (readByOthers) Icons.Filled.DoneAll else Icons.Filled.Check,
                            contentDescription = if (readByOthers) "Прочитано" else "Отправлено",
                            tint = if (readByOthers) MaterialTheme.colorScheme.primary else contentColor.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun wallpaperBrushFor(key: String): Brush {
    val scheme = MaterialTheme.colorScheme
    return when (key) {
        "google_aurora" -> Brush.linearGradient(
            listOf(
                GoogleBrandBlue.copy(alpha = 0.08f),
                GoogleBrandRed.copy(alpha = 0.05f),
                GoogleBrandYellow.copy(alpha = 0.05f),
                GoogleBrandGreen.copy(alpha = 0.08f)
            )
        )
        "google_blue" -> Brush.verticalGradient(
            listOf(GoogleBrandBlue.copy(alpha = 0.14f), scheme.surfaceContainerLow.copy(alpha = 0.55f))
        )
        "emerald" -> Brush.verticalGradient(
            listOf(GoogleBrandGreen.copy(alpha = 0.14f), scheme.surfaceContainerLow.copy(alpha = 0.55f))
        )
        "warm" -> Brush.verticalGradient(
            listOf(GoogleBrandYellow.copy(alpha = 0.14f), scheme.surface.copy(alpha = 0.55f))
        )
        else -> Brush.verticalGradient(
            listOf(Color.Transparent, Color.Transparent)
        )
    }
}
