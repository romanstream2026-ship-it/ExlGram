package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Contact
import com.example.model.PublicHandle
import com.example.model.UiState
import com.example.ui.components.ExlgramAvatar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    contactsState: UiState<List<Contact>>,
    discoverableState: UiState<List<PublicHandle>>,
    compactMode: Boolean,
    onSearchHandle: (String, (PublicHandle?) -> Unit) -> Unit,
    onAddContact: (PublicHandle) -> Unit,
    onRemoveContact: (String) -> Unit,
    onStartChatWithHandle: (PublicHandle) -> Unit,
    onStartChatWithContact: (Contact) -> Unit
) {
    var handleQuery by remember { mutableStateOf("") }
    var lookupResult by remember { mutableStateOf<PublicHandle?>(null) }
    var lookupSearched by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ),
                title = {
                    Text(
                        text = "Контакты",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(bottom = 84.dp, top = 6.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item(key = "handle_search_box") {
                Column(modifier = Modifier.padding(horizontal = if (compactMode) 12.dp else 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = handleQuery,
                            onValueChange = {
                                handleQuery = it
                                lookupSearched = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            placeholder = { Text("Найти по @username") },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_username_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onSearchHandle(handleQuery) { found ->
                                    lookupResult = found
                                    lookupSearched = true
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Найти")
                        }
                    }

                    if (lookupSearched) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val found = lookupResult
                        if (found != null) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    ExlgramAvatar(
                                        name = found.displayName,
                                        photoUrl = found.effectivePhoto(),
                                        emojiStatus = found.emojiStatus,
                                        size = 44.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(found.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("@${found.username}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onAddContact(found) }) {
                                        Icon(Icons.Outlined.PersonAdd, contentDescription = "В контакты")
                                    }
                                    IconButton(onClick = { onStartChatWithHandle(found) }) {
                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Написать")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Пользователь не найден",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            item(key = "my_contacts_header") {
                Text(
                    text = "Мои контакты",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            when (contactsState) {
                is UiState.Loading -> {
                    item(key = "contacts_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                }
                is UiState.Error -> {
                    item(key = "contacts_error") {
                        Text(
                            text = contactsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val contacts = contactsState.data
                    if (contacts.isEmpty()) {
                        item(key = "contacts_empty") {
                            Text(
                                text = "Список контактов пуст — добавьте пользователей ниже.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        items(contacts, key = { "contact_${it.contactUid}" }) { contact ->
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(contact.displayName, fontWeight = FontWeight.Medium) },
                                supportingContent = { Text("@${contact.username}") },
                                leadingContent = {
                                    ExlgramAvatar(name = contact.displayName, photoUrl = contact.photoUrl, size = 42.dp)
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { onStartChatWithContact(contact) }) {
                                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Написать")
                                        }
                                        IconButton(onClick = { onRemoveContact(contact.contactUid) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить")
                                        }
                                    }
                                },
                                modifier = Modifier.clickable { onStartChatWithContact(contact) }
                            )
                        }
                    }
                }
            }

            item(key = "discover_header") {
                Text(
                    text = "Люди в Exlgram",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            when (discoverableState) {
                is UiState.Success -> {
                    val savedIds = (contactsState as? UiState.Success)?.data?.map { it.contactUid }?.toSet().orEmpty()
                    val people = discoverableState.data.filter {
                        handleQuery.isBlank() ||
                            it.displayName.contains(handleQuery, ignoreCase = true) ||
                            it.username.contains(handleQuery, ignoreCase = true)
                    }
                    if (people.isEmpty()) {
                        item(key = "discover_empty") {
                            Text(
                                text = "Другие пользователи появятся здесь после входа.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(people, key = { "discover_${it.userId}" }) { user ->
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(user.displayName, fontWeight = FontWeight.Medium) },
                                supportingContent = {
                                    Text("@${user.username}${if (!user.bio.isNullOrBlank()) " • ${user.bio}" else ""}")
                                },
                                leadingContent = {
                                    ExlgramAvatar(
                                        name = user.displayName,
                                        photoUrl = user.effectivePhoto(),
                                        emojiStatus = user.emojiStatus,
                                        size = 42.dp
                                    )
                                },
                                trailingContent = {
                                    Row {
                                        if (user.userId !in savedIds) {
                                            IconButton(onClick = { onAddContact(user) }) {
                                                Icon(Icons.Outlined.PersonAdd, contentDescription = "Добавить в контакты")
                                            }
                                        }
                                        IconButton(onClick = { onStartChatWithHandle(user) }) {
                                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Написать")
                                        }
                                    }
                                },
                                modifier = Modifier.clickable { onStartChatWithHandle(user) }
                            )
                        }
                    }
                }
                is UiState.Loading -> {
                    item(key = "discover_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        }
                    }
                }
                is UiState.Error -> {}
            }
        }
    }
}
