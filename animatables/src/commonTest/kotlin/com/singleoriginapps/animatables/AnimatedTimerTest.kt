package com.singleoriginapps.animatables

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AnimatedTimerTest {
    @Test
    fun elapsedTimeRetainsHoursAcrossDayBoundaries() {
        assertEquals("00:00", timerText(0))
        assertEquals("00:59", timerText(59))
        assertEquals("01:00", timerText(60))
        assertEquals("59:59", timerText(3599))
        assertEquals("1:00:00", timerText(3600))
        assertEquals("25:01:02", timerText(90062))
        assertFailsWith<IllegalArgumentException> { timerText(-1) }
    }
}
