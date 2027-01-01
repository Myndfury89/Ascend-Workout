package com.ascend.debug

import org.junit.Assert.assertEquals
import org.junit.Test

class AwakeningOverrideRequestTest {
    private val locked = listOf("assassin", "fighter", "ranger", "guardian")

    @Test
    fun `all selects exactly the four locked classes`() {
        assertEquals(locked, AwakeningOverrideRequest.parse("all"))
    }

    @Test
    fun `a list selects the named locked classes and ignores case, spaces and duplicates`() {
        assertEquals(listOf("assassin", "ranger"), AwakeningOverrideRequest.parse(" Ranger, assassin,ranger "))
    }

    @Test
    fun `missing, unknown and starter ids select nothing`() {
        listOf(null, "", " , ", "asassin", "berserker").forEach {
            assertEquals("for <$it>", emptyList<String>(), AwakeningOverrideRequest.parse(it))
        }
    }
}
