package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Required BroadcastReceiver for Default SMS App eligibility (RoleManager.ROLE_SMS).
 */
class MmsWapPushReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    // MMS WAP Push delivery stub; keeps app eligible for ROLE_SMS on Android.
    SmsEventBus.emitProviderChanged()
  }
}
