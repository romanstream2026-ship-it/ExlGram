package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ChatRoom
import com.example.model.PremiumTransaction
import com.example.model.PremiumWallet
import com.example.ui.components.ExlPremiumEmblem
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.GoogleBlurredBackground
import com.example.ui.components.formatTelegramTime
import com.example.ui.theme.ExlPremiumGold
import com.example.ui.theme.ExlPremiumViolet
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExlPremiumScreen(
    wallet: PremiumWallet,
    transactions: List<PremiumTransaction>,
    publicChats: List<ChatRoom>,
    blurIntensity: String,
    onBack: () -> Unit,
    onUnlockVault: (pin: String, onError: (String) -> Unit) -> Unit,
    onLockVault: () -> Unit,
    onActivatePremium: (badgeKey: String) -> Unit,
    onUnlockPerk: (perkKey: String, perkTitle: String, cost: Long) -> Unit,
    onBoostChannel: (ChatRoom) -> Unit
) {
    BackHandler(onBack = onBack)

    GoogleBlurredBackground(blurIntensity = blurIntensity) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExlPremiumEmblem(size = 24.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Exl premium", fontWeight = FontWeight.Bold)
                        }
                    },
                    actions = {
                        if (wallet.vaultUnlocked) {
                            IconButton(
                                onClick = onLockVault,
                                modifier = Modifier.testTag("lock_premium_vault_button")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = "Заблокировать доступ")
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (!wallet.vaultUnlocked) {
                PremiumPinGate(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    onUnlock = onUnlockVault
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Wallet Balance Card
                    item(key = "wallet_hero") {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                GoogleBrandBlue.copy(alpha = 0.88f),
                                                ExlPremiumViolet.copy(alpha = 0.84f),
                                                GoogleBrandRed.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                                    .padding(22.dp)
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        ExlPremiumEmblem(size = 38.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Сейф открыт",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White.copy(alpha = 0.86f)
                                            )
                                            Text(
                                                text = "${wallet.exlBalance} Exl premium",
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    val isSubscribed = wallet.activePlan == "exl_premium"
                                    if (isSubscribed) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.22f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Подписка Exl premium активна",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { onActivatePremium("sparkle") },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = GoogleBrandBlue
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("activate_exl_premium_button")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Активировать Exl premium за 100",
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Premium Privileges (No Telegram branding/logos)
                    item(key = "perks_title") {
                        Text(
                            text = "Привилегии Exl premium",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item(key = "perk_reactions") {
                        PremiumPerkCard(
                            icon = Icons.Outlined.EmojiEmotions,
                            title = "Расширенные реакции (⚡ 💎 🚀 👑 ✨)",
                            subtitle = "Дополнительный набор реакций в любом чате и канале",
                            cost = 40L,
                            unlocked = "reactions_plus" in wallet.unlockedPerks || wallet.activePlan == "exl_premium",
                            onUnlock = { onUnlockPerk("reactions_plus", "Расширенные реакции", 40L) }
                        )
                    }

                    item(key = "perk_aurora") {
                        PremiumPerkCard(
                            icon = Icons.Outlined.BlurOn,
                            title = "Размытые фоны Google Aurora",
                            subtitle = "Ультра-плавное размытие палитры Google в чатах",
                            cost = 30L,
                            unlocked = "aurora_wallpapers" in wallet.unlockedPerks || wallet.activePlan == "exl_premium",
                            onUnlock = { onUnlockPerk("aurora_wallpapers", "Размытие Google Aurora", 30L) }
                        )
                    }

                    item(key = "perk_limits") {
                        PremiumPerkCard(
                            icon = Icons.Outlined.FolderSpecial,
                            title = "Супер-лимиты папок и чатов",
                            subtitle = "Приоритетный значок EXL+ рядом с именем и максимум папок",
                            cost = 30L,
                            unlocked = "super_limits" in wallet.unlockedPerks || wallet.activePlan == "exl_premium",
                            onUnlock = { onUnlockPerk("super_limits", "Супер-лимиты", 30L) }
                        )
                    }

                    if (publicChats.isNotEmpty()) {
                        item(key = "boost_header") {
                            Text(
                                text = "Буст публичных каналов (25 Exl premium)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(publicChats.take(5), key = { "boost_${it.id}" }) { chat ->
                            FrostedGlassSurface(shape = RoundedCornerShape(20.dp)) {
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    leadingContent = {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = ExlPremiumGold
                                        )
                                    },
                                    headlineContent = { Text(chat.title, fontWeight = FontWeight.SemiBold) },
                                    supportingContent = { Text("Бустов: ${chat.boostCount} • Участников: ${chat.memberCount}") },
                                    trailingContent = {
                                        FilledTonalButton(onClick = { onBoostChannel(chat) }) {
                                            Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Буст")
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (transactions.isNotEmpty()) {
                        item(key = "tx_header") {
                            Text(
                                text = "История Exl premium",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(transactions.take(15), key = { it.id }) { tx ->
                            FrostedGlassSurface(shape = RoundedCornerShape(16.dp)) {
                                ListItem(
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    headlineContent = { Text(tx.description) },
                                    supportingContent = { Text(formatTelegramTime(tx.createdAt)) },
                                    trailingContent = {
                                        val positive = tx.amount >= 0
                                        Text(
                                            text = if (positive) "+${tx.amount} Exl" else "${tx.amount} Exl",
                                            fontWeight = FontWeight.Bold,
                                            color = if (positive) GoogleBrandGreen else GoogleBrandRed
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumPinGate(
    modifier: Modifier = Modifier,
    onUnlock: (pin: String, onError: (String) -> Unit) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val pinColors = remember {
        listOf(GoogleBrandBlue, GoogleBrandRed, GoogleBrandYellow, GoogleBrandGreen)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(horizontal = 24.dp)
    ) {
        FrostedGlassSurface(
            shape = RoundedCornerShape(30.dp),
            alpha = 0.86f,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                ExlPremiumEmblem(size = 54.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Доступ к Exl premium закрыт",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Введите 7-значный пароль доступа, чтобы открыть кошелёк валюты Exl premium и привилегии.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))

                // 7-dot PIN indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(7) { index ->
                        val filled = index < pinInput.length
                        val dotColor = pinColors[index % pinColors.size]
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) dotColor else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (filled) dotColor else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                AnimatedVisibility(visible = !pinError.isNullOrBlank()) {
                    Text(
                        text = pinError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            pinError = null
                                            when (key) {
                                                "C" -> pinInput = ""
                                                "⌫" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                else -> {
                                                    if (pinInput.length < 7) {
                                                        val next = pinInput + key
                                                        pinInput = next
                                                        if (next.length == 7) {
                                                            onUnlock(next) { err ->
                                                                pinError = err
                                                                pinInput = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "⌫") {
                                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Стереть")
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        onUnlock(pinInput) { err ->
                            pinError = err
                            pinInput = ""
                        }
                    },
                    enabled = pinInput.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.LockOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Открыть Exl premium")
                }
            }
        }
    }
}

@Composable
private fun PremiumPerkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    cost: Long,
    unlocked: Boolean,
    onUnlock: () -> Unit
) {
    FrostedGlassSurface(shape = RoundedCornerShape(22.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (unlocked) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Активно",
                    tint = GoogleBrandGreen
                )
            } else {
                FilledTonalButton(onClick = onUnlock) {
                    Text("$cost Exl")
                }
            }
        }
    }
}
