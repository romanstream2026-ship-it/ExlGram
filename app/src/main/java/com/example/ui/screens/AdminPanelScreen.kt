package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminEntry
import com.example.model.ChatRoom
import com.example.model.UserProfile
import com.example.ui.components.ExlgramAvatar
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.GoogleBlurredBackground
import com.example.ui.components.UserRoleAndPremiumChip
import com.example.ui.theme.ExlAdminCrimson
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isAdminOrDev: Boolean,
    allUsers: List<UserProfile>,
    admins: List<AdminEntry>,
    publicChats: List<ChatRoom>,
    blurIntensity: String,
    onBack: () -> Unit,
    onGrantExlPremium: (targetUid: String, targetName: String, amount: Long) -> Unit,
    onSetUserRole: (targetUid: String, targetUsername: String, newRole: String) -> Unit,
    onDeletePublicChat: (chatId: String) -> Unit
) {
    BackHandler(onBack = onBack)
    var userSearch by remember { mutableStateOf("") }

    GoogleBlurredBackground(blurIntensity = blurIntensity) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = ExlAdminCrimson)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Админ-панель", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (!isAdminOrDev) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp)
                ) {
                    FrostedGlassSurface(shape = RoundedCornerShape(24.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Доступ ограничен",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Админ-панель доступна только подтверждённым администраторам и аккаунту разработчика.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val filteredUsers = remember(allUsers, userSearch) {
                    if (userSearch.isBlank()) allUsers
                    else allUsers.filter {
                        it.displayName.contains(userSearch, ignoreCase = true) ||
                            it.username.contains(userSearch, ignoreCase = true)
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    item(key = "stats_card") {
                        FrostedGlassSurface(shape = RoundedCornerShape(24.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                AdminStatCell("Пользователей", allUsers.size.toString(), GoogleBrandBlue)
                                AdminStatCell("Публичных чатов", publicChats.size.toString(), GoogleBrandGreen)
                                AdminStatCell("Админов", admins.size.toString(), ExlAdminCrimson)
                            }
                        }
                    }

                    item(key = "users_search") {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            placeholder = { Text("Поиск пользователя по имени или @username") },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item(key = "users_header") {
                        Text(
                            text = "Управление пользователями и Exl premium",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    items(filteredUsers, key = { "adm_user_${it.userId}" }) { user ->
                        FrostedGlassSurface(shape = RoundedCornerShape(22.dp)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExlgramAvatar(
                                        name = user.displayName,
                                        photoUrl = user.photoUrl,
                                        size = 44.dp,
                                        online = user.online
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = user.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            UserRoleAndPremiumChip(
                                                roleBadge = user.roleBadge,
                                                premiumActive = user.premiumActive
                                            )
                                        }
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilledTonalButton(
                                        onClick = { onGrantExlPremium(user.userId, user.displayName, 250L) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+250 Exl")
                                    }
                                    OutlinedButton(
                                        onClick = { onGrantExlPremium(user.userId, user.displayName, 1000L) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+1000 Exl")
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("user" to "Юзер", "admin" to "Админ", "dev" to "Разраб").forEach { (roleKey, label) ->
                                        FilterChip(
                                            selected = user.roleBadge == roleKey,
                                            onClick = { onSetUserRole(user.userId, user.username, roleKey) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "channels_mod_header") {
                        Text(
                            text = "Модерация публичных каналов и групп",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (publicChats.isEmpty()) {
                        item(key = "no_public_chats") {
                            Text(
                                text = "Публичных каналов пока нет.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(publicChats, key = { "mod_chat_${it.id}" }) { chat ->
                            FrostedGlassSurface(shape = RoundedCornerShape(18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(chat.title, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${chat.type} • ${chat.memberCount} участн. • Бустов: ${chat.boostCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeletePublicChat(chat.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Удалить канал",
                                            tint = MaterialTheme.colorScheme.error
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

@Composable
private fun AdminStatCell(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
