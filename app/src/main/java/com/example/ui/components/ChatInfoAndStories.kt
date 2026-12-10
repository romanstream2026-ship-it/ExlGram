package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ChatRoom
import com.example.model.PublicHandle
import com.example.model.UserProfile
import com.example.model.UserStory
import com.example.ui.theme.ExlPremiumGold
import com.example.ui.theme.ExlPremiumViolet
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow
import kotlinx.coroutines.launch

@Composable
fun StoriesStrip(
    currentUid: String,
    myProfile: UserProfile?,
    stories: List<UserStory>,
    compact: Boolean,
    onAddStoryClick: () -> Unit,
    onStoryClick: (UserStory) -> Unit
) {
    val ringSize = if (compact) 46.dp else 54.dp
    val avatarSize = if (compact) 40.dp else 48.dp

    val groupedStories = remember(stories) {
        stories.groupBy { it.userId }.values.map { it.first() }
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (compact) 4.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "add_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(if (compact) 54.dp else 62.dp)
                    .clickable(onClick = onAddStoryClick)
                    .testTag("add_story_button")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(ringSize)
                            .clip(CircleShape)
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ExlgramAvatar(
                            name = myProfile?.displayName ?: "Я",
                            photoUrl = myProfile?.photoUrl,
                            avatarBase64 = myProfile?.avatarBase64,
                            size = avatarSize
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = GoogleBrandBlue,
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Новая история",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "История",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(groupedStories, key = { it.id }) { story ->
            val seen = currentUid in story.viewedByUids
            val ringBrush = if (seen) {
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.colorScheme.outlineVariant
                    )
                )
            } else {
                Brush.sweepGradient(
                    listOf(
                        GoogleBrandBlue,
                        GoogleBrandRed,
                        GoogleBrandYellow,
                        GoogleBrandGreen,
                        GoogleBrandBlue
                    )
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(if (compact) 54.dp else 62.dp)
                    .clickable { onStoryClick(story) }
                    .testTag("story_item_${story.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(ringSize)
                        .clip(CircleShape)
                        .border(2.dp, ringBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ExlgramAvatar(
                        name = story.authorName,
                        photoUrl = story.authorAvatar,
                        size = avatarSize
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (story.userId == currentUid) "Вы" else story.authorName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (seen) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishStorySheet(
    onDismiss: () -> Unit,
    onPublish: (caption: String, imageBase64: String?, accentColor: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var caption by remember { mutableStateOf("") }
    var accent by remember { mutableStateOf("blue") }
    var imageBase64 by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = compressImageUriToBase64(context, uri, maxDim = 680, maxBytes = 190_000)
                if (compressed != null) {
                    imageBase64 = compressed
                } else {
                    Toast.makeText(context, "Не удалось обработать фото", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Новая история (24 ч)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(240) },
                label = { Text("Текст или статус") },
                placeholder = { Text("Поделитесь моментом с контактами...") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Фон:", style = MaterialTheme.typography.labelLarge)
                listOf(
                    "blue" to GoogleBrandBlue,
                    "red" to GoogleBrandRed,
                    "yellow" to GoogleBrandYellow,
                    "green" to GoogleBrandGreen,
                    "violet" to ExlPremiumViolet
                ).forEach { (key, color) ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (accent == key) 3.dp else 1.dp,
                                color = if (accent == key) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { accent = key }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageBase64 == null) "Фото" else "Заменить")
                }
            }

            imageBase64?.let { raw ->
                val bmp = remember(raw) { decodeBase64ImageBitmap(raw) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Фото истории",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }

            Button(
                onClick = {
                    onPublish(caption, imageBase64, accent)
                    onDismiss()
                },
                enabled = caption.trim().isNotEmpty() || !imageBase64.isNullOrBlank(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Опубликовать историю")
            }
        }
    }
}

@Composable
fun StoryViewerDialog(
    stories: List<UserStory>,
    initialStory: UserStory,
    currentUid: String,
    onDismiss: () -> Unit,
    onMarkViewed: (UserStory) -> Unit,
    onReact: (UserStory, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val startIndex = remember(initialStory.id, stories) {
        stories.indexOfFirst { it.id == initialStory.id }.coerceAtLeast(0)
    }
    var index by remember { mutableIntStateOf(startIndex) }
    val currentStory = stories.getOrNull(index)

    LaunchedEffect(currentStory?.id) {
        if (currentStory != null) onMarkViewed(currentStory)
    }

    if (currentStory == null) {
        onDismiss()
        return
    }

    val bgBrush = when (currentStory.accentColor) {
        "red" -> Brush.verticalGradient(listOf(GoogleBrandRed, Color(0xFF1F1215)))
        "yellow" -> Brush.verticalGradient(listOf(GoogleBrandYellow.copy(alpha = 0.9f), Color(0xFF211C0E)))
        "green" -> Brush.verticalGradient(listOf(GoogleBrandGreen, Color(0xFF0E2116)))
        "violet" -> Brush.verticalGradient(listOf(ExlPremiumViolet, Color(0xFF161028)))
        else -> Brush.verticalGradient(listOf(GoogleBrandBlue, Color(0xFF0F1B2E)))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
        ) {
            // Optional Story Photo
            currentStory.imageBase64?.let { raw ->
                val bmp = remember(raw) { decodeBase64ImageBitmap(raw) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "История",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                }
            }

            // Left / Right tap zones
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable {
                            if (index > 0) index-- else onDismiss()
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable {
                            if (index < stories.lastIndex) index++ else onDismiss()
                        }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                // Progress Bars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    stories.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx <= index) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExlgramAvatar(
                        name = currentStory.authorName,
                        photoUrl = currentStory.authorAvatar,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentStory.authorName,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "@${currentStory.authorUsername} • ${formatClockOnly(currentStory.createdAt)}",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (currentStory.userId == currentUid) {
                        IconButton(onClick = {
                            onDelete(currentStory.id)
                            onDismiss()
                        }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (currentStory.caption.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = currentStory.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Story Reactions Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    listOf("❤️", "🔥", "👏", "💎", "😂").forEach { emoji ->
                        val count = currentStory.reactions[emoji]?.size ?: 0
                        val reacted = currentUid in currentStory.reactions[emoji].orEmpty()
                        Surface(
                            shape = CircleShape,
                            color = if (reacted) Color.White.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.38f),
                            onClick = { onReact(currentStory, emoji) }
                        ) {
                            Text(
                                text = if (count > 0) "$emoji $count" else emoji,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoSheet(
    chat: ChatRoom,
    currentUid: String,
    discoverableUsers: List<PublicHandle>,
    onDismiss: () -> Unit,
    onUpdateInfo: (title: String, description: String) -> Unit,
    onAddMember: (PublicHandle) -> Unit,
    onRemoveMember: (String) -> Unit,
    onToggleAdmin: (String) -> Unit,
    onBoostChannel: (ChatRoom) -> Unit
) {
    val isAdmin = currentUid in chat.adminUids || chat.ownerId == currentUid
    var showEdit by remember { mutableStateOf(false) }
    var showAddMember by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            item(key = "header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExlgramAvatar(
                        name = chat.displayTitleFor(currentUid),
                        photoUrl = chat.displayPhotoFor(currentUid),
                        chatType = chat.type,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chat.displayTitleFor(currentUid),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val kindLabel = when (chat.type) {
                            "saved" -> "Облачное хранилище"
                            "channel" -> if (chat.visibility == "public") "Публичный канал" else "Частный канал"
                            "group" -> if (chat.visibility == "public") "Открытая группа" else "Закрытая группа"
                            else -> "Личный чат"
                        }
                        Text(
                            text = "$kindLabel • ${chat.memberCount} участн." +
                                if (chat.boostCount > 0) " • ⚡${chat.boostCount}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isAdmin && chat.type in listOf("group", "channel")) {
                        IconButton(onClick = { showEdit = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Редактировать")
                        }
                    }
                }
            }

            if (!chat.description.isNullOrBlank()) {
                item(key = "desc") {
                    FrostedGlassSurface(shape = RoundedCornerShape(14.dp)) {
                        Text(
                            text = chat.description,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }

            if (chat.visibility == "public") {
                item(key = "boost") {
                    FilledTonalButton(
                        onClick = { onBoostChannel(chat) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = ExlPremiumGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Буст канала (25 Exl premium)")
                    }
                }
            }

            if (chat.type in listOf("group", "channel")) {
                item(key = "members_header") {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Участники (${chat.memberUids.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAdmin) {
                            TextButton(onClick = { showAddMember = !showAddMember }) {
                                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Добавить")
                            }
                        }
                    }
                }

                if (showAddMember && isAdmin) {
                    val candidates = discoverableUsers.filter { it.userId !in chat.memberUids }
                    items(candidates.take(8), key = { "cand_${it.userId}" }) { user ->
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                            headlineContent = { Text(user.displayName) },
                            supportingContent = { Text("@${user.username}") },
                            leadingContent = {
                                ExlgramAvatar(name = user.displayName, photoUrl = user.effectivePhoto(), size = 38.dp)
                            },
                            trailingContent = {
                                FilledTonalButton(onClick = {
                                    onAddMember(user)
                                    showAddMember = false
                                }) {
                                    Text("Пригласить")
                                }
                            }
                        )
                    }
                }

                items(chat.memberUids, key = { "mem_$it" }) { memberUid ->
                    val name = chat.memberNames[memberUid] ?: "Участник ${memberUid.take(5)}"
                    val isMemberOwner = memberUid == chat.ownerId
                    val isMemberAdmin = memberUid in chat.adminUids
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Text(if (memberUid == currentUid) "$name (Вы)" else name)
                        },
                        supportingContent = {
                            Text(
                                when {
                                    isMemberOwner -> "Владелец"
                                    isMemberAdmin -> "Администратор"
                                    else -> "Участник"
                                },
                                color = if (isMemberAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingContent = {
                            ExlgramAvatar(
                                name = name,
                                photoUrl = chat.memberPhotos[memberUid],
                                size = 38.dp
                            )
                        },
                        trailingContent = {
                            if (isAdmin && !isMemberOwner && memberUid != currentUid) {
                                Row {
                                    IconButton(onClick = { onToggleAdmin(memberUid) }) {
                                        Icon(
                                            Icons.Outlined.AdminPanelSettings,
                                            contentDescription = "Назначить/снять админа",
                                            tint = if (isMemberAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRemoveMember(memberUid) }) {
                                        Icon(
                                            Icons.Outlined.PersonRemove,
                                            contentDescription = "Удалить участника",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showEdit) {
        var titleInput by remember { mutableStateOf(chat.title) }
        var descInput by remember { mutableStateOf(chat.description ?: "") }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("Редактировать чат") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it.take(100) },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it.take(300) },
                        label = { Text("Описание") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateInfo(titleInput, descInput)
                        showEdit = false
                    },
                    enabled = titleInput.trim().isNotEmpty()
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
fun SendGiftDialog(
    chat: ChatRoom,
    currentUid: String,
    walletBalance: Long,
    vaultUnlocked: Boolean,
    onDismiss: () -> Unit,
    onSendGift: (recipientUid: String, amount: Long, note: String) -> Unit
) {
    val recipients = remember(chat, currentUid) {
        chat.memberUids.filter { it != currentUid }
    }
    var selectedRecipient by remember { mutableStateOf(recipients.firstOrNull() ?: "") }
    var selectedAmount by remember { mutableStateOf(50L) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExlPremiumEmblem(size = 24.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Подарок Exl premium")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!vaultUnlocked) {
                    Text(
                        text = "Сначала откройте сейф Exl premium в меню (пароль) для отправки подарков.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (recipients.isEmpty()) {
                    Text(
                        text = "В этом чате пока нет других участников для подарка.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        text = "Ваш баланс: $walletBalance Exl premium",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (recipients.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(recipients) { uid ->
                                val name = chat.memberNames[uid] ?: uid.take(6)
                                Surface(
                                    shape = CircleShape,
                                    color = if (selectedRecipient == uid) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = if (selectedRecipient == uid) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    onClick = { selectedRecipient = uid }
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        val targetName = chat.memberNames[selectedRecipient] ?: "Собеседнику"
                        Text("Получатель: $targetName", style = MaterialTheme.typography.bodyMedium)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25L, 50L, 100L, 250L).forEach { amt ->
                            Surface(
                                shape = CircleShape,
                                color = if (selectedAmount == amt) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = { selectedAmount = amt }
                            ) {
                                Text(
                                    text = "$amt",
                                    color = if (selectedAmount == amt) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(160) },
                        label = { Text("Пожелание (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSendGift(selectedRecipient, selectedAmount, note)
                    onDismiss()
                },
                enabled = vaultUnlocked && recipients.isNotEmpty() && selectedRecipient.isNotBlank() && walletBalance >= selectedAmount
            ) {
                Text("Подарить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
