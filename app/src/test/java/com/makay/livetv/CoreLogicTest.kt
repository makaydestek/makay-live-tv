package com.makay.livetv

import com.makay.livetv.domain.model.Channel
import com.makay.livetv.domain.model.ChannelType
import com.makay.livetv.domain.model.TimerEntry
import com.makay.livetv.domain.model.TimerStatus
import com.makay.livetv.domain.model.TimerType
import com.makay.livetv.timer.TimerCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerCodecTest {

    @Test
    fun encodeDecodeRoundTrip() {
        val timers = listOf(
            TimerEntry(
                id = 1, channelId = 100, channelNumber = "1", channelName = "Kanal 1",
                inputId = "input1", programId = 10L, programTitle = "Program A",
                startUtcMillis = 1000, endUtcMillis = 2000, type = TimerType.REMIND,
                repeatWeekly = false, status = TimerStatus.SCHEDULED,
            ),
            TimerEntry(
                id = 2, channelId = 200, channelNumber = "2", channelName = "Kanal 2",
                inputId = "input2", programId = null, programTitle = "Program B",
                startUtcMillis = 3000, endUtcMillis = 4000, type = TimerType.RECORD,
                repeatWeekly = true, status = TimerStatus.SCHEDULED,
            ),
        )
        val encoded = TimerCodec.encode(timers)
        val decoded = TimerCodec.decode(encoded)
        assertEquals(timers.size, decoded.size)
        assertEquals(timers[0].id, decoded[0].id)
        assertEquals(timers[0].channelId, decoded[0].channelId)
        assertEquals(timers[0].programId, decoded[0].programId)
        assertEquals(timers[1].repeatWeekly, decoded[1].repeatWeekly)
        assertEquals(timers[1].type, decoded[1].type)
    }

    @Test
    fun emptyListRoundTrip() {
        val encoded = TimerCodec.encode(emptyList())
        val decoded = TimerCodec.decode(encoded)
        assertTrue(decoded.isEmpty())
    }

    @Test
    fun malformedLinesAreIgnored() {
        val raw = "garbage\n|bad|line\n"
        val decoded = TimerCodec.decode(raw)
        assertTrue(decoded.isEmpty())
    }

    @Test
    fun sanitizeReplacesPipeAndNewline() {
        val timers = listOf(
            TimerEntry(
                id = 1, channelId = 1, channelNumber = "1", channelName = "test|name",
                inputId = "in", programId = null, programTitle = "prog\ntitle",
                startUtcMillis = 1, endUtcMillis = 2, type = TimerType.REMIND,
            ),
        )
        val encoded = TimerCodec.encode(timers)
        val decoded = TimerCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals("test/name", decoded[0].channelName)
        assertEquals("prog title", decoded[0].programTitle)
    }
}

class ChannelModelTest {

    @Test
    fun sortKeyNumeric() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "7.2",
            displayName = "Kanal 7.2",
        )
        assertEquals(7.2, ch.sortKey, 0.001)
    }

    @Test
    fun sortKeyNonNumericReturnsMaxValue() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "ABC",
            displayName = "Kanal",
        )
        assertEquals(Double.MAX_VALUE, ch.sortKey, 0.001)
    }

    @Test
    fun isRadioWhenServiceTypeContainsRadio() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "1",
            displayName = "Radyo Kanal", type = ChannelType.TERRESTRIAL,
            serviceType = "DIGITAL RADIO", videoFormat = null,
        )
        assertTrue(ch.isRadio)
    }

    @Test
    fun isNotRadioWhenVideoFormatPresent() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "1",
            displayName = "TV Kanal", type = ChannelType.TERRESTRIAL,
            serviceType = "DIGITAL RADIO", videoFormat = "1080i",
        )
        assertFalse(ch.isRadio)
    }

    @Test
    fun isHdWhenNameContainsHd() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "1",
            displayName = "Kanal HD",
        )
        assertTrue(ch.isHd)
    }

    @Test
    fun isNotHdWhenNoHdIndicator() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "1",
            displayName = "Kanal",
        )
        assertFalse(ch.isHd)
    }

    @Test
    fun searchKeyContainsNumberAndName() {
        val ch = Channel(
            id = 1, inputId = "in", inputLabel = "DVB", displayNumber = "101",
            displayName = "Test Kanal",
        )
        assertTrue(ch.searchKey.contains("101"))
        assertTrue(ch.searchKey.contains("test kanal"))
    }
}

class TimeFormatTest {

    @Test
    fun durationFormatting() {
        val fmt = com.makay.livetv.util.TimeFormat
        assertEquals("", fmt.duration(0))
        assertEquals("< 1 dk", fmt.duration(30_000))
        assertEquals("45 dk", fmt.duration(45 * 60_000))
        assertEquals("1 sa 20 dk", fmt.duration(80 * 60_000))
        assertEquals("2 sa", fmt.duration(2 * 60 * 60_000))
    }

    @Test
    fun remainingTime() {
        val fmt = com.makay.livetv.util.TimeFormat
        val now = System.currentTimeMillis()
        assertEquals("", fmt.remaining(now - 1000, now))
        assertTrue(fmt.remaining(now + 60_000, now).contains("dk"))
    }

    @Test
    fun startOfDayUtc() {
        val fmt = com.makay.livetv.util.TimeFormat
        val today = fmt.startOfDayUtc(0)
        val tomorrow = fmt.startOfDayUtc(1)
        assertTrue(tomorrow > today)
        assertEquals(86_400_000L, tomorrow - today)
    }
}
