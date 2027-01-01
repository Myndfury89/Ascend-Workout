package com.ascend.feature.workouts

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression coverage for the optional distance-set time parser (K10 / Pathways PR 9).
 * The parser must distinguish three states so the logger can store a positive time,
 * log distance-only, or keep the Add button disabled on bad input.
 */
class TimeInputParserTest {
    @Test
    fun `valid mm ss and m ss parse to total seconds`() {
        assertEquals(TimeInput.Seconds(90L), TimeInputParser.parse("1:30"))
        assertEquals(TimeInput.Seconds(45L), TimeInputParser.parse("0:45"))
        assertEquals(TimeInput.Seconds(720L), TimeInputParser.parse("12:00"))
        assertEquals(TimeInput.Seconds(1500L), TimeInputParser.parse("25:00"))
    }

    @Test
    fun `surrounding whitespace is tolerated`() {
        assertEquals(TimeInput.Seconds(90L), TimeInputParser.parse("  1:30 "))
    }

    @Test
    fun `blank or whitespace is None`() {
        assertEquals(TimeInput.None, TimeInputParser.parse(""))
        assertEquals(TimeInput.None, TimeInputParser.parse("   "))
    }

    @Test
    fun `zero in any form is None rather than a stored zero`() {
        assertEquals(TimeInput.None, TimeInputParser.parse("0"))
        assertEquals(TimeInput.None, TimeInputParser.parse("00"))
        assertEquals(TimeInput.None, TimeInputParser.parse("0:00"))
        assertEquals(TimeInput.None, TimeInputParser.parse("00:00"))
    }

    @Test
    fun `bare integer seconds are rejected`() {
        // "90" must not be read as 90 seconds or 90 minutes; mm:ss is required.
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("90"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("25"))
    }

    @Test
    fun `decimals, negatives, overflowing seconds, and letters are rejected`() {
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("1.5"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("-1:00"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("1:60"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("1:5"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("abc"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse("1:30:00"))
        assertEquals(TimeInput.Invalid, TimeInputParser.parse(":30"))
    }

    @Test
    fun `format renders stored seconds back to m ss`() {
        assertEquals("0:45", TimeInputParser.format(45L))
        assertEquals("1:30", TimeInputParser.format(90L))
        assertEquals("25:00", TimeInputParser.format(1500L))
    }
}
