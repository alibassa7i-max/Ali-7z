package com.example.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.model.SmsMessageItem
import com.example.data.model.SmsMessageType
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SmsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SmsReceivedReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
    // When we are the Default SMS App, SmsDeliverReceiver handles insertion & notification.
    if (SmsUtils.isDefaultSmsApp(context)) return

    val parts = SmsUtils.parseIncomingSmsIntent(intent)
    if (parts.isEmpty()) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val settings = SettingsRepository(context).getCurrentSettings()
        val hasContactsPerm =
          ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

        for (part in parts) {
          val threadId =
            try {
              Telephony.Threads.getOrCreateThreadId(context, part.address)
            } catch (_: Exception) {
              0L
            }
          val isOpen = SmsEventBus.isThreadActive(threadId, part.address)

          // Buffer transiently so the UI displays the SMS immediately even before the system
          // default app finishes writing it to content://sms.
          SmsEventBus.addTransientMessage(
            SmsMessageItem(
              id = SmsEventBus.nextLocalTempId(),
              threadId = threadId,
              address = part.address,
              body = part.body,
              timestamp = part.timestamp,
              type = SmsMessageType.INBOX,
              isRead = isOpen,
              isLocalPending = true,
            )
          )
          SmsEventBus.emitIncoming(part.address, part.body, part.timestamp)

          if (settings.notificationsEnabled && !isOpen) {
            val contact =
              SmsRepository.resolveContactFromSystem(
                context.contentResolver,
                part.address,
                hasContactsPerm,
              )
            SmsNotificationHelper.showIncomingSmsNotification(
              context = context,
              address = part.address,
              displayName = contact.displayName,
              body = part.body,
              threadId = threadId,
            )
          }
        }

        // Trigger delayed refresh so once the system SMS provider writes the row,
        // the transient item is replaced cleanly by the canonical provider ID.
        delay(800)
        SmsEventBus.emitProviderChanged()
      } finally {
        pendingResult.finish()
      }
    }
  }
}
