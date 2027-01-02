package com.ascend.core.domain.dungeon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BossBandAssignmentTest {
    @Test
    fun sameSeedAlwaysProducesTheSameSequence() {
        val first = BossBandAssignment.sequence("player-alpha")
        val second = BossBandAssignment.sequence("player-alpha")
        assertEquals(first, second)
        assertEquals(AdaptiveBoss.names.size, first.size)
        assertEquals(AdaptiveBoss.names.indices.toSet(), first.map { it.bossIndex }.toSet())
    }

    @Test
    fun differentSeedsSpreadBossesAcrossTheBand() {
        val firstBosses =
            (1..40).map { seed ->
                BossBandAssignment.sequence("seed-$seed").first().bossIndex
            }.toSet()
        assertTrue("Expected more than one opening boss across seeds, got $firstBosses", firstBosses.size > 1)
        firstBosses.forEach { index ->
            assertEquals(0, BossBandAssignment.bandOf(index))
        }
    }

    @Test
    fun assignmentNeverCrossesBands() {
        repeat(30) { seed ->
            val sequence = BossBandAssignment.sequence("cross-$seed")
            sequence.forEachIndexed { slot, assigned ->
                assertEquals(BossBandAssignment.bandOf(slot), BossBandAssignment.bandOf(assigned.bossIndex))
            }
            BossBandAssignment.migrateSequence("cross-$seed", completedCount = 3).forEachIndexed { slot, assigned ->
                assertEquals(BossBandAssignment.bandOf(slot), BossBandAssignment.bandOf(assigned.bossIndex))
            }
        }
    }

    @Test
    fun bandsFollowRecommendedLevelGuidance() {
        assertEquals(listOf(0, 1, 2, 3, 4), BossBandAssignment.bossesInBand(0))
        assertEquals(listOf(5, 6, 7, 8, 9), BossBandAssignment.bossesInBand(1))
        assertEquals(listOf(10, 11, 12, 13, 14), BossBandAssignment.bossesInBand(2))
        assertEquals(listOf(15, 16, 17, 18, 19), BossBandAssignment.bossesInBand(3))
        assertEquals(5, BossBandAssignment.recommendedLevel(0))
        assertEquals(25, BossBandAssignment.recommendedLevel(4))
        assertEquals(30, BossBandAssignment.recommendedLevel(5))
        assertEquals(100, BossBandAssignment.recommendedLevel(19))
    }

    @Test
    fun migrationKeepsCompletedBossesAndTheCurrentBoss() {
        val migrated = BossBandAssignment.migrateSequence("veteran", completedCount = 3)
        assertEquals(listOf(0, 1, 2, 3), migrated.take(4).map { it.bossIndex })
        assertEquals(AdaptiveBoss.names.size, migrated.size)
        assertEquals(migrated.map { it.bossIndex }.toSet(), AdaptiveBoss.names.indices.toSet())
    }
}
