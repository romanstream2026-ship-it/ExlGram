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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DevLogEntry
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.GoogleBlurredBackground
import com.example.ui.theme.ExlDevTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperPanelScreen(
    isAdminOrDev: Boolean,
    uid: String,
    email: String?,
    emailVerified: Boolean,
    authProvider: String,
    chatsCount: Int,
    publicChatsCount: Int,
    contactsCount: Int,
    foldersCount: Int,
    blurLevel: String,
    devOverlayEnabled: Boolean,
    devLogs: List<DevLogEntry>,
    onBack: () -> Unit,
    onChangeBlurLevel: (String) -> Unit,
    onToggleDevOverlay: (Boolean) -> Unit,
    onSyncFounderAccount: () -> Unit,
    onClearLogs: () -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val dbId = context.getString(R.string.firestore_database_id)

    GoogleBlurredBackground(blurIntensity = blurLevel) {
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
                            Icon(Icons.Filled.Code, contentDescription = null, tint = ExlDevTeal)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Панель разработчика", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                item(key = "dev_diagnostics") {
                    FrostedGlassSurface(shape = RoundedCornerShape(24.dp)) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Firebase & Auth Инспектор",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ExlDevTeal
                            )
                            DevKeyValue("UID", uid)
                            DevKeyValue("Email", email ?: "—")
                            DevKeyValue("Email Verified", if (emailVerified) "true" else "false")
                            DevKeyValue("Auth Provider", authProvider)
                            DevKeyValue("Dev / Admin RBAC", if (isAdminOrDev) "GRANTED" else "STANDARD")
                            DevKeyValue("Database ID", dbId)
                            DevKeyValue("Потоки", "Чаты: $chatsCount • Паблик: $publicChatsCount • Контакты: $contactsCount • Папки: $foldersCount")

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onSyncFounderAccount, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Sync, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Синхр. права")
                                }
                                if (isAdminOrDev) {
                                    OutlinedButton(onClick = onOpenAdminPanel, modifier = Modifier.weight(1f)) {
                                        Text("Админ-панель")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "blur_controls") {
                    FrostedGlassSurface(shape = RoundedCornerShape(22.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Интенсивность размытия Google",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("soft" to "Мягкое", "medium" to "Среднее", "vivid" to "Яркое").forEach { (key, label) ->
                                    FilterChip(
                                        selected = blurLevel == key,
                                        onClick = { onChangeBlurLevel(key) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "dev_overlay_switch") {
                    FrostedGlassSurface(shape = RoundedCornerShape(22.dp)) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(Icons.Outlined.BugReport, contentDescription = null, tint = ExlDevTeal) },
                            headlineContent = { Text("Индикатор разработчика поверх UI") },
                            supportingContent = { Text("Показывать live-статус Firestore и UID вверху экрана") },
                            trailingContent = {
                                Switch(
                                    checked = devOverlayEnabled,
                                    onCheckedChange = onToggleDevOverlay
                                )
                            }
                        )
                    }
                }

                item(key = "dev_logs_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Консоль событий (${devLogs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearLogs) {
                            Icon(Icons.Outlined.CleaningServices, contentDescription = "Очистить консоль")
                        }
                    }
                }

                if (devLogs.isEmpty()) {
                    item(key = "dev_logs_empty") {
                        Text(
                            text = "Журнал событий пуст.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(devLogs) { log ->
                        FrostedGlassSurface(shape = RoundedCornerShape(14.dp), alpha = 0.72f) {
                            Text(
                                text = "[${log.time}] ${log.tag}: ${log.message}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevKeyValue(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$key: ",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )
    }
}
