package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChatListItem
import com.example.model.ChatRoom
import com.example.model.Contact
import com.example.model.PublicHandle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatModalSheet(
    contacts: List<Contact>,
    discoverableUsers: List<PublicHandle>,
    onDismiss: () -> Unit,
    onStartDirectChat: (PublicHandle) -> Unit,
    onCreateGroupOrChannel: (
        type: String,
        isPublic: Boolean,
        title: String,
        description: String,
        selectedContacts: List<Contact>
    ) -> Unit
) {
    var mode by remember { mutableStateOf("menu") } // menu, direct, group, channel
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    val selectedUids = remember { mutableStateListOf<String>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            when (mode) {
                "menu" -> {
                    Text(
                        text = "Новое общение",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    ListItem(
                        headlineContent = { Text("Личный чат") },
                        supportingContent = { Text("Выбрать пользователя из Exlgram") },
                        leadingContent = {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                        },
                        modifier = Modifier
                            .clickable { mode = "direct" }
                            .testTag("new_direct_chat_option")
                    )
                    ListItem(
                        headlineContent = { Text("Создать группу") },
                        supportingContent = { Text("Общий чат с опросами, ответами и реакциями") },
                        leadingContent = {
                            Icon(Icons.Outlined.Group, contentDescription = null)
                        },
                        modifier = Modifier
                            .clickable {
                                isPublic = false
                                mode = "group"
                            }
                            .testTag("new_group_option")
                    )
                    ListItem(
                        headlineContent = { Text("Создать канал") },
                        supportingContent = { Text("Лента публикаций для подписчиков") },
                        leadingContent = {
                            Icon(Icons.Outlined.Campaign, contentDescription = null)
                        },
                        modifier = Modifier
                            .clickable {
                                isPublic = true
                                mode = "channel"
                            }
                            .testTag("new_channel_option")
                    )
                }

                "direct" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Начать личный чат",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { mode = "menu" }) { Text("Назад") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val allCandidates = remember(contacts, discoverableUsers) {
                        val contactHandles = contacts.map {
                            PublicHandle(
                                userId = it.contactUid,
                                username = it.username,
                                displayName = it.displayName,
                                bio = it.bio,
                                photoUrl = it.photoUrl
                            )
                        }
                        (contactHandles + discoverableUsers).distinctBy { it.userId }
                    }
                    if (allCandidates.isEmpty()) {
                        Text(
                            text = "Пока нет доступных пользователей. Используйте поиск по @username во вкладке «Контакты».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(allCandidates, key = { it.userId }) { user ->
                                ListItem(
                                    headlineContent = { Text(user.displayName) },
                                    supportingContent = { Text("@${user.username}") },
                                    leadingContent = {
                                        ExlgramAvatar(
                                            name = user.displayName,
                                            photoUrl = user.photoUrl,
                                            size = 42.dp
                                        )
                                    },
                                    modifier = Modifier.clickable { onStartDirectChat(user) }
                                )
                            }
                        }
                    }
                }

                "group", "channel" -> {
                    val isChannel = mode == "channel"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isChannel) "Новый канал" else "Новая группа",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { mode = "menu" }) { Text("Назад") }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text(if (isChannel) "Название канала" else "Название группы") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_title_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(300) },
                        label = { Text("Описание (необязательно)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Public, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPublic) "Публичный доступ" else "Приватный доступ",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isPublic) "Виден всем пользователям во вкладке «Каналы»"
                                else "Только для приглашённых участников",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }

                    if (contacts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Добавить участников из контактов:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                            items(contacts, key = { it.contactUid }) { contact ->
                                val checked = contact.contactUid in selectedUids
                                ListItem(
                                    headlineContent = { Text(contact.displayName) },
                                    supportingContent = { Text("@${contact.username}") },
                                    trailingContent = {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = {
                                                if (checked) selectedUids.remove(contact.contactUid)
                                                else selectedUids.add(contact.contactUid)
                                            }
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        if (checked) selectedUids.remove(contact.contactUid)
                                        else selectedUids.add(contact.contactUid)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val chosen = contacts.filter { it.contactUid in selectedUids }
                            onCreateGroupOrChannel(mode, isPublic, title, description, chosen)
                        },
                        enabled = title.trim().isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_room_submit_button")
                    ) {
                        Text(if (isChannel) "Создать канал" else "Создать группу")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardMessageSheet(
    currentUid: String,
    chats: List<ChatListItem>,
    onSelectChat: (ChatRoom) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Переслать сообщение",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(chats, key = { it.chat.id }) { item ->
                    val chat = item.chat
                    val canWrite = chat.type != "channel" || currentUid in chat.adminUids
                    if (canWrite) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = chat.displayTitleFor(currentUid),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            supportingContent = {
                                Text(
                                    when (chat.type) {
                                        "saved" -> "Личное облако"
                                        "channel" -> "Канал"
                                        "group" -> "Группа"
                                        else -> "Личный чат"
                                    }
                                )
                            },
                            leadingContent = {
                                ExlgramAvatar(
                                    name = chat.displayTitleFor(currentUid),
                                    photoUrl = chat.displayPhotoFor(currentUid),
                                    chatType = chat.type,
                                    size = 44.dp
                                )
                            },
                            modifier = Modifier.clickable { onSelectChat(chat) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreatePollDialog(
    onCreatePoll: (question: String, options: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Создать опрос") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(255) },
                    label = { Text("Вопрос") },
                    modifier = Modifier.fillMaxWidth()
                )
                options.forEachIndexed { index, opt ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = opt,
                            onValueChange = { options[index] = it.take(100) },
                            label = { Text("Вариант ${index + 1}") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (options.size > 2) {
                            IconButton(onClick = { options.removeAt(index) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Удалить вариант")
                            }
                        }
                    }
                }
                if (options.size < 5) {
                    OutlinedButton(
                        onClick = { options.add("") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Добавить вариант")
                    }
                }
            }
        },
        confirmButton = {
            val validOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = { onCreatePoll(question.trim(), validOptions) },
                enabled = question.trim().isNotEmpty() && validOptions.size >= 2
            ) {
                Text("Опубликовать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun CreateFolderDialog(
    onCreateFolder: (title: String, iconKey: String, includedTypes: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    val selectedTypes = remember { mutableStateListOf("direct") }

    val availableTypes = listOf(
        "direct" to "Личные",
        "group" to "Группы",
        "channel" to "Каналы",
        "saved" to "Избранное"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая папка чатов") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(32) },
                    label = { Text("Название папки (например, Работа)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Включить типы чатов:",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableTypes.take(2).forEach { (key, label) ->
                        val active = key in selectedTypes
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedTypes.remove(key) else selectedTypes.add(key)
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableTypes.drop(2).forEach { (key, label) ->
                        val active = key in selectedTypes
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedTypes.remove(key) else selectedTypes.add(key)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateFolder(title.trim(), "folder", selectedTypes.toList()) },
                enabled = title.trim().isNotEmpty() && selectedTypes.isNotEmpty()
            ) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
