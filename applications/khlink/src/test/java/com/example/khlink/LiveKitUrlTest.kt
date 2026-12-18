package com.example.khlink

import com.example.khlink.feature.calls.normalizeLiveKitUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveKitUrlTest {

    @Test
    fun httpBecomesWs() {
        assertEquals(
            "ws://192.168.31.15:7880",
            normalizeLiveKitUrl("http://192.168.31.15:7880")
        )
    }

    @Test
    fun httpsBecomesWss() {
        assertEquals(
            "wss://livekit.example.com:8443",
            normalizeLiveKitUrl("https://livekit.example.com:8443")
        )
    }

    @Test
    fun trimsWhitespaceTrailingSlashAndKeepsPath() {
        assertEquals(
            "ws://localhost:7880/rtc",
            normalizeLiveKitUrl("  http://localhost:7880/rtc/  ")
        )
        assertEquals(
            "wss://example.com",
            normalizeLiveKitUrl("https://example.com/")
        )
    }

    @Test
    fun existingWebSocketUrlsAreUnchanged() {
        assertEquals(
            "ws://192.168.31.15:7880",
            normalizeLiveKitUrl("ws://192.168.31.15:7880")
        )
        assertEquals(
            "wss://livekit.example.com",
            normalizeLiveKitUrl("wss://livekit.example.com")
        )
    }

    @Test
    fun schemeMatchingIsCaseInsensitive() {
        assertEquals(
            "ws://example.com/path",
            normalizeLiveKitUrl("HTTP://example.com/path")
        )
        assertEquals(
            "wss://example.com/path",
            normalizeLiveKitUrl("HTTPS://example.com/path")
        )
    }
}
