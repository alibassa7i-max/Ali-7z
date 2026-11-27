package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.ui.viewmodel.PermissionStatusState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  permissionState: PermissionStatusState,
  settings: AppSettings,
  onBack: () -> Unit,
  onSetDefaultSmsClick: () -> Unit,
  onRequestPermissionsClick: () -> Unit,
  onNotificationsToggle: (Boolean) -> Unit,
  onDeliveryReportsToggle: (Boolean) -> Unit,
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Retour",
            )
          }
        },
        title = {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.titleLarge,
          )
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Default SMS App Role Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Application SMS par défaut",
                  style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    if (permissionState.isDefaultSmsApp)
                      "Active — réception directe, suppression et marquage comme lu activés."
                    else
                      "Non définie — vous pouvez déjà recevoir et envoyer des SMS, mais définir par défaut active toutes les fonctions.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Icon(
                imageVector =
                  if (permissionState.isDefaultSmsApp) Icons.Filled.CheckCircle
                  else Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint =
                  if (permissionState.isDefaultSmsApp) MaterialTheme.colorScheme.tertiary
                  else MaterialTheme.colorScheme.primary,
              )
            }
            if (!permissionState.isDefaultSmsApp) {
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = onSetDefaultSmsClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("settings_set_default_sms_button"),
              ) {
                Text("Définir comme app SMS par défaut")
              }
            }
          }
        }

        // Messaging Preferences
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Messagerie",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            SettingSwitchRow(
              title = "Notifications de nouveaux SMS",
              subtitle = "Afficher une alerte avec réponse rapide à la réception.",
              checked = settings.notificationsEnabled,
              onCheckedChange = onNotificationsToggle,
              testTag = "notifications_switch",
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            SettingSwitchRow(
              title = "Accusés de réception",
              subtitle = "Demander la confirmation de livraison réseau pour les SMS envoyés.",
              checked = settings.deliveryReportsEnabled,
              onCheckedChange = onDeliveryReportsToggle,
              testTag = "delivery_reports_switch",
            )
          }
        }

        // Permissions Diagnostic Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Autorisations système",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            PermissionDiagnosticRow("Réception SMS (RECEIVE_SMS)", permissionState.hasReceiveSms)
            PermissionDiagnosticRow("Lecture SMS (READ_SMS)", permissionState.hasReadSms)
            PermissionDiagnosticRow("Envoi SMS (SEND_SMS)", permissionState.hasSendSms)
            PermissionDiagnosticRow("Contacts (READ_CONTACTS)", permissionState.hasReadContacts)
            PermissionDiagnosticRow("Notifications", permissionState.hasNotifications)

            if (!permissionState.hasCoreSmsPermissions ||
              !permissionState.hasReadContacts ||
              !permissionState.hasNotifications
            ) {
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedButton(
                onClick = onRequestPermissionsClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("settings_request_permissions_button"),
              ) {
                Text("Vérifier / accorder les autorisations")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyLarge)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun PermissionDiagnosticRow(label: String, granted: Boolean) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Icon(
      imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
      contentDescription = if (granted) "Accordée" else "Non accordée",
      tint =
        if (granted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
      modifier = Modifier.size(20.dp),
    )
  }
}
