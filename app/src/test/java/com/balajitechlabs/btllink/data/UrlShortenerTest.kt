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
}
