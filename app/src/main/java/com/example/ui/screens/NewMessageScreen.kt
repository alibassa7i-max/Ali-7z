package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactItem
import com.example.ui.components.AvatarBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMessageScreen(
  query: String,
  contacts: List<ContactItem>,
  hasContactsPermission: Boolean,
  onQueryChange: (String) -> Unit,
  onRecipientSelected: (String) -> Unit,
  onRequestContactsPermission: () -> Unit,
  onBack: () -> Unit,
) {
  val cleanedTypedNumber = query.trim()
  val looksLikeDialableNumber =
    cleanedTypedNumber.any { it.isDigit() } && cleanedTypedNumber.length >= 2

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
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("new_message_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Retour",
            )
          }
        },
        title = {
          Text(
            text = stringResource(R.string.new_message),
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
      Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          label = { Text(stringResource(R.string.recipient_label)) },
          placeholder = { Text(stringResource(R.string.recipient_placeholder)) },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Go),
          keyboardActions =
            KeyboardActions(
              onGo = {
                if (looksLikeDialableNumber) {
                  onRecipientSelected(cleanedTypedNumber)
                }
              }
            ),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp)
              .testTag("recipient_input"),
        )

        if (looksLikeDialableNumber) {
          Button(
            onClick = { onRecipientSelected(cleanedTypedNumber) },
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .height(48.dp)
                .testTag("start_number_conversation_button"),
          ) {
            Text(
              text = "${stringResource(R.string.start_conversation)} : $cleanedTypedNumber",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
            )
          }
        }

        if (!hasContactsPermission) {
          Surface(
            modifier =
              Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Contacts,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Afficher vos contacts",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Autorisez l'accès aux contacts pour sélectionner un destinataire facilement.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              OutlinedButton(
                onClick = onRequestContactsPermission,
                modifier = Modifier.testTag("grant_contacts_button"),
              ) {
                Text("Autoriser")
              }
            }
          }
        } else {
          Text(
            text = "Contacts",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
          LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("contacts_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            items(
              items = contacts,
              key = { "${it.id}_${it.phoneNumber}" },
            ) { contact ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { onRecipientSelected(contact.phoneNumber) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("contact_item_${contact.id}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                AvatarBadge(
                  displayName = contact.name,
                  address = contact.phoneNumber,
                  photoUri = contact.photoUri,
                  size = 44.dp,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              HorizontalDivider(
                modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              )
            }
          }
        }
      }
    }
  }
}
