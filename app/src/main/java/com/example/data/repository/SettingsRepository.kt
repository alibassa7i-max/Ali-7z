package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "echo_sms_prefs")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val DELIVERY_REPORTS_ENABLED = booleanPreferencesKey("delivery_reports_enabled")
  }

  val settingsFlow: Flow<AppSettings> =
    context.dataStore.data.map { prefs ->
      AppSettings(
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        deliveryReportsEnabled = prefs[Keys.DELIVERY_REPORTS_ENABLED] ?: true,
      )
    }

  suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setDeliveryReportsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DELIVERY_REPORTS_ENABLED] = enabled }
  }
}
