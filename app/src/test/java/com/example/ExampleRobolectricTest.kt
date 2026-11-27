package com.example

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ConversationSummary
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.PermissionGateScreen
import com.example.ui.theme.EchoSmsTheme
import com.example.ui.viewmodel.InboxFilter
import com.example.ui.viewmodel.PermissionStatusState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Écho SMS", appName)
  }

  @Test
  fun `permission gate renders CTA button`() {
    composeTestRule.setContent {
      EchoSmsTheme {
        PermissionGateScreen(
          hasAttemptedRequest = false,
          onRequestPermissions = {},
          onOpenAppSettings = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("grant_sms_permissions_button").assertIsDisplayed()
  }

  @Test
  fun `inbox screen renders conversations and unread count`() {
    val sample =
      listOf(
        ConversationSummary(
          threadId = 42L,
          address = "+33612345678",
          displayName = "Camille Laurent",
          photoUri = null,
          snippet = "On se retrouve à 18h ?",
          timestamp = System.currentTimeMillis() - 120_000L,
          unreadCount = 2,
          messageCount = 5,
          lastMessageIsOutgoing = false,
        )
      )

    composeTestRule.setContent {
      EchoSmsTheme {
        InboxScreen(
          conversations = sample,
          isLoading = false,
          searchQuery = "",
          activeFilter = InboxFilter.ALL,
          totalUnreadCount = 2,
          permissionState = PermissionStatusState(
            hasReadSms = true,
            hasReceiveSms = true,
            hasSendSms = true,
            isDefaultSmsApp = false,
          ),
          bannerDismissed = false,
          snackbarHostState = SnackbarHostState(),
          onSearchQueryChange = {},
          onFilterChange = {},
          onConversationClick = {},
          onMarkRead = {},
          onDeleteConversation = {},
          onNewMessageClick = {},
          onSettingsClick = {},
          onSetDefaultSmsClick = {},
          onDismissBanner = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Camille Laurent").assertIsDisplayed()
    composeTestRule.onNodeWithText("On se retrouve à 18h ?").assertIsDisplayed()
    composeTestRule.onNodeWithTag("set_default_sms_banner_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("new_message_fab").assertIsDisplayed()
  }
}
