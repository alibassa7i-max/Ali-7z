package com.example.sms

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Required Service for Default SMS App eligibility (RESPOND_VIA_MESSAGE quick replies).
 */
class HeadlessSmsSendService : Service() {

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == "android.intent.action.RESPOND_VIA_MESSAGE") {
      val recipient = SmsUtils.extractAddressFromSmsUri(intent.dataString)
      val message = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!recipient.isNullOrBlank() && !message.isNullOrBlank()) {
        SmsSender.sendSms(applicationContext, recipient, message, requestDeliveryReport = false)
      }
    }
    stopSelf(startId)
    return START_NOT_STICKY
  }
}
