package com.ascend.feature.dashboard

import com.ascend.core.designsystem.sigil.RankTier
import com.ascend.core.designsystem.sigil.StatusClassVariant
import com.ascend.core.model.AttributeType
import com.ascend.core.model.ProgressionEvent
import com.ascend.core.model.ProgressionEventType
import com.ascend.core.model.Rank
import com.ascend.core.model.XpSourceType
import com.ascend.feature.dashboard.prototype.StatusOverlayKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The real→visual contract for the production ornate Status composition (pure, no Compose/DB). */
class StatusCompositionTest {
    private fun domain(
        level: Int = 7,
        rank: Rank = Rank.GOLD,
        currentLevelXp: Long = 300,
        xpToNextLevel: Long = 500,
        attributes: Map<AttributeType, Long> = mapOf(AttributeType.STRENGTH to 40L, AttributeType.RECOVERY to 12L),
    ) = StatusDomain(
        level = level,
        rank = rank,
        lifetimeXp = 9999,
        currentLevelXp = currentLevelXp,
        xpToNextLevel = xpToNextLevel,
        progressFraction = 0.6f,
        attributes = attributes,
    )

    private fun event(
        type: ProgressionEventType,
        attribute: AttributeType? = null,
        sequence: Int = 0,
    ) = ProgressionEvent(
        id = "e$sequence-${type.name}",
        userId = "u",
        batchId = "b1",
        sequence = sequence,
        type = type,
        sourceType = XpSourceType.QUEST_COMPLETION,
        sourceId = "q1",
        attribute = attribute,
    )

    @Test
    fun `ranks map one to one onto sigil tiers`() {
        Rank.entries.forEach { rank ->
            assertEquals(RankTier.entries[rank.ordinal], StatusComposition.tierOf(rank))
        }
        assertEquals(RankTier.GOLD, StatusComposition.tierOf(Rank.GOLD))
        assertEquals(RankTier.MYTHIC, StatusComposition.tierOf(Rank.MYTHIC))
    }

    @Test
    fun `class ids resolve to sigil variants, unknown is neutral`() {
        assertEquals(StatusClassVariant.BERSERKER, StatusComposition.variantOf("berserker"))
        assertEquals(StatusClassVariant.MONK, StatusComposition.variantOf("monk"))
        assertEquals(StatusClassVariant.MAGE, StatusComposition.variantOf("mage"))
        assertEquals(StatusClassVariant.ASSASSIN, StatusComposition.variantOf("assassin"))
        assertEquals(StatusClassVariant.FIGHTER, StatusComposition.variantOf("fighter"))
        assertEquals(StatusClassVariant.RANGER, StatusComposition.variantOf("ranger"))
        assertEquals(StatusClassVariant.GUARDIAN, StatusComposition.variantOf("guardian"))
        assertEquals(StatusClassVariant.NEUTRAL, StatusComposition.variantOf(null))
        assertEquals(StatusClassVariant.NEUTRAL, StatusComposition.variantOf("mystery"))
        // The retired id must never resurrect a class variant.
        assertEquals(StatusClassVariant.NEUTRAL, StatusComposition.variantOf("magician"))
    }

    @Test
    fun `all seven live class ids map to their own non-neutral variant with the approved copy`() {
        val expected =
            mapOf(
                "berserker" to Triple(StatusClassVariant.BERSERKER, "Breaker of Limits", "Force"),
                "monk" to Triple(StatusClassVariant.MONK, "Master of the Vessel", "Body Mastery"),
                "mage" to Triple(StatusClassVariant.MAGE, "Channeler of Vitality", "Energy Control"),
                "assassin" to Triple(StatusClassVariant.ASSASSIN, "Blade of the Instant", "Precision"),
                "fighter" to Triple(StatusClassVariant.FIGHTER, "Champion of the Round", "Combat Rhythm"),
                "ranger" to Triple(StatusClassVariant.RANGER, "Walker of the Long Road", "Pursuit"),
                "guardian" to Triple(StatusClassVariant.GUARDIAN, "Bulwark of the Line", "Fortitude"),
            )
        expected.forEach { (id, triple) ->
            val (variant, title, proficiency) = triple
            assertEquals(variant, StatusComposition.variantOf(id))
            assertFalse("$id must not fall through to Neutral", variant == StatusClassVariant.NEUTRAL)
            assertEquals(title, variant.classTitle)
            assertEquals(proficiency, variant.proficiencyName)
        }
    }

    @Test
    fun `overlay picks the most celebratory event in the batch`() {
        // Rank up outranks everything else present.
        val overlay =
            StatusComposition.overlayFor(
                listOf(
                    event(ProgressionEventType.XP_GAINED, sequence = 0),
                    event(ProgressionEventType.ATTRIBUTE_CHANGED, AttributeType.STRENGTH, 1),
                    event(ProgressionEventType.LEVEL_UP, sequence = 2),
                    event(ProgressionEventType.RANK_UP, sequence = 3),
                ),
            )
        assertEquals(StatusOverlayKind.RANK_PROMOTION, overlay.kind)
    }

    @Test
    fun `attribute overlay carries the changed attribute`() {
        val overlay =
            StatusComposition.overlayFor(
                listOf(
                    event(ProgressionEventType.XP_GAINED, sequence = 0),
                    event(ProgressionEventType.ATTRIBUTE_CHANGED, AttributeType.RECOVERY, 1),
                ),
            )
        assertEquals(StatusOverlayKind.ATTRIBUTE, overlay.kind)
        assertEquals("Recovery", overlay.emphasizedAttribute)
    }

    @Test
    fun `empty batch yields no overlay and no major unlock`() {
        assertEquals(StatusOverlayKind.NONE, StatusComposition.overlayFor(emptyList()).kind)
        assertFalse(StatusComposition.isMajorUnlock(emptyList()))
    }

    @Test
    fun `level up is a major unlock, plain xp is not`() {
        assertTrue(StatusComposition.isMajorUnlock(listOf(event(ProgressionEventType.LEVEL_UP))))
        assertTrue(StatusComposition.isMajorUnlock(listOf(event(ProgressionEventType.CLASS_LEVEL_UP))))
        assertFalse(StatusComposition.isMajorUnlock(listOf(event(ProgressionEventType.XP_GAINED))))
    }

    @Test
    fun `map projects real identity, xp and attributes in canonical order`() {
        val data =
            StatusComposition.map(
                hunterName = "Kaiden",
                domain = domain(),
                classInfo = StatusClassInfo.NEUTRAL,
                batch = emptyList(),
                reducedMotion = false,
            )
        assertEquals("Kaiden", data.hunterName)
        assertEquals(7, data.level)
        assertEquals("Gold", data.rankLabel)
        assertEquals(RankTier.GOLD, data.rankTier)
        assertEquals(300, data.playerXpInLevel)
        assertEquals(500, data.playerXpForLevel)
        assertEquals(0.6f, data.playerXpFraction, 0.001f)
        // Five attributes, canonical order, real values (missing ⇒ 0).
        assertEquals(AttributeType.entries.map { it.displayName }, data.attributes.map { it.name })
        assertEquals(40, data.attributes.first { it.name == "Strength" }.value)
        assertEquals(0, data.attributes.first { it.name == "Agility" }.value)
        // Neutral: no class layers.
        assertNull(data.secondaryVariant)
        assertFalse(data.showProficiencyMedallion)
        assertEquals(-1, data.activeMedallionIndex)
    }

    @Test
    fun `map surfaces the class ring, proficiency and emphasized medallion`() {
        val classInfo =
            StatusClassInfo(
                variant = StatusClassVariant.MONK,
                classLevel = 4,
                classXpInLevel = 60,
                classXpForLevel = 120,
                uniqueProficiency = 33,
                secondaryVariant = StatusClassVariant.MAGE,
                secondaryXpInLevel = 10,
                secondaryXpForLevel = 100,
            )
        val data =
            StatusComposition.map(
                hunterName = "Kaiden",
                domain = domain(),
                classInfo = classInfo,
                batch = listOf(event(ProgressionEventType.ATTRIBUTE_CHANGED, AttributeType.DISCIPLINE)),
                reducedMotion = false,
            )
        assertEquals(StatusClassVariant.MONK, data.variant)
        assertEquals(4, data.classLevel)
        assertEquals(0.5f, data.classXpFraction, 0.001f)
        assertEquals(33, data.uniqueProficiency)
        assertTrue(data.showProficiencyMedallion)
        assertEquals(StatusClassVariant.MAGE, data.secondaryVariant)
        assertEquals(0.1f, data.secondaryClassXpFraction!!, 0.001f)
        // Discipline is index 3 in canonical order and is the emphasized medallion.
        assertEquals(3, data.activeMedallionIndex)
        assertTrue(data.attributes[3].emphasized)
    }
}
