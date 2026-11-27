package com.example.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object SmsNotificationHelper {

  const val CHANNEL_ID = "sms_incoming_channel"
  const val EXTRA_THREAD_ID = "extra_thread_id"
  const val EXTRA_ADDRESS = "extra_address"
  const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  const val KEY_TEXT_REPLY = "key_text_reply"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
            setShowBadge(true)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun notificationIdForAddress(address: String): Int {
    val normalized = SmsUtils.normalizeAddressKey(address)
    return (normalized.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
  }

  fun showIncomingSmsNotification(
    context: Context,
    address: String,
    displayName: String,
    body: String,
    threadId: Long,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    ensureChannel(context)
    val notifId = notificationIdForAddress(address)

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_THREAD_ID, threadId)
        putExtra(EXTRA_ADDRESS, address)
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        context,
        notifId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val replyInput =
      RemoteInput.Builder(KEY_TEXT_REPLY)
        .setLabel(context.getString(R.string.notification_reply))
        .build()

    val replyIntent =
      Intent(context, NotificationActionReceiver::class.java).apply {
        action = NotificationActionReceiver.ACTION_DIRECT_REPLY
        putExtra(EXTRA_ADDRESS, address)
        putExtra(EXTRA_THREAD_ID, threadId)
        putExtra(EXTRA_NOTIFICATION_ID, notifId)
      }
    val replyPendingIntent =
      PendingIntent.getBroadcast(
        context,
        notifId + 10_000,
        replyIntent,
        // RemoteInput requires FLAG_MUTABLE on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
          PendingIntent.FLAG_UPDATE_CURRENT
        },
      )
    val replyAction =
      NotificationCompat.Action.Builder(
          android.R.drawable.ic_menu_send,
          context.getString(R.string.notification_reply),
          replyPendingIntent,
        )
        .addRemoteInput(replyInput)
        .setAllowGeneratedReplies(true)
        .build()

    val markReadIntent =
      Intent(context, NotificationActionReceiver::class.java).apply {
        action = NotificationActionReceiver.ACTION_MARK_READ
        putExtra(EXTRA_ADDRESS, address)
        putExtra(EXTRA_THREAD_ID, threadId)
        putExtra(EXTRA_NOTIFICATION_ID, notifId)
      }
    val markReadPendingIntent =
      PendingIntent.getBroadcast(
        context,
        notifId + 20_000,
        markReadIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val markReadAction =
      NotificationCompat.Action.Builder(
          android.R.drawable.ic_menu_view,
          context.getString(R.string.notification_mark_read),
          markReadPendingIntent,
        )
        .build()

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.sym_action_chat)
        .setContentTitle(displayName)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setAutoCancel(true)
        .setContentIntent(openPendingIntent)
        .addAction(replyAction)
        .addAction(markReadAction)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(notifId, notification)
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  fun cancelForAddress(context: Context, address: String) {
    if (address.isBlank()) return
    NotificationManagerCompat.from(context).cancel(notificationIdForAddress(address))
  }
}
