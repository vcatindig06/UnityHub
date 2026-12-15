package com.unityhub.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChurchContactActionRulesTest {
    @Test
    fun phoneTargetUsesDialerAndNormalizesSeparators() {
        val target = ChurchContactActionRules.phoneTarget("+63 (917) 555-0123")

        assertEquals("android.intent.action.DIAL", target?.intentAction)
        assertEquals("tel:+639175550123", target?.uri)
        assertEquals("Call", target?.label)
    }

    @Test
    fun phoneTargetRejectsUnsupportedCharactersAndShortValues() {
        assertNull(ChurchContactActionRules.phoneTarget("123"))
        assertNull(ChurchContactActionRules.phoneTarget("123456"))
        assertEquals("tel:1234567", ChurchContactActionRules.phoneTarget("1234567")?.uri)
        assertNull(ChurchContactActionRules.phoneTarget("1234567890123456"))
        assertNull(ChurchContactActionRules.phoneTarget("123;456"))
        assertNull(ChurchContactActionRules.phoneTarget("++639175550123"))
    }

    @Test
    fun emailTargetUsesMailHandlerAndRejectsMalformedAddresses() {
        val target = ChurchContactActionRules.emailTarget("hello@unityhub.example")

        assertEquals("android.intent.action.SENDTO", target?.intentAction)
        assertTrue(target?.uri?.startsWith("mailto:") == true)
        assertNull(ChurchContactActionRules.emailTarget("hello.example"))
        assertNull(ChurchContactActionRules.emailTarget("hello @example.com"))
    }

    @Test
    fun websiteTargetAddsHttpsAndAllowsOnlyHttpSchemes() {
        val target = ChurchContactActionRules.websiteTarget("www.unityhub.example/about")

        assertEquals("android.intent.action.VIEW", target?.intentAction)
        assertEquals("https://www.unityhub.example/about", target?.uri)
        assertEquals("http://unityhub.example", ChurchContactActionRules.websiteTarget("http://unityhub.example")?.uri)
        assertNull(ChurchContactActionRules.websiteTarget("javascript:alert(1)"))
        assertNull(ChurchContactActionRules.websiteTarget("file:///etc/passwd"))
        assertNull(ChurchContactActionRules.websiteTarget("https://user:pass@unityhub.example"))
    }

    @Test
    fun mapTargetEncodesAddressForGeoSearch() {
        val target = ChurchContactActionRules.mapTarget("Unit 4, Makati City")

        assertEquals("android.intent.action.VIEW", target?.intentAction)
        assertEquals("geo:0,0?q=Unit%204%2C%20Makati%20City", target?.uri)
        assertNull(ChurchContactActionRules.mapTarget("  "))
    }

    @Test
    fun customContactsOnlyAcceptKnownSafeTypes() {
        assertEquals("Call", ChurchContactActionRules.contactTarget("phone", "09175550123")?.label)
        assertEquals("Email", ChurchContactActionRules.contactTarget("email", "hello@unityhub.example")?.label)
        assertEquals("Open link", ChurchContactActionRules.contactTarget("website", "unityhub.example")?.label)
        assertNull(ChurchContactActionRules.contactTarget("intent", "intent://unsafe"))
    }
}
