package com.example.sms

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val address = intent.getStringExtra(SmsNotificationHelper.EXTRA_ADDRESS).orEmpty()
    val threadId = intent.getLongExtra(SmsNotificationHelper.EXTRA_THREAD_ID, 0L)
    val notifId = intent.getIntExtra(SmsNotificationHelper.EXTRA_NOTIFICATION_ID, 0)

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (action) {
          ACTION_DIRECT_REPLY -> {
            val replyText =
              RemoteInput.getResultsFromIntent(intent)
                ?.getCharSequence(SmsNotificationHelper.KEY_TEXT_REPLY)
                ?.toString()
                ?.trim()
            if (!replyText.isNullOrEmpty() && address.isNotEmpty()) {
              val settings = SettingsRepository(context).getCurrentSettings()
              SmsSender.sendSms(context, address, replyText, settings.deliveryReportsEnabled)
              markReadIfDefault(context, threadId)
            }
            if (notifId != 0) NotificationManagerCompat.from(context).cancel(notifId)
          }

          ACTION_MARK_READ -> {
            markReadIfDefault(context, threadId)
            if (notifId != 0) NotificationManagerCompat.from(context).cancel(notifId)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun markReadIfDefault(context: Context, threadId: Long) {
    if (!SmsUtils.isDefaultSmsApp(context) || threadId <= 0L) return
    try {
      val values = ContentValues().apply {
        put(Telephony.Sms.READ, 1)
        put(Telephony.Sms.SEEN, 1)
      }
      context.contentResolver.update(
        Telephony.Sms.CONTENT_URI,
        values,
        "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
        arrayOf(threadId.toString()),
      )
      SmsEventBus.emitProviderChanged()
    } catch (_: Exception) {
    }
  }

  companion object {
    const val ACTION_DIRECT_REPLY = "com.aistudio.echosms.ACTION_DIRECT_REPLY"
    const val ACTION_MARK_READ = "com.aistudio.echosms.ACTION_MARK_READ"
  }
}
