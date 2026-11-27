package com.example.ui.navigation

import android.net.Uri
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.NewMessageScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.MessagingViewModel

object EchoRoutes {
  const val INBOX = "inbox"
  const val NEW_MESSAGE = "new_message"
  const val SETTINGS = "settings"
  const val CONVERSATION = "conversation/{threadId}/{address}"

  fun conversationRoute(threadId: Long, address: String): String {
    val encoded = Uri.encode(address)
    return "conversation/$threadId/$encoded"
  }
}

data class PendingDeepLink(
  val threadId: Long,
  val address: String,
  val prefillBody: String? = null,
)

@Composable
fun EchoNavHost(
  viewModel: MessagingViewModel,
  snackbarHostState: SnackbarHostState,
  pendingDeepLink: PendingDeepLink?,
  onDeepLinkConsumed: () -> Unit,
  onRequestDefaultSmsApp: () -> Unit,
  onRequestAllPermissions: () -> Unit,
) {
  val navController = rememberNavController()
  val conversations by viewModel.filteredConversations.collectAsStateWithLifecycle()
  val isLoadingInbox by viewModel.isLoadingInbox.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val inboxFilter by viewModel.inboxFilter.collectAsStateWithLifecycle()
  val totalUnread by viewModel.totalUnreadCount.collectAsStateWithLifecycle()
  val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
  val bannerDismissed by viewModel.bannerDismissed.collectAsStateWithLifecycle()
  val activeThread by viewModel.activeThread.collectAsStateWithLifecycle()
  val contacts by viewModel.contacts.collectAsStateWithLifecycle()
  val contactQuery by viewModel.contactSearchQuery.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  LaunchedEffect(pendingDeepLink) {
    val deepLink = pendingDeepLink ?: return@LaunchedEffect
    if (deepLink.address.isNotBlank()) {
      viewModel.openConversation(deepLink.threadId, deepLink.address)
      if (!deepLink.prefillBody.isNullOrBlank()) {
        viewModel.updateComposerText(deepLink.prefillBody)
      }
      navController.navigate(
        EchoRoutes.conversationRoute(deepLink.threadId, deepLink.address)
      ) {
        launchSingleTop = true
      }
      onDeepLinkConsumed()
    }
  }

  NavHost(
    navController = navController,
    startDestination = EchoRoutes.INBOX,
  ) {
    composable(EchoRoutes.INBOX) {
      LaunchedEffect(Unit) { viewModel.closeConversation() }
      InboxScreen(
        conversations = conversations,
        isLoading = isLoadingInbox,
        searchQuery = searchQuery,
        activeFilter = inboxFilter,
        totalUnreadCount = totalUnread,
        permissionState = permissionState,
        bannerDismissed = bannerDismissed,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onFilterChange = viewModel::setInboxFilter,
        onConversationClick = { conv ->
          viewModel.openConversation(conv.threadId, conv.address)
          navController.navigate(EchoRoutes.conversationRoute(conv.threadId, conv.address))
        },
        onMarkRead = { conv -> viewModel.markConversationRead(conv.threadId, conv.address) },
        onDeleteConversation = { conv -> viewModel.deleteConversation(conv.threadId) },
        onNewMessageClick = { navController.navigate(EchoRoutes.NEW_MESSAGE) },
        onSettingsClick = { navController.navigate(EchoRoutes.SETTINGS) },
        onSetDefaultSmsClick = onRequestDefaultSmsApp,
        onDismissBanner = viewModel::dismissDefaultAppBanner,
      )
    }

    composable(
      route = EchoRoutes.CONVERSATION,
      arguments =
        listOf(
          navArgument("threadId") { type = NavType.LongType },
          navArgument("address") { type = NavType.StringType },
        ),
    ) { backStackEntry ->
      val threadId = backStackEntry.arguments?.getLong("threadId") ?: 0L
      val address = Uri.decode(backStackEntry.arguments?.getString("address").orEmpty())
      LaunchedEffect(threadId, address) {
        if (activeThread.address != address || activeThread.threadId != threadId) {
          viewModel.openConversation(threadId, address)
        }
      }
      ConversationScreen(
        threadState = activeThread,
        snackbarHostState = snackbarHostState,
        onBack = {
          viewModel.closeConversation()
          navController.popBackStack()
        },
        onComposerTextChange = viewModel::updateComposerText,
        onSendClick = viewModel::sendCurrentMessage,
        onDeleteMessage = viewModel::deleteMessage,
        onDeleteConversation = {
          viewModel.deleteConversation(activeThread.threadId) {
            viewModel.closeConversation()
            navController.popBackStack()
          }
        },
      )
    }

    composable(EchoRoutes.NEW_MESSAGE) {
      NewMessageScreen(
        query = contactQuery,
        contacts = contacts,
        hasContactsPermission = permissionState.hasReadContacts,
        onQueryChange = viewModel::updateContactSearch,
        onRecipientSelected = { address ->
          viewModel.openConversation(0L, address)
          navController.navigate(EchoRoutes.conversationRoute(0L, address)) {
            popUpTo(EchoRoutes.INBOX)
          }
        },
        onRequestContactsPermission = onRequestAllPermissions,
        onBack = { navController.popBackStack() },
      )
    }

    composable(EchoRoutes.SETTINGS) {
      SettingsScreen(
        permissionState = permissionState,
        settings = settings,
        onBack = { navController.popBackStack() },
        onSetDefaultSmsClick = onRequestDefaultSmsApp,
        onRequestPermissionsClick = onRequestAllPermissions,
        onNotificationsToggle = viewModel::setNotificationsEnabled,
        onDeliveryReportsToggle = viewModel::setDeliveryReportsEnabled,
      )
    }
  }
}
