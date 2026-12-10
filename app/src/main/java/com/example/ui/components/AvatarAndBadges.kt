package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.OnlineGreen
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val WHITESPACE_REGEX = Regex("\\s+")

private val FMT_HH_MM = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", Locale.getDefault()) }
private val FMT_DAY_WEEK = ThreadLocal.withInitial { SimpleDateFormat("EEE", Locale("ru")) }
private val FMT_DD_MM = ThreadLocal.withInitial { SimpleDateFormat("dd.MM", Locale.getDefault()) }
private val FMT_D_MMMM = ThreadLocal.withInitial { SimpleDateFormat("d MMMM", Locale("ru")) }
private val FMT_DAY_KEY = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

@Composable
fun ExlgramAvatar(
    name: String,
    photoUrl: String? = null,
    avatarBase64: String? = null,
    emojiStatus: String? = null,
    chatType: String = "direct",
    size: Dp = 46.dp,
    online: Boolean = false,
    modifier: Modifier = Modifier
) {
    val avatarColor = remember(name) {
        val idx = abs(name.hashCode()) % AvatarPalette.size
        AvatarPalette[idx]
    }
    val initials = remember(name) {
        val parts = name.trim().split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "EX"
        }
    }
    val inlineImageSource = avatarBase64?.takeIf { it.isNotBlank() }
        ?: photoUrl?.takeIf { it.startsWith("data:image") }
    val decodedBitmap = remember(inlineImageSource) {
        inlineImageSource?.let { decodeBase64ImageBitmap(it) }
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    when (chatType) {
                        "saved" -> MaterialTheme.colorScheme.primaryContainer
                        "channel" -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> avatarColor.copy(alpha = 0.18f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                chatType == "saved" -> {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "Избранное",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(size * 0.48f)
                    )
                }
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                !photoUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                chatType == "channel" -> {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = name,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(size * 0.5f)
                    )
                }
                chatType == "group" -> {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = name,
                        tint = avatarColor,
                        modifier = Modifier.size(size * 0.5f)
                    )
                }
                else -> {
                    Text(
                        text = initials,
                        color = avatarColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (size.value * 0.36f).sp
                    )
                }
            }
        }

        if (!emojiStatus.isNullOrBlank() && size >= 36.dp) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
            ) {
                Text(
                    text = emojiStatus,
                    fontSize = (size.value * 0.25f).coerceIn(10f, 15f).sp,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                )
            }
        }

        if (online && chatType == "direct") {
            Box(
                modifier = Modifier
                    .size((size.value * 0.26f).coerceAtLeast(10f).dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = (-1).dp, y = (-1).dp)
                    .clip(CircleShape)
                    .background(OnlineGreen)
                    .border(1.8.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

fun formatTelegramTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val date = timestamp.toDate()
    val now = Calendar.getInstance()
    val msgCal = Calendar.getInstance().apply { time = date }
    return when {
        now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> {
            FMT_HH_MM.get()?.format(date) ?: ""
        }
        now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            now.get(Calendar.WEEK_OF_YEAR) == msgCal.get(Calendar.WEEK_OF_YEAR) -> {
            FMT_DAY_WEEK.get()?.format(date) ?: ""
        }
        else -> {
            FMT_DD_MM.get()?.format(date) ?: ""
        }
    }
}

fun formatClockOnly(timestamp: Timestamp?): String {
    if (timestamp == null) return "••:••"
    return FMT_HH_MM.get()?.format(timestamp.toDate()) ?: "••:••"
}

fun formatDayHeader(timestamp: Timestamp?): String {
    if (timestamp == null) return "Сегодня"
    val date = timestamp.toDate()
    val now = Calendar.getInstance()
    val msgCal = Calendar.getInstance().apply { time = date }
    return when {
        now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> "Сегодня"
        now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - msgCal.get(Calendar.DAY_OF_YEAR) == 1 -> "Вчера"
        else -> FMT_D_MMMM.get()?.format(date) ?: "Сегодня"
    }
}

fun messageDayKey(timestamp: Timestamp?): String {
    if (timestamp == null) return "today"
    return FMT_DAY_KEY.get()?.format(timestamp.toDate()) ?: "today"
}
