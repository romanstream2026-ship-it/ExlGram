package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String? = null,
    val photoUrl: String? = null,
    val avatarBase64: String? = null,
    val emojiStatus: String? = null,
    val online: Boolean = false,
    val premiumActive: Boolean = false,
    val premiumBadge: String? = null,
    val roleBadge: String = "user", // "user", "admin", "dev"
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePhoto(): String? = avatarBase64?.takeIf { it.isNotBlank() } ?: photoUrl
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val themeMode: String = "system",
    val dynamicColor: Boolean = false,
    val compactBubbles: Boolean = true,
    val compactMode: Boolean = true,
    val motionEffects: Boolean = false,
    val chatWallpaper: String = "google_aurora",
    val blurLevel: String = "medium", // "soft", "medium", "vivid"
    val showLastSeen: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exlBalance: Long = 0L,
    val vaultUnlocked: Boolean = false,
    val activePlan: String = "free", // "free", "exl_premium"
    val activeBadge: String = "sparkle",
    val unlockedPerks: List<String> = emptyList(),
    val lastClaimedGiftId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "bonus", // "bonus", "unlock", "perk", "boost", "gift_sent", "gift_received", "admin_grant"
    val amount: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "admin", // "admin", "dev"
    val email: String? = null,
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicHandle(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String? = null,
    val photoUrl: String? = null,
    val avatarBase64: String? = null,
    val emojiStatus: String? = null,
    val discoverable: Boolean = true,
    val premiumActive: Boolean = false,
    val roleBadge: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePhoto(): String? = avatarBase64?.takeIf { it.isNotBlank() } ?: photoUrl
}

@Keep
@IgnoreExtraProperties
data class Contact(
    @DocumentId val id: String = "",
    val contactUid: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val iconKey: String = "folder",
    val includedTypes: List<String> = emptyList(),
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatPref(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val archived: Boolean = false,
    val lastReadAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val type: String = "direct", // "saved", "direct", "group", "channel"
    val visibility: String = "private", // "private", "public"
    val title: String = "",
    val description: String? = null,
    val photoUrl: String? = null,
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberPhotos: Map<String, String> = emptyMap(),
    val memberCount: Long = 1L,
    val boostCount: Long = 0L,
    val lastMessageText: String? = null,
    val lastMessageSenderId: String? = null,
    val lastMessageSenderName: String? = null,
    val lastMessageAt: Timestamp? = null,
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val pinnedMessageSender: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitleFor(currentUid: String): String {
        if (type == "saved") return "Избранное"
        if (type == "direct") {
            val otherUid = memberUids.firstOrNull { it != currentUid }
            if (otherUid != null) {
                val otherName = memberNames[otherUid]
                if (!otherName.isNullOrBlank()) return otherName
            }
        }
        return title.ifBlank { "Чат" }
    }

    fun displayPhotoFor(currentUid: String): String? {
        if (type == "direct") {
            val otherUid = memberUids.firstOrNull { it != currentUid }
            if (otherUid != null) {
                return memberPhotos[otherUid]
            }
        }
        return photoUrl
    }

    fun otherMemberUid(currentUid: String): String? {
        return if (type == "direct") memberUids.firstOrNull { it != currentUid } else null
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderPhotoUrl: String? = null,
    val visibility: String = "private",
    val memberUids: List<String> = emptyList(),
    val messageType: String = "text", // "text", "image", "poll", "gift"
    val text: String = "",
    val imageBase64: String? = null,
    val giftId: String? = null,
    val giftAmount: Long? = null,
    val silent: Boolean = false,
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToText: String? = null,
    val forwardedFromName: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, List<String>> = emptyMap(),
    val reactions: Map<String, List<String>> = emptyMap(),
    val readByUids: List<String> = emptyList(),
    val edited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatar: String? = null,
    val caption: String = "",
    val imageBase64: String? = null,
    val accentColor: String = "blue", // "blue", "red", "yellow", "green", "violet"
    val viewedByUids: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExlGift(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val recipientUid: String = "",
    val memberUids: List<String> = emptyList(),
    val amount: Long = 0L,
    val note: String? = null,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val claimedAt: Timestamp? = null
)

data class ChatListItem(
    val chat: ChatRoom,
    val pref: ChatPref?,
    val isUnread: Boolean
)

data class DevLogEntry(
    val time: String,
    val tag: String,
    val message: String
)
