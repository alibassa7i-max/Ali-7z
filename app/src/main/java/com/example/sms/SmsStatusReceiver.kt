package com.example.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsMessageType

class SmsStatusReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val uriString = intent.getStringExtra(EXTRA_MESSAGE_URI)
    val localId = intent.getLongExtra(EXTRA_LOCAL_ID, 0L)
    val isDefault = SmsUtils.isDefaultSmsApp(context)

    when (action) {
      ACTION_SMS_SENT -> {
        val succeeded = resultCode == Activity.RESULT_OK
        val newType = if (succeeded) SmsMessageType.SENT else SmsMessageType.FAILED
        val newProviderType =
          if (succeeded) Telephony.Sms.MESSAGE_TYPE_SENT else Telephony.Sms.MESSAGE_TYPE_FAILED
        val newStatus = if (succeeded) SmsDeliveryStatus.NONE else SmsDeliveryStatus.FAILED

        if (isDefault && !uriString.isNullOrBlank()) {
          try {
            val values = ContentValues().apply {
              put(Telephony.Sms.TYPE, newProviderType)
              if (!succeeded) put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_FAILED)
            }
            context.contentResolver.update(Uri.parse(uriString), values, null, null)
          } catch (_: Exception) {
          }
        }
        if (localId != 0L) {
          SmsEventBus.updateTransientMessageStatus(localId, newType, newStatus)
        }
        SmsEventBus.emitProviderChanged()
      }

      ACTION_SMS_DELIVERED -> {
        val delivered = resultCode == Activity.RESULT_OK
        val newStatus =
          if (delivered) SmsDeliveryStatus.COMPLETE else SmsDeliveryStatus.FAILED
        val providerStatus =
          if (delivered) Telephony.Sms.STATUS_COMPLETE else Telephony.Sms.STATUS_FAILED

        if (isDefault && !uriString.isNullOrBlank()) {
          try {
            val values = ContentValues().apply {
              put(Telephony.Sms.STATUS, providerStatus)
            }
            context.contentResolver.update(Uri.parse(uriString), values, null, null)
          } catch (_: Exception) {
          }
        }
        if (localId != 0L) {
          SmsEventBus.updateTransientMessageStatus(localId, SmsMessageType.SENT, newStatus)
        }
        SmsEventBus.emitProviderChanged()
      }
    }
  }

  companion object {
    const val ACTION_SMS_SENT = "com.aistudio.echosms.ACTION_SMS_SENT"
    const val ACTION_SMS_DELIVERED = "com.aistudio.echosms.ACTION_SMS_DELIVERED"
    const val EXTRA_MESSAGE_URI = "extra_message_uri"
    const val EXTRA_LOCAL_ID = "extra_local_id"
  }
}
