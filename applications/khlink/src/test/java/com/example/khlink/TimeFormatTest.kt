package com.example.khlink

import com.example.khlink.core.common.asChatTime
import com.example.khlink.core.common.asClock
import com.example.khlink.core.common.asDuration
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.common.initials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeFormatTest {

    @Test
    fun asDuration_formatsMinutesAndHours() {
        assertEquals("", (0 as Int?).asDuration())
        assertEquals("", null.asDuration())
        assertEquals("0:59", 59.asDuration())
        assertEquals("1:00", 60.asDuration())
        assertEquals("59:59", 3599.asDuration())
        assertEquals("1:00:00", 3600.asDuration())
        assertEquals("1:01:01", 3661.asDuration())
    }

    @Test
    fun initials_buildsUpToTwoLetters() {
        assertEquals("ИП", "Иван Петров".initials())
        assertEquals("UN", "user_name".initials())
        assertEquals("K", null.initials())
        assertEquals("K", "   ".initials())
    }

    @Test
    fun dateFunctions_handleInvalidValues() {
        assertEquals("", "not-a-date".asClock())
        assertEquals("", null.asClock())
        assertEquals("", "not-a-date".asChatTime())
        assertEquals("не в сети", "not-a-date".asLastSeen())
        assertEquals("не в сети", null.asLastSeen())
    }

    @Test
    fun asClock_parsesIsoDateTimeWithTimezone() {
        val original = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
            assertEquals("03:04", "2024-01-02T03:04:05.123Z".asClock())
            assertEquals("03:04", "2024-01-02T03:04:05+00:00".asClock())
        } finally {
            java.util.TimeZone.setDefault(original)
        }
    }

    @Test
    fun asChatTime_returnsNonEmptyForValidDate() {
        val formatted = "2024-05-15T12:30:00".asChatTime()
        assertTrue(formatted.isNotBlank())
    }
}
