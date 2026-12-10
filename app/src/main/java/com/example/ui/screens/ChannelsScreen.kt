package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChatRoom
import com.example.model.UiState
import com.example.ui.components.ExlgramAvatar
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.theme.ExlPremiumGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelsScreen(
    currentUid: String,
    publicChatsState: UiState<List<ChatRoom>>,
    compactMode: Boolean,
    onOpenChat: (String) -> Unit,
    onJoinOrLeave: (ChatRoom, Boolean) -> Unit,
    onBoostChannel: (ChatRoom) -> Unit,
    onCreateChannelClick: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("all") }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ),
                title = {
                    Text(
                        text = "Каналы и сообщества",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    IconButton(onClick = onCreateChannelClick) {
                        Icon(Icons.Filled.Add, contentDescription = "Создать канал")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text("Поиск публичных каналов и групп") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactMode) 12.dp else 16.dp, vertical = 4.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = if (compactMode) 12.dp else 16.dp, vertical = 2.dp)
            ) {
                FilterChip(
                    selected = filterType == "all",
                    onClick = { filterType = "all" },
                    label = { Text("Все") }
                )
                FilterChip(
                    selected = filterType == "channel",
                    onClick = { filterType = "channel" },
                    label = { Text("Каналы") }
                )
                FilterChip(
                    selected = filterType == "group",
                    onClick = { filterType = "group" },
                    label = { Text("Группы") }
                )
            }

            when (publicChatsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(publicChatsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val items = remember(publicChatsState.data, query, filterType) {
                        publicChatsState.data.filter { chat ->
                            (filterType == "all" || chat.type == filterType) &&
                                (query.isBlank() ||
                                    chat.title.contains(query, ignoreCase = true) ||
                                    (chat.description ?: "").contains(query, ignoreCase = true))
                        }
                    }

                    if (items.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(50.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Публичные каналы пока не созданы",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Создайте свой публичный канал или открытую группу в Exlgram.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onCreateChannelClick,
                                modifier = Modifier.testTag("empty_create_channel_button")
                            ) {
                                Text("Создать канал")
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                horizontal = if (compactMode) 10.dp else 16.dp,
                                vertical = 6.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id }) { chat ->
                                val isMember = currentUid in chat.memberUids
                                FrostedGlassSurface(
                                    shape = RoundedCornerShape(if (compactMode) 18.dp else 22.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat(chat.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(if (compactMode) 12.dp else 16.dp)
                                    ) {
                                        ExlgramAvatar(
                                            name = chat.title,
                                            photoUrl = chat.photoUrl,
                                            chatType = chat.type,
                                            size = if (compactMode) 46.dp else 52.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = chat.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${if (chat.type == "channel") "Канал" else "Группа"} • ${chat.memberCount}" +
                                                    if (chat.boostCount > 0) " • ⚡${chat.boostCount}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (!chat.description.isNullOrBlank()) {
                                                Text(
                                                    text = chat.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onBoostChannel(chat) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = "Буст канала (Exl premium)",
                                                tint = ExlPremiumGold
                                            )
                                        }
                                        if (isMember) {
                                            FilledTonalButton(
                                                onClick = { onOpenChat(chat.id) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("Открыть")
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onJoinOrLeave(chat, true) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("Вступить")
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
    }
}
