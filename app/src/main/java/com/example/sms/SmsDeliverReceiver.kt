package com.example.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SmsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsDeliverReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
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

          val values =
            ContentValues().apply {
              put(Telephony.Sms.ADDRESS, part.address)
              put(Telephony.Sms.BODY, part.body)
              put(Telephony.Sms.DATE, part.timestamp)
              put(Telephony.Sms.DATE_SENT, part.timestamp)
              put(Telephony.Sms.READ, if (isOpen) 1 else 0)
              put(Telephony.Sms.SEEN, if (isOpen) 1 else 0)
              if (threadId > 0L) {
                put(Telephony.Sms.THREAD_ID, threadId)
              }
            }

          try {
            context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
          } catch (_: Exception) {
          }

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
      } finally {
        pendingResult.finish()
      }
    }
  }
}
