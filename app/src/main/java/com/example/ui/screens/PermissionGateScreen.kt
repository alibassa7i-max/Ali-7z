package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun PermissionGateScreen(
  hasAttemptedRequest: Boolean,
  onRequestPermissions: () -> Unit,
  onOpenAppSettings: () -> Unit,
) {
  val primary = MaterialTheme.colorScheme.primary
  val primaryContainer = MaterialTheme.colorScheme.primaryContainer

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 540.dp).fillMaxSize().padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier.size(96.dp).drawBehind {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.22f), primary.copy(alpha = 0f))
                  ),
                radius = size.maxDimension * 0.72f,
              )
            },
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Sms,
              contentDescription = null,
              tint = primary,
              modifier = Modifier.size(36.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
          text = stringResource(R.string.permission_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = stringResource(R.string.permission_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(22.dp))

        PermissionBenefitCard(
          icon = Icons.Filled.MarkChatUnread,
          title = "Réception SMS en direct",
          description = "Affiche vos messages entrants instantanément dès leur arrivée sur le réseau.",
        )
        Spacer(modifier = Modifier.height(10.dp))
        PermissionBenefitCard(
          icon = Icons.AutoMirrored.Filled.Send,
          title = "Envoi fiable et accusés",
          description = "Envoyez des SMS simples ou longs avec suivi d'état en temps réel.",
        )
        Spacer(modifier = Modifier.height(10.dp))
        PermissionBenefitCard(
          icon = Icons.Filled.NotificationsActive,
          title = "Contacts et notifications",
          description = "Identifie vos correspondants et permet de répondre depuis la notification.",
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onRequestPermissions,
          modifier =
            Modifier.fillMaxWidth().height(52.dp).testTag("grant_sms_permissions_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Text(
            text = stringResource(R.string.permission_cta),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        if (hasAttemptedRequest) {
          OutlinedButton(
            onClick = onOpenAppSettings,
            modifier =
              Modifier.fillMaxWidth().height(48.dp).testTag("open_app_settings_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Text(text = stringResource(R.string.permission_settings_cta))
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionBenefitCard(
  icon: ImageVector,
  title: String,
  description: String,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
