package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConversationSummary
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DateFormatting
import com.example.ui.theme.LocalEchoColors
import com.example.ui.viewmodel.InboxFilter
import com.example.ui.viewmodel.PermissionStatusState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
  conversations: List<ConversationSummary>,
  isLoading: Boolean,
  searchQuery: String,
  activeFilter: InboxFilter,
  totalUnreadCount: Int,
  permissionState: PermissionStatusState,
  bannerDismissed: Boolean,
  snackbarHostState: SnackbarHostState,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (InboxFilter) -> Unit,
  onConversationClick: (ConversationSummary) -> Unit,
  onMarkRead: (ConversationSummary) -> Unit,
  onDeleteConversation: (ConversationSummary) -> Unit,
  onNewMessageClick: () -> Unit,
  onSettingsClick: () -> Unit,
  onSetDefaultSmsClick: () -> Unit,
  onDismissBanner: () -> Unit,
) {
  val echoColors = LocalEchoColors.current

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          ),
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            // Live reception indicator dot
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(MaterialTheme.colorScheme.tertiaryContainer)
                  .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(7.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.tertiary)
                )
                Text(
                  text = "SMS actif",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
            }
          }
        },
        actions = {
          IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("inbox_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = stringResource(R.string.settings_title),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onNewMessageClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("new_message_fab"),
        icon = {
          Icon(
            imageVector = Icons.Filled.AddComment,
            contentDescription = null,
          )
        },
        text = { Text(text = stringResource(R.string.new_message)) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
        // Search Field
        SearchBarPill(
          query = searchQuery,
          onQueryChange = onSearchQueryChange,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // Filter Chips Row
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = activeFilter == InboxFilter.ALL,
            onClick = { onFilterChange(InboxFilter.ALL) },
            label = { Text(stringResource(R.string.filter_all)) },
            modifier = Modifier.testTag("filter_all_chip"),
          )
          FilterChip(
            selected = activeFilter == InboxFilter.UNREAD,
            onClick = { onFilterChange(InboxFilter.UNREAD) },
            label = {
              val label =
                if (totalUnreadCount > 0) "${stringResource(R.string.filter_unread)} ($totalUnreadCount)"
                else stringResource(R.string.filter_unread)
              Text(label)
            },
            modifier = Modifier.testTag("filter_unread_chip"),
          )
        }

        // Default SMS App Banner (if not yet set)
        AnimatedVisibility(visible = !permissionState.isDefaultSmsApp && !bannerDismissed) {
          Surface(
            modifier =
              Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(16.dp),
            color = echoColors.warningBannerBg,
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.default_sms_banner_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = echoColors.warningBannerFg,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = stringResource(R.string.default_sms_banner_subtitle),
                  style = MaterialTheme.typography.bodySmall,
                  color = echoColors.warningBannerFg.copy(alpha = 0.85f),
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Column(horizontalAlignment = Alignment.End) {
                Button(
                  onClick = onSetDefaultSmsClick,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = echoColors.warningBannerFg,
                      contentColor = echoColors.warningBannerBg,
                    ),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("set_default_sms_banner_button"),
                ) {
                  Text(
                    text = stringResource(R.string.default_sms_cta),
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
                TextButton(
                  onClick = onDismissBanner,
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                  modifier = Modifier.testTag("dismiss_default_banner_button"),
                ) {
                  Text(
                    text = "Plus tard",
                    style = MaterialTheme.typography.labelSmall,
                    color = echoColors.warningBannerFg,
                  )
                }
              }
            }
          }
        }

        when {
          isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }

          conversations.isEmpty() -> {
            EmptyInboxState(
              isUnreadFilter = activeFilter == InboxFilter.UNREAD,
              hasSearchQuery = searchQuery.isNotBlank(),
              onNewMessageClick = onNewMessageClick,
            )
          }

          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize().testTag("conversations_list"),
              contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
            ) {
              items(
                items = conversations,
                key = { "${it.threadId}_${it.address}" },
              ) { conv ->
                ConversationRow(
                  conversation = conv,
                  onClick = { onConversationClick(conv) },
                  onMarkRead = { onMarkRead(conv) },
                  onDelete = { onDeleteConversation(conv) },
                )
                HorizontalDivider(
                  modifier = Modifier.padding(start = 80.dp, end = 16.dp),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchBarPill(
  query: String,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().height(48.dp),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Search,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        if (query.isEmpty()) {
          Text(
            text = stringResource(R.string.search_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle =
            MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth().testTag("inbox_search_input"),
        )
      }
      if (query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.size(32.dp).testTag("clear_search_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Effacer la recherche",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
  conversation: ConversationSummary,
  onClick: () -> Unit,
  onMarkRead: () -> Unit,
  onDelete: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }
  val isUnread = conversation.unreadCount > 0
  val echoColors = LocalEchoColors.current

  Box {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .combinedClickable(
            onClick = onClick,
            onLongClick = { showMenu = true },
          )
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .testTag("conversation_row_${conversation.threadId}"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AvatarBadge(
        displayName = conversation.displayName,
        address = conversation.address,
        photoUri = conversation.photoUri,
        size = 52.dp,
      )

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = conversation.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          Text(
            text = DateFormatting.formatConversationTimestamp(conversation.timestamp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
            color =
              if (isUnread) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val preview =
            if (conversation.lastMessageIsOutgoing) "Vous : ${conversation.snippet}"
            else conversation.snippet
          Text(
            text = preview,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
            color =
              if (isUnread) MaterialTheme.colorScheme.onBackground
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )

          if (isUnread) {
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(echoColors.unreadBadge)
                  .padding(horizontal = 7.dp, vertical = 2.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = conversation.unreadCount.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = echoColors.onUnreadBadge,
              )
            }
          }
        }
      }
    }

    DropdownMenu(
      expanded = showMenu,
      onDismissRequest = { showMenu = false },
    ) {
      if (isUnread) {
        DropdownMenuItem(
          text = { Text("Marquer comme lu") },
          leadingIcon = { Icon(Icons.Filled.MarkChatRead, contentDescription = null) },
          onClick = {
            showMenu = false
            onMarkRead()
          },
        )
      }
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
          showMenu = false
          onDelete()
        },
      )
    }
  }
}

@Composable
private fun EmptyInboxState(
  isUnreadFilter: Boolean,
  hasSearchQuery: Boolean,
  onNewMessageClick: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.size(76.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isUnreadFilter) Icons.Filled.DoneAll else Icons.Filled.Sms,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
    }
    Spacer(modifier = Modifier.height(18.dp))
    Text(
      text =
        when {
          hasSearchQuery -> "Aucun résultat"
          isUnreadFilter -> stringResource(R.string.empty_unread_title)
          else -> stringResource(R.string.empty_inbox_title)
        },
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text =
        when {
          hasSearchQuery -> "Essayez un autre nom, numéro ou mot-clé."
          isUnreadFilter -> stringResource(R.string.empty_unread_subtitle)
          else -> stringResource(R.string.empty_inbox_subtitle)
        },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!isUnreadFilter && !hasSearchQuery) {
      Spacer(modifier = Modifier.height(20.dp))
      Button(onClick = onNewMessageClick, shape = RoundedCornerShape(14.dp)) {
        Text(stringResource(R.string.new_message))
      }
    }
  }
}
