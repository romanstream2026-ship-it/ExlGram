package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatFolder
import com.example.model.PremiumWallet
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.ui.components.ExlPremiumEmblem
import com.example.ui.components.ExlgramAvatar
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.UserRoleAndPremiumChip
import com.example.ui.components.compressAvatarUriToBase64
import com.example.ui.theme.ExlAdminCrimson
import com.example.ui.theme.ExlDevTeal
import com.example.ui.theme.ExlPremiumViolet
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import kotlinx.coroutines.launch

private val EMOJI_STATUS_PRESETS = listOf("🚀", "💎", "🔥", "⚡", "🎧", "😎", "✨", "💼", "☕")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    myProfileState: UiState<UserProfile?>,
    settings: UserSettings,
    wallet: PremiumWallet,
    isAdminOrDev: Boolean,
    foldersState: UiState<List<ChatFolder>>,
    onOpenSavedMessages: () -> Unit,
    onOpenExlPremium: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenDeveloperPanel: () -> Unit,
    onUpdateProfile: (displayName: String, username: String, bio: String, discoverable: Boolean) -> Unit,
    onUpdateAvatar: (String?) -> Unit,
    onUpdateEmojiStatus: (String?) -> Unit,
    onUpdateSettings: (
        themeMode: String,
        dynamicColor: Boolean,
        compactBubbles: Boolean,
        compactMode: Boolean,
        motionEffects: Boolean,
        chatWallpaper: String,
        blurLevel: String,
        showLastSeen: Boolean
    ) -> Unit,
    onCreateFolderClick: () -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = (myProfileState as? UiState.Success)?.data
    val folders = (foldersState as? UiState.Success)?.data.orEmpty()
    var showEditProfile by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = compressAvatarUriToBase64(context, uri)
                if (base64 != null) {
                    onUpdateAvatar(base64)
                } else {
                    Toast.makeText(context, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ),
                title = {
                    Text(
                        text = "Настройки",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(bottom = 88.dp, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Profile Card with tap-to-change Avatar & Emoji Status
            item(key = "profile_card") {
                FrostedGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.BottomEnd,
                                modifier = Modifier.clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                ExlgramAvatar(
                                    name = profile?.displayName ?: "Exlgram",
                                    photoUrl = profile?.photoUrl,
                                    avatarBase64 = profile?.avatarBase64,
                                    emojiStatus = profile?.emojiStatus,
                                    size = 58.dp,
                                    online = true
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "Сменить фото",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName ?: "Загрузка...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                UserRoleAndPremiumChip(
                                    roleBadge = profile?.roleBadge,
                                    premiumActive = profile?.premiumActive == true
                                )
                                Text(
                                    text = "@${profile?.username ?: "..."}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (!profile?.bio.isNullOrBlank()) {
                                    Text(
                                        text = profile.bio.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!settings.email.isNullOrBlank()) {
                                    Text(
                                        text = settings.email,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditProfile = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Редактировать профиль")
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        // Quick Emoji Status Row
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                Surface(
                                    shape = CircleShape,
                                    color = if (profile?.emojiStatus.isNullOrBlank()) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    onClick = { onUpdateEmojiStatus("") }
                                ) {
                                    Text(
                                        text = "Без",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            items(EMOJI_STATUS_PRESETS) { emoji ->
                                val selected = profile?.emojiStatus == emoji
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    onClick = { onUpdateEmojiStatus(emoji) }
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Exl Premium Entry Card
            item(key = "exl_premium_card") {
                FrostedGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clickable(onClick = onOpenExlPremium)
                        .testTag("settings_exl_premium_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        GoogleBrandBlue.copy(alpha = 0.14f),
                                        ExlPremiumViolet.copy(alpha = 0.12f),
                                        GoogleBrandGreen.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        ExlPremiumEmblem(size = 28.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exl premium",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (wallet.vaultUnlocked) {
                                    "Баланс: ${wallet.exlBalance} Exl • ${if (wallet.activePlan == "exl_premium") "Активно" else "Сейф открыт"}"
                                } else {
                                    "Доступ по паролю • Нажмите для входа"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (wallet.vaultUnlocked) Icons.Filled.ChevronRight else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (isAdminOrDev) {
                item(key = "admin_dev_section") {
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Column {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text("Админ-панель", fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text("Пользователи, начисление Exl premium, модерация") },
                                leadingContent = { Icon(Icons.Filled.Shield, contentDescription = null, tint = ExlAdminCrimson) },
                                trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                                modifier = Modifier
                                    .clickable(onClick = onOpenAdminPanel)
                                    .testTag("open_admin_panel_item")
                            )
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text("Панель разработчика", fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text("Инспектор Firestore, кэш, консоль событий") },
                                leadingContent = { Icon(Icons.Filled.Code, contentDescription = null, tint = ExlDevTeal) },
                                trailingContent = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                                modifier = Modifier
                                    .clickable(onClick = onOpenDeveloperPanel)
                                    .testTag("open_dev_panel_item")
                            )
                        }
                    }
                }
            }

            item(key = "saved_messages_item") {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Избранное (Saved Messages)") },
                    supportingContent = { Text("Облачные заметки и пересланное") },
                    leadingContent = {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.clickable(onClick = onOpenSavedMessages)
                )
            }

            // Appearance & Optimization Section
            item(key = "appearance_header") {
                Text(
                    text = "Стиль Google Blur и оптимизация",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            item(key = "theme_and_blur") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "Система", "light" to "Светлая", "dark" to "Тёмная").forEach { (key, label) ->
                            FilterChip(
                                selected = settings.themeMode == key,
                                onClick = {
                                    onUpdateSettings(
                                        key,
                                        settings.dynamicColor,
                                        settings.compactBubbles,
                                        settings.compactMode,
                                        settings.motionEffects,
                                        settings.chatWallpaper,
                                        settings.blurLevel,
                                        settings.showLastSeen
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("soft" to "Мягкое", "medium" to "Среднее", "vivid" to "Насыщенное").forEach { (key, label) ->
                            FilterChip(
                                selected = settings.blurLevel == key,
                                onClick = {
                                    onUpdateSettings(
                                        settings.themeMode,
                                        settings.dynamicColor,
                                        settings.compactBubbles,
                                        settings.compactMode,
                                        settings.motionEffects,
                                        settings.chatWallpaper,
                                        key,
                                        settings.showLastSeen
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item(key = "compact_mode_toggle") {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Ультра-компактный интерфейс") },
                    supportingContent = { Text("Плотные списки, мини-заголовки и максимум сообщений на экране") },
                    leadingContent = { Icon(Icons.Outlined.Compress, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = settings.compactMode,
                            onCheckedChange = {
                                onUpdateSettings(
                                    settings.themeMode,
                                    settings.dynamicColor,
                                    it,
                                    it,
                                    settings.motionEffects,
                                    settings.chatWallpaper,
                                    settings.blurLevel,
                                    settings.showLastSeen
                                )
                            }
                        )
                    }
                )
            }

            item(key = "motion_effects_toggle") {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Живое движение фона Aurora") },
                    supportingContent = { Text("Отключено по умолчанию для максимальных 120 FPS и экономии заряда") },
                    leadingContent = { Icon(Icons.Outlined.AutoAwesomeMotion, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = settings.motionEffects,
                            onCheckedChange = {
                                onUpdateSettings(
                                    settings.themeMode,
                                    settings.dynamicColor,
                                    settings.compactBubbles,
                                    settings.compactMode,
                                    it,
                                    settings.chatWallpaper,
                                    settings.blurLevel,
                                    settings.showLastSeen
                                )
                            }
                        )
                    }
                )
            }

            item(key = "dynamic_color_toggle") {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Динамические цвета Material You") },
                    leadingContent = { Icon(Icons.Outlined.ColorLens, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = settings.dynamicColor,
                            onCheckedChange = {
                                onUpdateSettings(
                                    settings.themeMode,
                                    it,
                                    settings.compactBubbles,
                                    settings.compactMode,
                                    settings.motionEffects,
                                    settings.chatWallpaper,
                                    settings.blurLevel,
                                    settings.showLastSeen
                                )
                            }
                        )
                    }
                )
            }

            item(key = "wallpaper_selector") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Фон чатов", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "google_aurora" to "Google Blur",
                            "google_blue" to "Blue",
                            "emerald" to "Green",
                            "warm" to "Gold"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = settings.chatWallpaper == key,
                                onClick = {
                                    onUpdateSettings(
                                        settings.themeMode,
                                        settings.dynamicColor,
                                        settings.compactBubbles,
                                        settings.compactMode,
                                        settings.motionEffects,
                                        key,
                                        settings.blurLevel,
                                        settings.showLastSeen
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Folders Management
            item(key = "folders_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Папки чатов",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCreateFolderClick) {
                        Text("+ Добавить папку")
                    }
                }
            }

            if (folders.isNotEmpty()) {
                items(folders, key = { "folder_${it.id}" }) { folder ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(folder.title) },
                        supportingContent = { Text(folder.includedTypes.joinToString(", ")) },
                        leadingContent = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                        trailingContent = {
                            IconButton(onClick = { onDeleteFolder(folder.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить папку")
                            }
                        }
                    )
                }
            }

            // Privacy
            item(key = "last_seen_toggle") {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Показывать время захода") },
                    leadingContent = { Icon(Icons.Outlined.Visibility, contentDescription = null) },
                    trailingContent = {
                        Switch(
                            checked = settings.showLastSeen,
                            onCheckedChange = {
                                onUpdateSettings(
                                    settings.themeMode,
                                    settings.dynamicColor,
                                    settings.compactBubbles,
                                    settings.compactMode,
                                    settings.motionEffects,
                                    settings.chatWallpaper,
                                    settings.blurLevel,
                                    it
                                )
                            }
                        )
                    }
                )
            }

            item(key = "sign_out_btn") {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Button(
                        onClick = onSignOutClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Выйти из аккаунта")
                    }
                }
            }
        }
    }

    if (showEditProfile && profile != null) {
        var nameInput by remember { mutableStateOf(profile.displayName) }
        var usernameInput by remember { mutableStateOf(profile.username) }
        var bioInput by remember { mutableStateOf(profile.bio ?: "") }
        var discoverable by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Редактировать профиль") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(80) },
                        label = { Text("Имя") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it.lowercase().filter { ch -> ch in 'a'..'z' || ch in '0'..'9' || ch == '_' }.take(32) },
                        label = { Text("Username (@)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it.take(200) },
                        label = { Text("О себе") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Показывать в поиске Exlgram", modifier = Modifier.weight(1f))
                        Switch(checked = discoverable, onCheckedChange = { discoverable = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, usernameInput, bioInput, discoverable)
                        showEditProfile = false
                    },
                    enabled = nameInput.trim().isNotEmpty() && usernameInput.length >= 3
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Отмена") }
            }
        )
    }
}
