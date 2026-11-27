package com.example.sms

import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsMessageItem
import com.example.data.model.SmsMessageType
import java.util.concurrent.atomic.AtomicInteger

object SmsSender {

  private val requestCodeCounter = AtomicInteger(5000)

  @Suppress("DEPRECATION")
  private fun obtainSmsManager(context: Context): SmsManager {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
    } else {
      SmsManager.getDefault()
    }
  }

  fun sendSms(
    context: Context,
    address: String,
    body: String,
    requestDeliveryReport: Boolean,
  ): Result<SmsMessageItem> {
    val cleanAddress = address.trim()
    val cleanBody = body.trim()
    if (cleanAddress.isEmpty() || cleanBody.isEmpty()) {
      return Result.failure(IllegalArgumentException("Adresse ou message vide"))
    }

    val now = System.currentTimeMillis()
    val localTempId = SmsEventBus.nextLocalTempId()
    val isDefault = SmsUtils.isDefaultSmsApp(context)

    // Insert into system Outbox if we are the Default SMS App so status updates persist cleanly
    var insertedUriString: String? = null
    var insertedId: Long = localTempId
    var insertedThreadId: Long = 0L

    if (isDefault) {
      try {
        val values =
          ContentValues().apply {
            put(Telephony.Sms.ADDRESS, cleanAddress)
            put(Telephony.Sms.BODY, cleanBody)
            put(Telephony.Sms.DATE, now)
            put(Telephony.Sms.DATE_SENT, now)
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
            put(
              Telephony.Sms.STATUS,
              if (requestDeliveryReport) Telephony.Sms.STATUS_PENDING else Telephony.Sms.STATUS_NONE,
            )
          }
        val insertedUri = context.contentResolver.insert(Telephony.Sms.Outbox.CONTENT_URI, values)
        insertedUriString = insertedUri?.toString()
        insertedId = insertedUri?.lastPathSegment?.toLongOrNull() ?: localTempId
        insertedThreadId =
          try {
            Telephony.Threads.getOrCreateThreadId(context, cleanAddress)
          } catch (_: Exception) {
            0L
          }
      } catch (_: Exception) {
        // Fallback to transient message tracking if provider write fails
      }
    }

    val optimisticItem =
      SmsMessageItem(
        id = insertedId,
        threadId = insertedThreadId,
        address = cleanAddress,
        body = cleanBody,
        timestamp = now,
        type = SmsMessageType.OUTBOX,
        isRead = true,
        deliveryStatus =
          if (requestDeliveryReport) SmsDeliveryStatus.PENDING else SmsDeliveryStatus.NONE,
        isLocalPending = !isDefault || insertedUriString == null,
      )

    if (!isDefault || insertedUriString == null) {
      SmsEventBus.addTransientMessage(optimisticItem)
    }

    return try {
      val smsManager = obtainSmsManager(context)
      val parts = smsManager.divideMessage(cleanBody)
      val reqCode = requestCodeCounter.incrementAndGet()

      val sentIntent =
        Intent(context, SmsStatusReceiver::class.java).apply {
          action = SmsStatusReceiver.ACTION_SMS_SENT
          putExtra(SmsStatusReceiver.EXTRA_MESSAGE_URI, insertedUriString)
          putExtra(SmsStatusReceiver.EXTRA_LOCAL_ID, insertedId)
        }
      val sentPendingIntent =
        PendingIntent.getBroadcast(
          context,
          reqCode,
          sentIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val deliveredPendingIntent =
        if (requestDeliveryReport) {
          val deliveredIntent =
            Intent(context, SmsStatusReceiver::class.java).apply {
              action = SmsStatusReceiver.ACTION_SMS_DELIVERED
              putExtra(SmsStatusReceiver.EXTRA_MESSAGE_URI, insertedUriString)
              putExtra(SmsStatusReceiver.EXTRA_LOCAL_ID, insertedId)
            }
          PendingIntent.getBroadcast(
            context,
            reqCode + 100_000,
            deliveredIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        } else {
          null
        }

      if (parts.size <= 1) {
        smsManager.sendTextMessage(
          cleanAddress,
          null,
          cleanBody,
          sentPendingIntent,
          deliveredPendingIntent,
        )
      } else {
        val sentIntents =
          ArrayList<PendingIntent>(parts.size).apply {
            for (i in parts.indices) {
              if (i == parts.lastIndex) add(sentPendingIntent)
              else {
                val dummy =
                  PendingIntent.getBroadcast(
                    context,
                    requestCodeCounter.incrementAndGet(),
                    Intent(context, SmsStatusReceiver::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                  )
                add(dummy)
              }
            }
          }
        val deliveryIntents =
          if (deliveredPendingIntent != null) {
            ArrayList<PendingIntent?>(parts.size).apply {
              for (i in parts.indices) {
                add(if (i == parts.lastIndex) deliveredPendingIntent else null)
              }
            }
          } else {
            null
          }
        smsManager.sendMultipartTextMessage(
          cleanAddress,
          null,
          parts,
          sentIntents,
          deliveryIntents,
        )
      }

      SmsEventBus.emitProviderChanged()
      Result.success(optimisticItem)
    } catch (e: Exception) {
      SmsEventBus.updateTransientMessageStatus(
        insertedId,
        SmsMessageType.FAILED,
        SmsDeliveryStatus.FAILED,
      )
      Result.failure(e)
    }
  }
}
