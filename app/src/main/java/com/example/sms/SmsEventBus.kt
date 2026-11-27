package com.example.sms

import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsMessageItem
import com.example.data.model.SmsMessageType
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface SmsEvent {
  data class IncomingReceived(val address: String, val body: String, val timestamp: Long) : SmsEvent
  data object ProviderChanged : SmsEvent
  data class OutgoingStatusChanged(
    val localTempId: Long,
    val type: SmsMessageType,
    val deliveryStatus: SmsDeliveryStatus,
  ) : SmsEvent
}

object SmsEventBus {

  private val _events = MutableSharedFlow<SmsEvent>(extraBufferCapacity = 32)
  val events: SharedFlow<SmsEvent> = _events.asSharedFlow()

  private val localIdGenerator = AtomicLong(-1000L)
  private val transientMessages = CopyOnWriteArrayList<SmsMessageItem>()

  @Volatile var activeThreadId: Long? = null
  @Volatile var activeAddress: String? = null

  fun isThreadActive(threadId: Long?, address: String?): Boolean {
    val openThread = activeThreadId
    if (threadId != null && threadId > 0L && openThread != null && threadId == openThread) {
      return true
    }
    val openAddress = activeAddress
    if (!address.isNullOrBlank() && !openAddress.isNullOrBlank()) {
      return SmsUtils.addressesMatch(address, openAddress)
    }
    return false
  }

  fun nextLocalTempId(): Long = localIdGenerator.decrementAndGet()

  fun addTransientMessage(item: SmsMessageItem) {
    transientMessages.add(item)
    // Cap size defensively
    while (transientMessages.size > 50) {
      transientMessages.removeAt(0)
    }
  }

  fun updateTransientMessageStatus(
    localId: Long,
    type: SmsMessageType,
    deliveryStatus: SmsDeliveryStatus,
  ) {
    for (i in transientMessages.indices) {
      val current = transientMessages[i]
      if (current.id == localId) {
        transientMessages[i] =
          current.copy(type = type, deliveryStatus = deliveryStatus, isLocalPending = false)
      }
    }
    _events.tryEmit(SmsEvent.OutgoingStatusChanged(localId, type, deliveryStatus))
  }

  fun getTransientMessages(): List<SmsMessageItem> {
    val cutoff = System.currentTimeMillis() - 120_000L
    transientMessages.removeAll { it.timestamp < cutoff }
    return transientMessages.toList()
  }

  fun removeMatchingTransient(address: String, body: String, timestamp: Long) {
    transientMessages.removeAll { item ->
      SmsUtils.addressesMatch(item.address, address) &&
        item.body == body &&
        kotlin.math.abs(item.timestamp - timestamp) < 60_000L
    }
  }

  fun emitIncoming(address: String, body: String, timestamp: Long) {
    _events.tryEmit(SmsEvent.IncomingReceived(address, body, timestamp))
  }

  fun emitProviderChanged() {
    _events.tryEmit(SmsEvent.ProviderChanged)
  }
}
