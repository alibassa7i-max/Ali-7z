package com.example.data.model

enum class SmsMessageType {
  INBOX,
  SENT,
  OUTBOX,
  FAILED,
  QUEUED,
}

enum class SmsDeliveryStatus {
  NONE,
  PENDING,
  COMPLETE,
  FAILED,
}

data class SmsMessageItem(
  val id: Long,
  val threadId: Long,
  val address: String,
  val body: String,
  val timestamp: Long,
  val type: SmsMessageType,
  val isRead: Boolean,
  val deliveryStatus: SmsDeliveryStatus = SmsDeliveryStatus.NONE,
  val isLocalPending: Boolean = false,
) {
  val isOutgoing: Boolean
    get() = type != SmsMessageType.INBOX
}

data class ConversationSummary(
  val threadId: Long,
  val address: String,
  val displayName: String,
  val photoUri: String?,
  val snippet: String,
  val timestamp: Long,
  val unreadCount: Int,
  val messageCount: Int,
  val lastMessageIsOutgoing: Boolean,
)

data class ContactItem(
  val id: Long,
  val name: String,
  val phoneNumber: String,
  val photoUri: String?,
)

data class SmsSegmentInfo(
  val segmentCount: Int,
  val charactersUsedInCurrentSegment: Int,
  val charactersRemaining: Int,
)

data class AppSettings(
  val notificationsEnabled: Boolean = true,
  val deliveryReportsEnabled: Boolean = true,
)

data class ContactLookupResult(
  val displayName: String,
  val photoUri: String?,
)
