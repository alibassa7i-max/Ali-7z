package com.example

import android.content.Intent
import android.provider.Telephony
import com.example.sms.SmsUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SmsUtilsTest {

  @Test
  fun `addressesMatch handles formatting and country prefix differences`() {
    assertTrue(SmsUtils.addressesMatch("+33 6 12 34 56 78", "0612345678"))
    assertTrue(SmsUtils.addressesMatch("06-12-34-56-78", "06 12 34 56 78"))
    assertTrue(SmsUtils.addressesMatch("LaPoste", "laposte"))
    assertFalse(SmsUtils.addressesMatch("+33612345678", "+33699887766"))
    assertFalse(SmsUtils.addressesMatch("BANK", "INFO"))
  }

  @Test
  fun `extractAddressFromSmsUri parses sms and smsto URIs`() {
    assertEquals("+33612345678", SmsUtils.extractAddressFromSmsUri("smsto:+33612345678"))
    assertEquals("0612345678", SmsUtils.extractAddressFromSmsUri("sms:0612345678?body=Bonjour"))
    assertNull(SmsUtils.extractAddressFromSmsUri("smsto:"))
    assertNull(SmsUtils.extractAddressFromSmsUri(null))
  }

  @Test
  fun `calculateSmsSegmentInfo counts single and multi-part messages`() {
    val shortInfo = SmsUtils.calculateSmsSegmentInfo("Bonjour !")
    assertEquals(1, shortInfo.segmentCount)

    val longBody = "a".repeat(200)
    val longInfo = SmsUtils.calculateSmsSegmentInfo(longBody)
    assertEquals(2, longInfo.segmentCount)
  }

  @Test
  fun `initialsFor computes clean initials`() {
    assertEquals("CL", SmsUtils.initialsFor("Camille Laurent"))
    assertEquals("36", SmsUtils.initialsFor("36123"))
    assertEquals("?", SmsUtils.initialsFor("   "))
  }

  @Test
  fun `parseIncomingSmsIntent returns empty for non-pdu intent`() {
    val emptyIntent = Intent(Telephony.Sms.Intents.SMS_RECEIVED_ACTION)
    assertTrue(SmsUtils.parseIncomingSmsIntent(emptyIntent).isEmpty())
  }
}
