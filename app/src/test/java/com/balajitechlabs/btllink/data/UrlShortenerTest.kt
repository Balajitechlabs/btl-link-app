package com.balajitechlabs.btllink.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlShortenerTest {

    @Test
    fun expirationPresetsMatchWorkerOptions() {
        assertEquals(listOf("24h", "48h", "7d", "once"), UrlShortener.Expiration.entries.map { it.key })
    }

    @Test
    fun extractFirstUrlFindsLinkInsideSharedText() {
        assertEquals(
            "https://example.com/path?a=1",
            UrlShortener.extractFirstUrl("Check this out: https://example.com/path?a=1!"),
        )
        assertNull(UrlShortener.extractFirstUrl("just plain words"))
    }

    @Test
    fun extractValidatedHttpUrlEnforcesSchemeLengthAndControlChars() {
        assertEquals(
            "https://example.com/page?x=1",
            UrlShortener.extractValidatedHttpUrl("https://example.com/page?x=1"),
        )
        assertEquals(
            "http://example.com",
            UrlShortener.extractValidatedHttpUrl("http://example.com"),
        )
        assertNull(UrlShortener.extractValidatedHttpUrl("example.com"))
        assertNull(UrlShortener.extractValidatedHttpUrl("javascript:alert(1)"))
        assertNull(UrlShortener.extractValidatedHttpUrl("file:///etc/passwd"))
        assertNull(UrlShortener.extractValidatedHttpUrl("https://example.com/\nfoo"))
        assertNull(
            UrlShortener.extractValidatedHttpUrl("https://example.com/" + "a".repeat(2050)),
        )
    }

    @Test
    fun aliasValidationAllowsWorkerCharset() {
        assertTrue(UrlShortener.isValidAliasFormat("my-link_01"))
        assertFalse(UrlShortener.isValidAliasFormat(""))
        assertFalse(UrlShortener.isValidAliasFormat("bad slug"))
        assertFalse(UrlShortener.isValidAliasFormat("a".repeat(33)))
    }

    @Test
    fun serverExpiredOverridesFutureTimer() {
        val now = 1_000_000L
        val item = UrlShortener.ShortLinkHistoryItem(
            originalUrl = "https://example.com",
            shortUrl = "https://btl.dpdns.org/abc",
            slug = "abc",
            expirationKey = "once",
            createdAt = now,
            expiresAt = now + 86_400_000L,
            isOneTime = true,
            isServerExpired = true,
        )
        assertTrue(item.isExpired(now))
    }

    @Test
    fun historyJsonRoundTripPreservesFields() {
        val original = listOf(
            UrlShortener.ShortLinkHistoryItem(
                id = "id-1",
                originalUrl = "https://example.com",
                shortUrl = "https://btl.dpdns.org/test",
                slug = "test",
                deleteToken = "tok-123",
                expirationKey = "once",
                createdAt = 1000L,
                expiresAt = 2000L,
                isOneTime = true,
                isPasswordProtected = true,
                isServerExpired = true,
            ),
        )
        val parsed = UrlShortener.parseHistoryJson(UrlShortener.serializeHistoryToJson(original))
        assertEquals(1, parsed.size)
        assertEquals("tok-123", parsed[0].deleteToken)
        assertTrue(parsed[0].isOneTime)
        assertTrue(parsed[0].isPasswordProtected)
        assertTrue(parsed[0].isServerExpired)
    }

    @Test
    fun supportedDomainsIncludeFirstPartyAndIsGdFamily() {
        assertTrue(UrlShortener.DEFAULT_DOMAIN in UrlShortener.SUPPORTED_DOMAINS)
        assertTrue(UrlShortener.ISGD_DOMAIN in UrlShortener.SUPPORTED_DOMAINS)
        assertTrue(UrlShortener.VGD_DOMAIN in UrlShortener.SUPPORTED_DOMAINS)
    }

    @Test
    fun thirdPartyDomainCheckMatchesOnlyExactHosts() {
        assertTrue(UrlShortener.isThirdPartyDomain("https://is.gd"))
        assertTrue(UrlShortener.isThirdPartyDomain("https://V.GD/"))
        assertTrue(UrlShortener.isThirdPartyDomain("https://is.gd/abcde"))
        assertFalse(UrlShortener.isThirdPartyDomain("https://btl.dpdns.org"))
        assertFalse(UrlShortener.isThirdPartyDomain("https://s-url.devs.dev"))
        assertFalse(UrlShortener.isThirdPartyDomain("https://evil-is.gd"))
        assertFalse(UrlShortener.isThirdPartyDomain("https://is.gd.evil.com"))
    }

    @Test
    fun blockedShortenerTargetsPreventChaining() {
        assertTrue(UrlShortener.isBlockedShortenerTarget("https://is.gd/abc12"))
        assertTrue(UrlShortener.isBlockedShortenerTarget("https://v.gd/abc12"))
        assertTrue(UrlShortener.isBlockedShortenerTarget("https://btl.dpdns.org/abc"))
        assertTrue(UrlShortener.isBlockedShortenerTarget("https://sub.bit.ly/abc"))
        assertTrue(UrlShortener.isBlockedShortenerTarget("https://tinyurl.com/test"))
        assertFalse(UrlShortener.isBlockedShortenerTarget("https://example.com/path"))
        assertFalse(UrlShortener.isBlockedShortenerTarget("https://github.com/balajitechlabs"))
    }

    @Test
    fun canDeleteRemotelyExcludesThirdPartyExpiredAndTokenlessLinks() {
        val now = 1_000_000L
        val activeBtl = UrlShortener.ShortLinkHistoryItem(
            originalUrl = "https://example.com",
            shortUrl = "https://btl.dpdns.org/abc",
            slug = "abc",
            deleteToken = "tok-1",
            expirationKey = "24h",
            createdAt = now,
            expiresAt = now + 86_400_000L,
        )
        val thirdParty = activeBtl.copy(
            shortUrl = "https://is.gd/abcde",
            slug = "abcde",
            expirationKey = "permanent",
            expiresAt = 0L,
        )
        val vgd = thirdParty.copy(shortUrl = "https://v.gd/abcde")
        val expiredBtl = activeBtl.copy(expiresAt = now - 1_000L)
        val noTokenBtl = activeBtl.copy(deleteToken = "")

        assertTrue(UrlShortener.canDeleteRemotely(activeBtl, now))
        assertFalse(UrlShortener.canDeleteRemotely(thirdParty, now))
        assertFalse(UrlShortener.canDeleteRemotely(vgd, now))
        assertFalse(UrlShortener.canDeleteRemotely(expiredBtl, now))
        assertFalse(UrlShortener.canDeleteRemotely(noTokenBtl, now))
    }

    @Test
    fun pruneHourlyTimestampsKeepsOnlyRollingHourWindow() {
        val now = 10_000_000L
        val timestamps = listOf(
            now - 3_600_001L, // expired (>1h)
            now - 3_600_000L, // exact boundary (excluded)
            now - 3_599_999L, // kept
            now - 60_000L,    // kept
            now + 5_000L,     // future (excluded)
            now,              // kept
        )
        assertEquals(
            listOf(now - 3_599_999L, now - 60_000L, now),
            UrlShortener.pruneHourlyTimestamps(timestamps, now),
        )
    }

    @Test
    fun formatDisplayUrlStripsHttpAndHttpsSchemes() {
        assertEquals("btl.dpdns.org/abc", UrlShortener.formatDisplayUrl("https://btl.dpdns.org/abc"))
        assertEquals("is.gd/xyz12", UrlShortener.formatDisplayUrl("https://is.gd/xyz12"))
        assertEquals("example.com/a", UrlShortener.formatDisplayUrl("http://example.com/a"))
        assertEquals("s-url.devs.dev/hi", UrlShortener.formatDisplayUrl("  https://s-url.devs.dev/hi  "))
    }

    @Test
    fun thirdPartyAliasFollowsIsGdRules() {
        assertTrue(UrlShortener.isValidThirdPartyAlias("my_link_1"))
        assertFalse(UrlShortener.isValidThirdPartyAlias("abcd")) // too short (<5)
        assertFalse(UrlShortener.isValidThirdPartyAlias("my-link")) // hyphen disallowed
        assertFalse(UrlShortener.isValidThirdPartyAlias("a".repeat(31))) // too long (>30)
    }
}
