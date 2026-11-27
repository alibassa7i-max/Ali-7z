package com.example.sms

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.PhoneNumberUtils
import android.telephony.SmsMessage
import com.example.data.model.SmsSegmentInfo

data class IncomingSmsPart(
  val address: String,
  val body: String,
  val timestamp: Long,
)

object SmsUtils {

  fun isDefaultSmsApp(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
    } else {
      Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
    }
  }

  fun createChangeDefaultSmsIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      roleManager?.createRequestRoleIntent(RoleManager.ROLE_SMS)
        ?: Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
          putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
        }
    } else {
      Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
        putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
      }
    }
  }

  fun parseIncomingSmsIntent(intent: Intent?): List<IncomingSmsPart> {
    if (intent == null) return emptyList()
    val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
    if (messages.isNullOrEmpty()) return emptyList()

    // Group multipart PDUs by originating address so long SMS arrive as a single message.
    val grouped = linkedMapOf<String, StringBuilder>()
    val timestamps = mutableMapOf<String, Long>()
    val displayAddresses = mutableMapOf<String, String>()

    for (msg in messages) {
      val rawAddress = msg.displayOriginatingAddress ?: msg.originatingAddress ?: "Inconnu"
      val key = normalizeAddressKey(rawAddress)
      displayAddresses.putIfAbsent(key, rawAddress)
      val bodyChunk = msg.displayMessageBody ?: msg.messageBody ?: ""
      grouped.getOrPut(key) { StringBuilder() }.append(bodyChunk)
      val msgTime = msg.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
      timestamps[key] = maxOf(timestamps[key] ?: 0L, msgTime)
    }

    return grouped.entries.map { (key, builder) ->
      IncomingSmsPart(
        address = displayAddresses[key] ?: key,
        body = builder.toString(),
        timestamp = timestamps[key] ?: System.currentTimeMillis(),
      )
    }
  }

  fun normalizeAddressKey(address: String): String {
    val trimmed = address.trim()
    if (trimmed.isEmpty()) return ""
    val hasLetter = trimmed.any { it.isLetter() }
    if (hasLetter) return trimmed.lowercase()
    val digitsOnly = buildString {
      trimmed.forEachIndexed { index, ch ->
        if (ch.isDigit() || (index == 0 && ch == '+')) append(ch)
      }
    }
    return digitsOnly.ifEmpty { trimmed }
  }

  fun addressesMatch(a: String, b: String): Boolean {
    if (a.isBlank() || b.isBlank()) return false
    val keyA = normalizeAddressKey(a)
    val keyB = normalizeAddressKey(b)
    if (keyA == keyB) return true
    if (keyA.any { it.isLetter() } || keyB.any { it.isLetter() }) return false
    if (PhoneNumberUtils.compare(keyA, keyB)) return true
    // Also match last 9 digits for local vs international variants if both are >= 9 digits
    val digitsA = keyA.filter { it.isDigit() }
    val digitsB = keyB.filter { it.isDigit() }
    return digitsA.length >= 9 && digitsB.length >= 9 &&
      digitsA.takeLast(9) == digitsB.takeLast(9)
  }

  fun extractAddressFromSmsUri(uriString: String?): String? {
    if (uriString.isNullOrBlank()) return null
    val withoutScheme =
      uriString
        .removePrefix("smsto:")
        .removePrefix("sms:")
        .removePrefix("mmsto:")
        .removePrefix("mms:")
    val addressPart = withoutScheme.substringBefore("?").trim()
    return addressPart.takeIf { it.isNotEmpty() }
  }

  fun calculateSmsSegmentInfo(text: String): SmsSegmentInfo {
    if (text.isEmpty()) {
      return SmsSegmentInfo(segmentCount = 1, charactersUsedInCurrentSegment = 0, charactersRemaining = 160)
    }
    val params = SmsMessage.calculateLength(text, false)
    return SmsSegmentInfo(
      segmentCount = params[0].coerceAtLeast(1),
      charactersUsedInCurrentSegment = params[1],
      charactersRemaining = params[2],
    )
  }

  fun initialsFor(displayName: String): String {
    val cleaned = displayName.trim()
    if (cleaned.isEmpty()) return "?"
    val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
    val letters =
      if (parts.size >= 2) {
        "${parts.first().first()}${parts.last().first()}"
      } else {
        cleaned.filter { it.isLetterOrDigit() }.take(2)
      }
    return letters.uppercase().ifEmpty { "#" }
  }
}
