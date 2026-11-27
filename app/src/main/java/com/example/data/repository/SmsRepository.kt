package com.example.data.repository

import android.Manifest
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.model.ContactItem
import com.example.data.model.ContactLookupResult
import com.example.data.model.ConversationSummary
import com.example.data.model.SmsDeliveryStatus
import com.example.data.model.SmsMessageItem
import com.example.data.model.SmsMessageType
import com.example.sms.SmsEvent
import com.example.sms.SmsEventBus
import com.example.sms.SmsSender
import com.example.sms.SmsUtils
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext

sealed interface MutationOutcome {
  data object Success : MutationOutcome
  data object DefaultAppRequired : MutationOutcome
  data class Error(val message: String) : MutationOutcome
}

class SmsRepository(private val context: Context) {

  private val contactCache = ConcurrentHashMap<String, ContactLookupResult>()

  fun hasReadSmsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
      PackageManager.PERMISSION_GRANTED

  fun hasReceiveSmsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
      PackageManager.PERMISSION_GRANTED

  fun hasSendSmsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
      PackageManager.PERMISSION_GRANTED

  fun hasReadContactsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED

  fun observeSmsChanges(): Flow<Unit> {
    val providerFlow = callbackFlow {
      val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
          override fun onChange(selfChange: Boolean) {
            trySend(Unit)
          }
        }
      try {
        context.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
      } catch (_: SecurityException) {
        // Permission not granted yet; SmsEventBus still triggers refreshes after grant.
      }
      awaitClose {
        try {
          context.contentResolver.unregisterContentObserver(observer)
        } catch (_: Exception) {
        }
      }
    }

    val busFlow = callbackFlow {
      SmsEventBus.events.collect { event ->
        when (event) {
          is SmsEvent.IncomingReceived,
          SmsEvent.ProviderChanged,
          is SmsEvent.OutgoingStatusChanged -> trySend(Unit)
        }
      }
    }

    return merge(providerFlow, busFlow)
  }

  suspend fun loadConversations(): List<ConversationSummary> =
    withContext(Dispatchers.IO) {
      if (!hasReadSmsPermission()) return@withContext emptyList()

      val allMessages = queryAllSmsMessages()
      val mergedMessages = mergeWithTransientMessages(allMessages)

      // Group by threadId if > 0, else by normalized address key
      val grouped = linkedMapOf<String, MutableList<SmsMessageItem>>()
      for (msg in mergedMessages) {
        val groupKey =
          if (msg.threadId > 0L) "t:${msg.threadId}" else "a:${SmsUtils.normalizeAddressKey(msg.address)}"
        grouped.getOrPut(groupKey) { mutableListOf() }.add(msg)
      }

      // Merge any address-keyed transient group into an existing thread group if address matches
      val threadEntries = grouped.filterKeys { it.startsWith("t:") }.toMutableMap()
      val addressOnlyEntries = grouped.filterKeys { it.startsWith("a:") }
      for ((_, addrList) in addressOnlyEntries) {
        val sampleAddr = addrList.firstOrNull()?.address ?: continue
        val matchingThreadKey =
          threadEntries.entries.firstOrNull { (_, msgs) ->
            msgs.any { SmsUtils.addressesMatch(it.address, sampleAddr) }
          }?.key
        if (matchingThreadKey != null) {
          threadEntries[matchingThreadKey]?.addAll(addrList)
        } else {
          threadEntries["a:${SmsUtils.normalizeAddressKey(sampleAddr)}"] = addrList.toMutableList()
        }
      }

      threadEntries.values
        .mapNotNull { msgs ->
          val sorted = msgs.sortedByDescending { it.timestamp }
          val latest = sorted.firstOrNull() ?: return@mapNotNull null
          val address = sorted.firstOrNull { it.address.isNotBlank() }?.address ?: "Inconnu"
          val contact = lookupContact(address)
          val unreadCount = sorted.count { it.type == SmsMessageType.INBOX && !it.isRead }
          val resolvedThreadId = sorted.firstOrNull { it.threadId > 0L }?.threadId ?: 0L

          ConversationSummary(
            threadId = resolvedThreadId,
            address = address,
            displayName = contact.displayName,
            photoUri = contact.photoUri,
            snippet = latest.body,
            timestamp = latest.timestamp,
            unreadCount = unreadCount,
            messageCount = sorted.size,
            lastMessageIsOutgoing = latest.isOutgoing,
          )
        }
        .sortedByDescending { it.timestamp }
    }

  suspend fun loadMessagesForThread(threadId: Long, address: String): List<SmsMessageItem> =
    withContext(Dispatchers.IO) {
      if (!hasReadSmsPermission()) return@withContext emptyList()

      val dbMessages =
        if (threadId > 0L) {
          querySmsMessages(
            selection = "${Telephony.Sms.THREAD_ID} = ?",
            selectionArgs = arrayOf(threadId.toString()),
            sortOrder = "${Telephony.Sms.DATE} ASC",
          )
        } else if (address.isNotBlank()) {
          queryAllSmsMessages()
            .filter { SmsUtils.addressesMatch(it.address, address) }
            .sortedBy { it.timestamp }
        } else {
          emptyList()
        }

      val relevantTransient =
        SmsEventBus.getTransientMessages().filter { transient ->
          val matchesThread = threadId > 0L && transient.threadId == threadId
          val matchesAddr = address.isNotBlank() && SmsUtils.addressesMatch(transient.address, address)
          val alreadyInDb =
            dbMessages.any { db ->
              SmsUtils.addressesMatch(db.address, transient.address) &&
                db.body == transient.body &&
                kotlin.math.abs(db.timestamp - transient.timestamp) < 60_000L
            }
          if (alreadyInDb) {
            SmsEventBus.removeMatchingTransient(transient.address, transient.body, transient.timestamp)
            false
          } else {
            matchesThread || matchesAddr
          }
        }

      (dbMessages + relevantTransient).sortedBy { it.timestamp }
    }

  suspend fun resolveThreadIdForAddress(address: String): Long =
    withContext(Dispatchers.IO) {
      if (!hasReadSmsPermission() || address.isBlank()) return@withContext 0L
      val matching = queryAllSmsMessages().firstOrNull { SmsUtils.addressesMatch(it.address, address) }
      if (matching != null && matching.threadId > 0L) return@withContext matching.threadId
      try {
        Telephony.Threads.getOrCreateThreadId(context, address)
      } catch (_: Exception) {
        0L
      }
    }

  suspend fun markThreadAsRead(threadId: Long, address: String): MutationOutcome =
    withContext(Dispatchers.IO) {
      if (!SmsUtils.isDefaultSmsApp(context)) {
        return@withContext MutationOutcome.DefaultAppRequired
      }
      try {
        val values = ContentValues().apply {
          put(Telephony.Sms.READ, 1)
          put(Telephony.Sms.SEEN, 1)
        }
        if (threadId > 0L) {
          context.contentResolver.update(
            Telephony.Sms.CONTENT_URI,
            values,
            "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
            arrayOf(threadId.toString()),
          )
        } else if (address.isNotBlank()) {
          context.contentResolver.update(
            Telephony.Sms.CONTENT_URI,
            values,
            "${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.READ} = 0",
            arrayOf(address),
          )
        }
        SmsEventBus.emitProviderChanged()
        MutationOutcome.Success
      } catch (e: Exception) {
        MutationOutcome.Error(e.message ?: "Impossible de marquer comme lu")
      }
    }

  suspend fun deleteThread(threadId: Long): MutationOutcome =
    withContext(Dispatchers.IO) {
      if (!SmsUtils.isDefaultSmsApp(context)) {
        return@withContext MutationOutcome.DefaultAppRequired
      }
      if (threadId <= 0L) return@withContext MutationOutcome.Error("Conversation introuvable")
      try {
        context.contentResolver.delete(
          Telephony.Sms.CONTENT_URI,
          "${Telephony.Sms.THREAD_ID} = ?",
          arrayOf(threadId.toString()),
        )
        SmsEventBus.emitProviderChanged()
        MutationOutcome.Success
      } catch (e: Exception) {
        MutationOutcome.Error(e.message ?: "Erreur lors de la suppression")
      }
    }

  suspend fun deleteMessage(messageId: Long): MutationOutcome =
    withContext(Dispatchers.IO) {
      if (!SmsUtils.isDefaultSmsApp(context)) {
        return@withContext MutationOutcome.DefaultAppRequired
      }
      if (messageId <= 0L) return@withContext MutationOutcome.Error("Message introuvable")
      try {
        context.contentResolver.delete(
          Uri.withAppendedPath(Telephony.Sms.CONTENT_URI, messageId.toString()),
          null,
          null,
        )
        SmsEventBus.emitProviderChanged()
        MutationOutcome.Success
      } catch (e: Exception) {
        MutationOutcome.Error(e.message ?: "Erreur lors de la suppression du message")
      }
    }

  suspend fun sendMessage(
    address: String,
    body: String,
    deliveryReportsEnabled: Boolean,
  ): Result<SmsMessageItem> =
    withContext(Dispatchers.IO) {
      SmsSender.sendSms(context, address, body, deliveryReportsEnabled)
    }

  suspend fun searchContacts(query: String): List<ContactItem> =
    withContext(Dispatchers.IO) {
      if (!hasReadContactsPermission()) return@withContext emptyList()
      val results = mutableListOf<ContactItem>()
      val seenKeys = HashSet<String>()
      val projection =
        arrayOf(
          ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
          ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
          ContactsContract.CommonDataKinds.Phone.NUMBER,
          ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
      val trimmed = query.trim()
      val selection =
        if (trimmed.isNotEmpty()) {
          "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        } else null
      val selectionArgs =
        if (trimmed.isNotEmpty()) arrayOf("%$trimmed%", "%$trimmed%") else null

      try {
        context.contentResolver
          .query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx =
              cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIdx =
              cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)

            while (cursor.moveToNext() && results.size < 80) {
              val id = cursor.getLong(idIdx)
              val name = cursor.getString(nameIdx)?.trim().orEmpty()
              val number = cursor.getString(numIdx)?.trim().orEmpty()
              if (number.isEmpty()) continue
              val dedupKey = "${SmsUtils.normalizeAddressKey(number)}|$name"
              if (!seenKeys.add(dedupKey)) continue
              results.add(
                ContactItem(
                  id = id,
                  name = name.ifEmpty { number },
                  phoneNumber = number,
                  photoUri = cursor.getString(photoIdx),
                )
              )
            }
          }
      } catch (_: Exception) {
      }
      results
    }

  fun lookupContact(address: String): ContactLookupResult {
    if (address.isBlank()) return ContactLookupResult("Inconnu", null)
    val cacheKey = SmsUtils.normalizeAddressKey(address)
    contactCache[cacheKey]?.let { return it }

    val resolved = resolveContactFromSystem(context.contentResolver, address, hasReadContactsPermission())
    if (hasReadContactsPermission()) {
      contactCache[cacheKey] = resolved
    }
    return resolved
  }

  fun clearContactCache() {
    contactCache.clear()
  }

  private fun queryAllSmsMessages(): List<SmsMessageItem> {
    return querySmsMessages(
      selection = null,
      selectionArgs = null,
      sortOrder = "${Telephony.Sms.DATE} DESC",
    )
  }

  private fun querySmsMessages(
    selection: String?,
    selectionArgs: Array<String>?,
    sortOrder: String,
  ): List<SmsMessageItem> {
    val list = mutableListOf<SmsMessageItem>()
    val projection =
      arrayOf(
        Telephony.Sms._ID,
        Telephony.Sms.THREAD_ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ,
        Telephony.Sms.STATUS,
      )
    try {
      context.contentResolver
        .query(Telephony.Sms.CONTENT_URI, projection, selection, selectionArgs, sortOrder)
        ?.use { cursor ->
          val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
          val threadIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
          val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
          val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
          val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
          val typeIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
          val readIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
          val statusIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.STATUS)

          while (cursor.moveToNext()) {
            val typeInt = cursor.getInt(typeIdx)
            val statusInt = cursor.getInt(statusIdx)
            list.add(
              SmsMessageItem(
                id = cursor.getLong(idIdx),
                threadId = cursor.getLong(threadIdx),
                address = cursor.getString(addrIdx).orEmpty(),
                body = cursor.getString(bodyIdx).orEmpty(),
                timestamp = cursor.getLong(dateIdx),
                type = mapSmsType(typeInt),
                isRead = cursor.getInt(readIdx) == 1,
                deliveryStatus = mapDeliveryStatus(statusInt),
                isLocalPending = false,
              )
            )
          }
        }
    } catch (_: Exception) {
    }
    return list
  }

  private fun mergeWithTransientMessages(dbMessages: List<SmsMessageItem>): List<SmsMessageItem> {
    val transients = SmsEventBus.getTransientMessages()
    if (transients.isEmpty()) return dbMessages
    val result = dbMessages.toMutableList()
    for (transient in transients) {
      val existsInDb =
        dbMessages.any { db ->
          SmsUtils.addressesMatch(db.address, transient.address) &&
            db.body == transient.body &&
            kotlin.math.abs(db.timestamp - transient.timestamp) < 60_000L
        }
      if (existsInDb) {
        SmsEventBus.removeMatchingTransient(transient.address, transient.body, transient.timestamp)
      } else {
        result.add(transient)
      }
    }
    return result
  }

  companion object {
    fun resolveContactFromSystem(
      contentResolver: ContentResolver,
      address: String,
      hasContactsPermission: Boolean,
    ): ContactLookupResult {
      if (!hasContactsPermission || address.isBlank()) {
        return ContactLookupResult(displayName = address.ifBlank { "Inconnu" }, photoUri = null)
      }
      return try {
        val lookupUri =
          Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        contentResolver
          .query(
            lookupUri,
            arrayOf(
              ContactsContract.PhoneLookup.DISPLAY_NAME,
              ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
            ),
            null,
            null,
            null,
          )
          ?.use { cursor ->
            if (cursor.moveToFirst()) {
              val name = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: address
              val photo = cursor.getString(1)
              ContactLookupResult(displayName = name, photoUri = photo)
            } else {
              ContactLookupResult(displayName = address, photoUri = null)
            }
          } ?: ContactLookupResult(displayName = address, photoUri = null)
      } catch (_: Exception) {
        ContactLookupResult(displayName = address, photoUri = null)
      }
    }

    fun mapSmsType(type: Int): SmsMessageType =
      when (type) {
        Telephony.Sms.MESSAGE_TYPE_INBOX -> SmsMessageType.INBOX
        Telephony.Sms.MESSAGE_TYPE_SENT -> SmsMessageType.SENT
        Telephony.Sms.MESSAGE_TYPE_OUTBOX -> SmsMessageType.OUTBOX
        Telephony.Sms.MESSAGE_TYPE_FAILED -> SmsMessageType.FAILED
        Telephony.Sms.MESSAGE_TYPE_QUEUED -> SmsMessageType.QUEUED
        else -> SmsMessageType.INBOX
      }

    fun mapDeliveryStatus(status: Int): SmsDeliveryStatus =
      when (status) {
        Telephony.Sms.STATUS_COMPLETE -> SmsDeliveryStatus.COMPLETE
        Telephony.Sms.STATUS_PENDING -> SmsDeliveryStatus.PENDING
        Telephony.Sms.STATUS_FAILED -> SmsDeliveryStatus.FAILED
        else -> SmsDeliveryStatus.NONE
      }
  }
}
