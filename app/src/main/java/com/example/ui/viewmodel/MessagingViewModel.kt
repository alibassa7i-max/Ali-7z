package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ContactItem
import com.example.data.model.ConversationSummary
import com.example.data.model.SmsMessageItem
import com.example.data.model.SmsSegmentInfo
import com.example.data.repository.MutationOutcome
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SmsRepository
import com.example.sms.SmsEventBus
import com.example.sms.SmsNotificationHelper
import com.example.sms.SmsUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InboxFilter {
  ALL,
  UNREAD,
}

data class PermissionStatusState(
  val hasReadSms: Boolean = false,
  val hasReceiveSms: Boolean = false,
  val hasSendSms: Boolean = false,
  val hasReadContacts: Boolean = false,
  val hasNotifications: Boolean = true,
  val isDefaultSmsApp: Boolean = false,
) {
  val hasCoreSmsPermissions: Boolean
    get() = hasReadSms && hasReceiveSms && hasSendSms
}

data class ActiveThreadState(
  val threadId: Long = 0L,
  val address: String = "",
  val displayName: String = "",
  val photoUri: String? = null,
  val messages: List<SmsMessageItem> = emptyList(),
  val isLoading: Boolean = false,
  val composerText: String = "",
  val segmentInfo: SmsSegmentInfo = SmsUtils.calculateSmsSegmentInfo(""),
  val isSending: Boolean = false,
)

class MessagingViewModel(application: Application) : AndroidViewModel(application) {

  private val smsRepository = SmsRepository(application)
  private val settingsRepository = SettingsRepository(application)

  private val _permissionState = MutableStateFlow(PermissionStatusState())
  val permissionState: StateFlow<PermissionStatusState> = _permissionState.asStateFlow()

  private val _allConversations = MutableStateFlow<List<ConversationSummary>>(emptyList())
  private val _isLoadingInbox = MutableStateFlow(true)
  val isLoadingInbox: StateFlow<Boolean> = _isLoadingInbox.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _inboxFilter = MutableStateFlow(InboxFilter.ALL)
  val inboxFilter: StateFlow<InboxFilter> = _inboxFilter.asStateFlow()

  private val _bannerDismissed = MutableStateFlow(false)
  val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

  val filteredConversations: StateFlow<List<ConversationSummary>> =
    combine(_allConversations, _searchQuery, _inboxFilter) { list, query, filter ->
        val byFilter =
          when (filter) {
            InboxFilter.ALL -> list
            InboxFilter.UNREAD -> list.filter { it.unreadCount > 0 }
          }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
          byFilter
        } else {
          byFilter.filter { conv ->
            conv.displayName.contains(trimmed, ignoreCase = true) ||
              conv.address.contains(trimmed, ignoreCase = true) ||
              conv.snippet.contains(trimmed, ignoreCase = true)
          }
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val totalUnreadCount: StateFlow<Int> =
    combine(_allConversations) { array -> array[0].sumOf { it.unreadCount } }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  private val _activeThread = MutableStateFlow(ActiveThreadState())
  val activeThread: StateFlow<ActiveThreadState> = _activeThread.asStateFlow()

  private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
  val contacts: StateFlow<List<ContactItem>> = _contacts.asStateFlow()

  private val _contactSearchQuery = MutableStateFlow("")
  val contactSearchQuery: StateFlow<String> = _contactSearchQuery.asStateFlow()

  val settings: StateFlow<AppSettings> =
    settingsRepository.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppSettings(),
    )

  private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

  init {
    refreshPermissionsAndRole()
    SmsNotificationHelper.ensureChannel(application)
    viewModelScope.launch {
      smsRepository.observeSmsChanges().collect {
        refreshInbox()
        refreshActiveThreadIfOpen()
      }
    }
  }

  fun refreshPermissionsAndRole() {
    val ctx = getApplication<Application>()
    val notifGranted =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }

    val updated =
      PermissionStatusState(
        hasReadSms = smsRepository.hasReadSmsPermission(),
        hasReceiveSms = smsRepository.hasReceiveSmsPermission(),
        hasSendSms = smsRepository.hasSendSmsPermission(),
        hasReadContacts = smsRepository.hasReadContactsPermission(),
        hasNotifications = notifGranted,
        isDefaultSmsApp = SmsUtils.isDefaultSmsApp(ctx),
      )
    val prevContacts = _permissionState.value.hasReadContacts
    _permissionState.value = updated
    if (updated.hasReadContacts && !prevContacts) {
      smsRepository.clearContactCache()
    }
    if (updated.hasReadSms) {
      refreshInbox()
      refreshActiveThreadIfOpen()
    } else {
      _isLoadingInbox.value = false
    }
    if (updated.hasReadContacts) {
      loadContacts(_contactSearchQuery.value)
    }
  }

  fun refreshInbox() {
    if (!smsRepository.hasReadSmsPermission()) {
      _isLoadingInbox.value = false
      return
    }
    viewModelScope.launch {
      val convs = smsRepository.loadConversations()
      _allConversations.value = convs
      _isLoadingInbox.value = false
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setInboxFilter(filter: InboxFilter) {
    _inboxFilter.value = filter
  }

  fun dismissDefaultAppBanner() {
    _bannerDismissed.value = true
  }

  fun openConversation(threadId: Long, address: String) {
    viewModelScope.launch {
      val resolvedThreadId =
        if (threadId > 0L) threadId else smsRepository.resolveThreadIdForAddress(address)
      val contact = smsRepository.lookupContact(address)

      SmsEventBus.activeThreadId = resolvedThreadId.takeIf { it > 0L }
      SmsEventBus.activeAddress = address
      SmsNotificationHelper.cancelForAddress(getApplication(), address)

      _activeThread.value =
        ActiveThreadState(
          threadId = resolvedThreadId,
          address = address,
          displayName = contact.displayName,
          photoUri = contact.photoUri,
          isLoading = true,
        )

      val msgs = smsRepository.loadMessagesForThread(resolvedThreadId, address)
      _activeThread.update { it.copy(messages = msgs, isLoading = false) }

      if (msgs.any { !it.isRead }) {
        smsRepository.markThreadAsRead(resolvedThreadId, address)
        refreshInbox()
      }
    }
  }

  fun closeConversation() {
    SmsEventBus.activeThreadId = null
    SmsEventBus.activeAddress = null
  }

  private fun refreshActiveThreadIfOpen() {
    val current = _activeThread.value
    if (current.address.isBlank() && current.threadId <= 0L) return
    if (SmsEventBus.activeAddress.isNullOrBlank() && SmsEventBus.activeThreadId == null) return

    viewModelScope.launch {
      val resolvedThreadId =
        if (current.threadId > 0L) current.threadId
        else smsRepository.resolveThreadIdForAddress(current.address)
      val msgs = smsRepository.loadMessagesForThread(resolvedThreadId, current.address)
      val contact = smsRepository.lookupContact(current.address)
      _activeThread.update {
        it.copy(
          threadId = resolvedThreadId,
          displayName = contact.displayName,
          photoUri = contact.photoUri,
          messages = msgs,
          isLoading = false,
        )
      }
      if (msgs.any { !it.isRead } && SmsUtils.isDefaultSmsApp(getApplication())) {
        smsRepository.markThreadAsRead(resolvedThreadId, current.address)
      }
    }
  }

  fun updateComposerText(text: String) {
    _activeThread.update {
      it.copy(composerText = text, segmentInfo = SmsUtils.calculateSmsSegmentInfo(text))
    }
  }

  fun sendCurrentMessage() {
    val current = _activeThread.value
    val body = current.composerText.trim()
    val address = current.address.trim()
    if (body.isEmpty() || address.isEmpty() || current.isSending) return

    viewModelScope.launch {
      _activeThread.update { it.copy(isSending = true, composerText = "", segmentInfo = SmsUtils.calculateSmsSegmentInfo("")) }
      val deliveryReports = settings.value.deliveryReportsEnabled
      val result = smsRepository.sendMessage(address, body, deliveryReports)
      if (result.isFailure) {
        _uiMessages.tryEmit(
          result.exceptionOrNull()?.message ?: "Échec de l'envoi du SMS"
        )
      }
      val resolvedThreadId =
        if (current.threadId > 0L) current.threadId
        else smsRepository.resolveThreadIdForAddress(address)
      val msgs = smsRepository.loadMessagesForThread(resolvedThreadId, address)
      _activeThread.update {
        it.copy(threadId = resolvedThreadId, messages = msgs, isSending = false)
      }
      refreshInbox()
    }
  }

  fun markConversationRead(threadId: Long, address: String) {
    viewModelScope.launch {
      when (val outcome = smsRepository.markThreadAsRead(threadId, address)) {
        MutationOutcome.Success -> refreshInbox()
        MutationOutcome.DefaultAppRequired ->
          _uiMessages.tryEmit(getApplication<Application>().getString(R.string.default_app_required_for_modify))
        is MutationOutcome.Error -> _uiMessages.tryEmit(outcome.message)
      }
    }
  }

  fun deleteConversation(threadId: Long, onDeleted: (() -> Unit)? = null) {
    viewModelScope.launch {
      when (val outcome = smsRepository.deleteThread(threadId)) {
        MutationOutcome.Success -> {
          refreshInbox()
          onDeleted?.invoke()
        }
        MutationOutcome.DefaultAppRequired ->
          _uiMessages.tryEmit(getApplication<Application>().getString(R.string.default_app_required_for_modify))
        is MutationOutcome.Error -> _uiMessages.tryEmit(outcome.message)
      }
    }
  }

  fun deleteMessage(messageId: Long) {
    viewModelScope.launch {
      when (val outcome = smsRepository.deleteMessage(messageId)) {
        MutationOutcome.Success -> {
          refreshActiveThreadIfOpen()
          refreshInbox()
        }
        MutationOutcome.DefaultAppRequired ->
          _uiMessages.tryEmit(getApplication<Application>().getString(R.string.default_app_required_for_modify))
        is MutationOutcome.Error -> _uiMessages.tryEmit(outcome.message)
      }
    }
  }

  fun updateContactSearch(query: String) {
    _contactSearchQuery.value = query
    loadContacts(query)
  }

  private fun loadContacts(query: String) {
    viewModelScope.launch {
      _contacts.value = smsRepository.searchContacts(query)
    }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
  }

  fun setDeliveryReportsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setDeliveryReportsEnabled(enabled) }
  }
}
