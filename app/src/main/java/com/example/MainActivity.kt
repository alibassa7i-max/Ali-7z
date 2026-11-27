package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sms.SmsNotificationHelper
import com.example.sms.SmsUtils
import com.example.ui.navigation.EchoNavHost
import com.example.ui.navigation.PendingDeepLink
import com.example.ui.screens.PermissionGateScreen
import com.example.ui.theme.EchoSmsTheme
import com.example.ui.viewmodel.MessagingViewModel

class MainActivity : ComponentActivity() {

  private var pendingDeepLinkState by mutableStateOf<PendingDeepLink?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingDeepLinkState = extractDeepLink(intent)

    setContent {
      EchoSmsTheme {
        val viewModel: MessagingViewModel = viewModel()
        val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        var hasAttemptedPermissionRequest by remember { mutableStateOf(false) }

        val requiredPermissions = remember {
          buildList {
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              add(Manifest.permission.POST_NOTIFICATIONS)
            }
          }.toTypedArray()
        }

        val permissionLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
          ) {
            hasAttemptedPermissionRequest = true
            viewModel.refreshPermissionsAndRole()
          }

        val defaultSmsRoleLauncher =
          rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
          ) {
            viewModel.refreshPermissionsAndRole()
          }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.refreshPermissionsAndRole()
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        LaunchedEffect(Unit) {
          viewModel.uiMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
          }
        }

        if (!permissionState.hasCoreSmsPermissions) {
          PermissionGateScreen(
            hasAttemptedRequest = hasAttemptedPermissionRequest,
            onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
            onOpenAppSettings = {
              val settingsIntent =
                Intent(
                  Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                  Uri.fromParts("package", packageName, null),
                )
              startActivity(settingsIntent)
            },
          )
        } else {
          EchoNavHost(
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            pendingDeepLink = pendingDeepLinkState,
            onDeepLinkConsumed = { pendingDeepLinkState = null },
            onRequestDefaultSmsApp = {
              val roleIntent = SmsUtils.createChangeDefaultSmsIntent(this@MainActivity)
              runCatching { defaultSmsRoleLauncher.launch(roleIntent) }
            },
            onRequestAllPermissions = { permissionLauncher.launch(requiredPermissions) },
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    pendingDeepLinkState = extractDeepLink(intent)
  }

  private fun extractDeepLink(intent: Intent?): PendingDeepLink? {
    if (intent == null) return null
    val notifAddress = intent.getStringExtra(SmsNotificationHelper.EXTRA_ADDRESS)
    if (!notifAddress.isNullOrBlank()) {
      val threadId = intent.getLongExtra(SmsNotificationHelper.EXTRA_THREAD_ID, 0L)
      return PendingDeepLink(threadId = threadId, address = notifAddress)
    }

    if (intent.action == Intent.ACTION_SENDTO || intent.action == Intent.ACTION_SEND) {
      val address = SmsUtils.extractAddressFromSmsUri(intent.dataString)
      val body = intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!address.isNullOrBlank()) {
        return PendingDeepLink(threadId = 0L, address = address, prefillBody = body)
      }
    }
    return null
  }
}
