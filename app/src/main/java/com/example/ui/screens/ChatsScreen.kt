package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.model.ChatFolder
import com.example.model.ChatListItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserStory
import com.example.ui.components.ExlgramAvatar
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.StoriesStrip
import com.example.ui.components.formatTelegramTime
import com.example.ui.theme.GoogleBrandRed
import kotlinx.coroutines.launch

private data class FolderTabSpec(
    val id: String,
    val title: String,
    val predicate: (ChatListItem) -> Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    currentUid: String,
    myProfile: UserProfile?,
    chatListState: UiState<List<ChatListItem>>,
    foldersState: UiState<List<ChatFolder>>,
    stories: List<UserStory>,
    draftsMap: Map<String, String>,
    compactMode: Boolean,
    searchQuery: String,
    selectedChatId: String?,
    onSearchQueryChange: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenProfileSheet: () -> Unit,
    onSelectChat: (String) -> Unit,
    onTogglePin: (ChatListItem) -> Unit,
    onToggleMute: (ChatListItem) -> Unit,
    onToggleArchive: (ChatListItem) -> Unit,
    onCreateFolderClick: () -> Unit,
    onAddStoryClick: () -> Unit,
    onStoryClick: (UserStory) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showArchived by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<ChatListItem?>(null) }

    val customFolders = (foldersState as? UiState.Success)?.data.orEmpty()
    val tabs = remember(customFolders) {
        buildList {
            add(FolderTabSpec("all", "Все") { true })
            add(FolderTabSpec("personal", "Личные") { it.chat.type == "direct" || it.chat.type == "saved" })
            add(FolderTabSpec("groups", "Группы") { it.chat.type == "group" })
            add(FolderTabSpec("channels", "Каналы") { it.chat.type == "channel" })
            add(FolderTabSpec("unread", "Непрочит.") { it.isUnread })
            customFolders.forEach { folder ->
                add(
                    FolderTabSpec(
                        id = "custom_${folder.id}",
                        title = folder.title,
                        predicate = { item -> item.chat.type in folder.includedTypes }
                    )
                )
            }
        }
    }

    val pagerState = rememberPagerState(pageCount = { tabs.size })

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        // Compact Frosted Google Pill Search Bar
        FrostedGlassSurface(
            shape = CircleShape,
            alpha = 0.84f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactMode) 12.dp else 16.dp,
                    vertical = if (compactMode) 5.dp else 10.dp
                )
                .height(if (compactMode) 44.dp else 52.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("open_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Меню навигации",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compactMode) 20.dp else 24.dp)
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Поиск в Exlgram",
                                style = if (compactMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = (if (compactMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge)
                            .copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_chats_input")
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Очистить поиск",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenProfileSheet,
                        modifier = Modifier.testTag("top_profile_avatar_button")
                    ) {
                        ExlgramAvatar(
                            name = myProfile?.displayName ?: "Exlgram",
                            photoUrl = myProfile?.photoUrl,
                            avatarBase64 = myProfile?.avatarBase64,
                            emojiStatus = myProfile?.emojiStatus,
                            size = if (compactMode) 30.dp else 34.dp
                        )
                    }
                }
            }
        }

        // Compact Stories Bar
        if (searchQuery.isBlank()) {
            StoriesStrip(
                currentUid = currentUid,
                myProfile = myProfile,
                stories = stories,
                compact = compactMode,
                onAddStoryClick = onAddStoryClick,
                onStoryClick = onStoryClick
            )
        }

        // Translucent Compact Folder Tabs
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactMode) 38.dp else 46.dp)
        ) {
            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage.coerceAtMost(tabs.lastIndex),
                edgePadding = if (compactMode) 12.dp else 16.dp,
                containerColor = Color.Transparent,
                divider = {},
                indicator = { tabPositions ->
                    val idx = pagerState.currentPage.coerceAtMost(tabPositions.lastIndex)
                    if (tabPositions.isNotEmpty()) {
                        TabRowDefaults.PrimaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                            width = 32.dp,
                            height = 2.5.dp,
                            shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = pagerState.currentPage == index
                    Tab(
                        selected = selected,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        modifier = Modifier.height(if (compactMode) 36.dp else 44.dp),
                        text = {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
            IconButton(
                onClick = onCreateFolderClick,
                modifier = Modifier
                    .size(40.dp)
                    .padding(end = 4.dp)
                    .testTag("add_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Создать папку",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))

        when (chatListState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chatListState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is UiState.Success -> {
                val allItems = chatListState.data
                val archivedItems = remember(allItems) { allItems.filter { it.pref?.archived == true } }
                val activeItems = remember(allItems) { allItems.filter { it.pref?.archived != true } }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val spec = tabs[pageIndex]
                    val filtered = remember(activeItems, archivedItems, showArchived, searchQuery, spec) {
                        val source = if (showArchived && pageIndex == 0) archivedItems else activeItems
                        source.filter { item ->
                            spec.predicate(item) && (
                                searchQuery.isBlank() ||
                                    item.chat.displayTitleFor(currentUid).contains(searchQuery, ignoreCase = true) ||
                                    (item.chat.lastMessageText ?: "").contains(searchQuery, ignoreCase = true)
                                )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 84.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compactMode) 3.dp else 5.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (pageIndex == 0 && archivedItems.isNotEmpty()) {
                            item(key = "archive_banner") {
                                FrostedGlassSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                        .clickable { showArchived = !showArchived }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compactMode) 8.dp else 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Archive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = if (showArchived) "Назад ко всем чатам" else "Архив чатов (${archivedItems.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item(key = "empty_state") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 28.dp, vertical = 48.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Forum,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "В этой папке пока пусто",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Нажмите кнопку «+» внизу, чтобы начать личный чат, группу или канал.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(filtered, key = { it.chat.id }) { item ->
                                ChatRowItem(
                                    currentUid = currentUid,
                                    item = item,
                                    draft = draftsMap[item.chat.id],
                                    compact = compactMode,
                                    isSelected = item.chat.id == selectedChatId,
                                    onClick = { onSelectChat(item.chat.id) },
                                    onLongClick = { actionTarget = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    actionTarget?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = target.chat.displayTitleFor(currentUid),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                val isPinned = target.pref?.pinned == true
                val isMuted = target.pref?.muted == true
                val isArchived = target.pref?.archived == true

                ListItem(
                    headlineContent = { Text(if (isPinned) "Открепить чат" else "Закрепить наверху") },
                    leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onTogglePin(target)
                        actionTarget = null
                    }
                )
                ListItem(
                    headlineContent = { Text(if (isMuted) "Включить уведомления" else "Отключить уведомления") },
                    leadingContent = { Icon(Icons.Outlined.NotificationsOff, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleMute(target)
                        actionTarget = null
                    }
                )
                if (target.chat.type != "saved") {
                    ListItem(
                        headlineContent = { Text(if (isArchived) "Вернуть из архива" else "Архивировать чат") },
                        leadingContent = {
                            Icon(
                                if (isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier.clickable {
                            onToggleArchive(target)
                            actionTarget = null
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRowItem(
    currentUid: String,
    item: ChatListItem,
    draft: String?,
    compact: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val chat = item.chat
    val title = remember(chat, currentUid) { chat.displayTitleFor(currentUid) }
    val timeLabel = remember(chat.lastMessageAt, chat.createdAt) {
        formatTelegramTime(chat.lastMessageAt ?: chat.createdAt)
    }
    val isPinned = item.pref?.pinned == true
    val isMuted = item.pref?.muted == true

    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.70f)
        },
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 0.5.dp)
            .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("chat_row_${chat.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 7.dp else 10.dp
                )
        ) {
            ExlgramAvatar(
                name = title,
                photoUrl = chat.displayPhotoFor(currentUid),
                chatType = chat.type,
                size = if (compact) 46.dp else 52.dp,
                online = chat.type == "direct"
            )
            Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isMuted) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.NotificationsOff,
                            contentDescription = "Без звука",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (draft.isNullOrBlank() && chat.lastMessageSenderId == currentUid) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "Отправлено",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(if (compact) 1.dp else 3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!draft.isNullOrBlank()) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = GoogleBrandRed, fontWeight = FontWeight.SemiBold)) {
                                    append("Черновик: ")
                                }
                                append(draft.replace('\n', ' '))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val previewPrefix = when {
                            chat.type == "group" && !chat.lastMessageSenderName.isNullOrBlank() && !chat.lastMessageText.isNullOrBlank() ->
                                "${chat.lastMessageSenderName}: "
                            else -> ""
                        }
                        Text(
                            text = previewPrefix + (chat.lastMessageText ?: "Нет сообщений"),
                            style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(visible = item.isUnread) {
                        Badge(
                            containerColor = if (isMuted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(start = 6.dp)
                        ) {
                            Text("1")
                        }
                    }

                    if (isPinned && !item.isUnread) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Закреплён",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
