package com.golivealarm.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KickSlugParserTest {

    @Test
    fun plainNameIsAccepted() {
        assertEquals("chinnzz", KickSlugParser.parse("chinnzz"))
    }

    @Test
    fun plainNameIsLowercasedAndTrimmed() {
        assertEquals("chinnzz", KickSlugParser.parse("  Chinnzz  "))
    }

    @Test
    fun fullLinkWithHttpsIsAccepted() {
        assertEquals("chinnzz", KickSlugParser.parse("https://kick.com/chinnzz"))
    }

    @Test
    fun linkWithoutSchemeIsAccepted() {
        assertEquals("chinnzz", KickSlugParser.parse("kick.com/chinnzz"))
    }

    @Test
    fun linkWithWwwAndTrailingSlashIsAccepted() {
        assertEquals("chinnzz", KickSlugParser.parse("https://www.kick.com/chinnzz/"))
    }

    @Test
    fun linkWithQueryIsAccepted() {
        assertEquals("chinnzz", KickSlugParser.parse("https://kick.com/chinnzz?tab=about"))
    }

    @Test
    fun nameWithUnderscoreAndDigitsIsAccepted() {
        assertEquals("peak_tv99", KickSlugParser.parse("peak_tv99"))
    }

    @Test
    fun emptyInputIsRejected() {
        assertNull(KickSlugParser.parse(""))
        assertNull(KickSlugParser.parse("   "))
        assertNull(KickSlugParser.parse(null))
    }

    @Test
    fun bareKickDomainIsRejected() {
        assertNull(KickSlugParser.parse("https://kick.com"))
        assertNull(KickSlugParser.parse("kick.com"))
        assertNull(KickSlugParser.parse("kick.com/"))
    }

    @Test
    fun invalidCharactersAreRejected() {
        assertNull(KickSlugParser.parse("not a name"))
        assertNull(KickSlugParser.parse("bad-name!"))
        assertNull(KickSlugParser.parse("kick.com/chinnzz/clips"))
    }

    @Test
    fun tooShortOrTooLongIsRejected() {
        assertNull(KickSlugParser.parse("ab"))
        assertNull(KickSlugParser.parse("a".repeat(26)))
    }
}
