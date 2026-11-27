package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsMessageItem
import com.example.data.model.SmsMessageType
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DateFormatting
import com.example.ui.theme.LocalEchoColors
import com.example.ui.viewmodel.ActiveThreadState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
  threadState: ActiveThreadState,
  snackbarHostState: SnackbarHostState,
  onBack: () -> Unit,
  onComposerTextChange: (String) -> Unit,
  onSendClick: () -> Unit,
  onDeleteMessage: (Long) -> Unit,
  onDeleteConversation: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()
  var showOverflow by remember { mutableStateOf(false) }

  LaunchedEffect(threadState.messages.size) {
    if (threadState.messages.isNotEmpty()) {
      listState.animateScrollToItem(threadState.messages.lastIndex)
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
          ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("conversation_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Retour",
            )
          }
        },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarBadge(
              displayName = threadState.displayName.ifBlank { threadState.address },
              address = threadState.address,
              photoUri = threadState.photoUri,
              size = 38.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = threadState.displayName.ifBlank { threadState.address },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (threadState.displayName.isNotBlank() &&
                threadState.displayName != threadState.address
              ) {
                Text(
                  text = threadState.address,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        },
        actions = {
          if (threadState.address.isNotBlank()) {
            IconButton(
              onClick = {
                val dialIntent =
                  Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(threadState.address)}"))
                runCatching { context.startActivity(dialIntent) }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("dial_contact_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = "Appeler",
              )
            }
          }

          Box {
            IconButton(
              onClick = { showOverflow = true },
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("conversation_menu_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Plus d'options",
              )
            }
            DropdownMenu(
              expanded = showOverflow,
              onDismissRequest = { showOverflow = false },
            ) {
              DropdownMenuItem(
                text = { Text("Copier le numéro") },
                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  copyToClipboard(context, "Numéro", threadState.address)
                  scope.launch { snackbarHostState.showSnackbar("Numéro copié") }
                },
              )
              if (threadState.threadId > 0L) {
                DropdownMenuItem(
                  text = { Text("Supprimer la conversation") },
                  leadingIcon = {
                    Icon(
                      Icons.Filled.DeleteOutline,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  },
                  onClick = {
                    showOverflow = false
                    onDeleteConversation()
                  },
                )
              }
            }
          }
        },
      )
    },
    bottomBar = {
      ComposerBar(
        text = threadState.composerText,
        segmentCount = threadState.segmentInfo.segmentCount,
        charactersRemaining = threadState.segmentInfo.charactersRemaining,
        isSending = threadState.isSending,
        onTextChange = onComposerTextChange,
        onSendClick = onSendClick,
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      when {
        threadState.isLoading && threadState.messages.isEmpty() -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }

        threadState.messages.isEmpty() -> {
          Box(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Commencez la conversation avec ${threadState.displayName.ifBlank { threadState.address }}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        else -> {
          LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().testTag("messages_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            itemsIndexed(
              items = threadState.messages,
              key = { idx, item -> "${item.id}_${item.timestamp}_$idx" },
            ) { index, message ->
              val prevMessage = threadState.messages.getOrNull(index - 1)
              val showDayHeader =
                prevMessage == null ||
                  !DateFormatting.isSameDay(prevMessage.timestamp, message.timestamp)

              if (showDayHeader) {
                DayDividerPill(
                  label = DateFormatting.formatDayDivider(message.timestamp),
                )
              }

              MessageBubbleRow(
                message = message,
                onCopy = {
                  copyToClipboard(context, "SMS", message.body)
                  scope.launch { snackbarHostState.showSnackbar("Message copié") }
                },
                onDelete = { onDeleteMessage(message.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DayDividerPill(label: String) {
  Box(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleRow(
  message: SmsMessageItem,
  onCopy: () -> Unit,
  onDelete: () -> Unit,
) {
  val echoColors = LocalEchoColors.current
  val isOutgoing = message.isOutgoing
  var showMenu by remember { mutableStateOf(false) }

  val bubbleShape =
    if (isOutgoing) {
      RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    } else {
      RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }

  val bubbleColor =
    when {
      message.type == SmsMessageType.FAILED -> MaterialTheme.colorScheme.errorContainer
      isOutgoing -> echoColors.outgoingBubble
      else -> echoColors.incomingBubble
    }

  val textColor =
    when {
      message.type == SmsMessageType.FAILED -> MaterialTheme.colorScheme.onErrorContainer
      isOutgoing -> echoColors.onOutgoingBubble
      else -> echoColors.onIncomingBubble
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
  ) {
    Box {
      Surface(
        modifier =
          Modifier.widthIn(max = 310.dp)
            .clip(bubbleShape)
            .combinedClickable(
              onClick = {},
              onLongClick = { showMenu = true },
            ),
        shape = bubbleShape,
        color = bubbleColor,
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          Text(
            text = message.body,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.align(Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = DateFormatting.formatMessageTime(message.timestamp),
              style = MaterialTheme.typography.labelSmall,
              color = textColor.copy(alpha = 0.72f),
            )
            if (isOutgoing) {
              DeliveryIcon(message = message, tint = textColor.copy(alpha = 0.85f))
            }
          }
        }
      }

      DropdownMenu(
        expanded = showMenu,
        onDismissRequest = { showMenu = false },
      ) {
        DropdownMenuItem(
          text = { Text("Copier") },
          leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
          onClick = {
            showMenu = false
            onCopy()
          },
        )
        if (message.id > 0L) {
          DropdownMenuItem(
            text = { Text("Supprimer") },
            leadingIcon = {
              Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
              )
            },
            onClick = {
              showMenu = false
              onDelete()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun DeliveryIcon(
  message: SmsMessageItem,
  tint: androidx.compose.ui.graphics.Color,
) {
  val (icon, desc) =
    when {
      message.type == SmsMessageType.FAILED ||
        message.deliveryStatus == SmsDeliveryStatus.FAILED ->
        Icons.Filled.ErrorOutline to stringResource(R.string.status_failed)
      message.type == SmsMessageType.OUTBOX || message.type == SmsMessageType.QUEUED ->
        Icons.Filled.Schedule to stringResource(R.string.status_sending)
      message.deliveryStatus == SmsDeliveryStatus.COMPLETE ->
        Icons.Filled.DoneAll to stringResource(R.string.status_delivered)
      else -> Icons.Filled.Done to stringResource(R.string.status_sent)
    }

  Icon(
    imageVector = icon,
    contentDescription = desc,
    tint =
      if (message.type == SmsMessageType.FAILED) MaterialTheme.colorScheme.error else tint,
    modifier = Modifier.size(14.dp),
  )
}

@Composable
private fun ComposerBar(
  text: String,
  segmentCount: Int,
  charactersRemaining: Int,
  isSending: Boolean,
  onTextChange: (String) -> Unit,
  onSendClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 3.dp,
    modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding(),
  ) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
              Box(contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) {
                  Text(
                    text = stringResource(R.string.composer_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                BasicTextField(
                  value = text,
                  onValueChange = onTextChange,
                  maxLines = 5,
                  keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                  textStyle =
                    MaterialTheme.typography.bodyLarge.copy(
                      color = MaterialTheme.colorScheme.onSurface
                    ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().testTag("sms_composer_input"),
                )
              }
              AnimatedVisibility(visible = text.isNotEmpty() && (segmentCount > 1 || charactersRemaining <= 40)) {
                Text(
                  text = "$charactersRemaining restants • $segmentCount SMS",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(top = 4.dp),
                )
              }
            }
          }

          val canSend = text.isNotBlank() && !isSending
          IconButton(
            onClick = onSendClick,
            enabled = canSend,
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(
                  if (canSend) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surfaceVariant
                )
                .testTag("send_sms_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = stringResource(R.string.send_content_description),
              tint =
                if (canSend) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
          }
        }
      }
    }
  }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
