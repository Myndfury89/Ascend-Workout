package com.ascend.core.domain.dungeon

import kotlin.random.Random

enum class BossChallengeKind {
    WORKOUT,
    REPS,
    DISTANCE,
    SECONDS,
}

data class BossAssignmentSlot(
    val bossIndex: Int,
    val variant: BossChallengeKind,
)

/**
 * Rank-banded, per-player seeded assignment for the personal trial bosses.
 *
 * Bands follow the existing recommended-level guidance of `(index + 1) * 5`.
 * Band order stays fixed. Boss order and challenge variant shuffle only inside a band.
 */
object BossBandAssignment {
    const val BAND_SIZE = 5
    const val SCHEMA = 2

    val variants: List<BossChallengeKind> = BossChallengeKind.entries

    fun bandCount(bossCount: Int = AdaptiveBoss.names.size): Int {
        require(bossCount % BAND_SIZE == 0) { "Boss count must divide into equal bands" }
        return bossCount / BAND_SIZE
    }

    fun bandOf(bossIndex: Int): Int = bossIndex / BAND_SIZE

    fun bossesInBand(
        band: Int,
        bossCount: Int = AdaptiveBoss.names.size,
    ): List<Int> {
        val start = band * BAND_SIZE
        return (start until (start + BAND_SIZE).coerceAtMost(bossCount)).toList()
    }

    fun recommendedLevel(bossIndex: Int): Int = (bossIndex + 1) * AdaptiveBoss.LEVEL_STEP

    fun seedFor(
        playerId: String,
        salt: String,
    ): Long {
        var hash = FNV_OFFSET
        val text = "$playerId|$salt"
        for (ch in text) {
            hash = hash xor ch.code.toLong()
            hash *= FNV_PRIME
        }
        return hash
    }

    fun sequence(playerId: String): List<BossAssignmentSlot> =
        (0 until bandCount()).flatMap { band ->
            shuffledBand(playerId, band, bossesInBand(band))
        }

    /**
     * Keep bosses already beaten, keep the current boss, then fill the rest of each band
     * with a seeded shuffle of the unused bosses in that same band.
     */
    fun migrateSequence(
        playerId: String,
        completedCount: Int,
        bossCount: Int = AdaptiveBoss.names.size,
    ): List<BossAssignmentSlot> {
        val kept = completedCount.coerceIn(0, bossCount)
        val prefix = (0 until kept).map { index -> BossAssignmentSlot(index, BossChallengeKind.WORKOUT) }
        if (kept >= bossCount) return prefix
        val currentBand = bandOf(kept)
        val used = prefix.map { it.bossIndex }.toSet()
        val remainingCurrent = bossesInBand(currentBand, bossCount).filter { it !in used && it != kept }
        val currentTail = shuffledBand(playerId, currentBand, remainingCurrent)
        val later =
            ((currentBand + 1) until bandCount(bossCount)).flatMap { band ->
                shuffledBand(playerId, band, bossesInBand(band, bossCount))
            }
        val currentVariant = variantFor(playerId, currentBand, kept, 0)
        return prefix + BossAssignmentSlot(kept, currentVariant) + currentTail + later
    }

    fun currentSlot(
        sequence: List<BossAssignmentSlot>,
        slot: Int,
    ): BossAssignmentSlot? = sequence.getOrNull(slot)

    private fun shuffledBand(
        playerId: String,
        band: Int,
        bosses: List<Int>,
    ): List<BossAssignmentSlot> {
        if (bosses.isEmpty()) return emptyList()
        val order = bosses.shuffled(Random(seedFor(playerId, "band-$band-order")))
        return order.mapIndexed { position, bossIndex ->
            BossAssignmentSlot(bossIndex, variantFor(playerId, band, bossIndex, position))
        }
    }

    private fun variantFor(
        playerId: String,
        band: Int,
        bossIndex: Int,
        position: Int,
    ): BossChallengeKind {
        val rng = Random(seedFor(playerId, "band-$band-boss-$bossIndex-slot-$position"))
        return variants[rng.nextInt(variants.size)]
    }

    private const val FNV_OFFSET = -3750763034362895579L
    private const val FNV_PRIME = 1099511628211L
}
