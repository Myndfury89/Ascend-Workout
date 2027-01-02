package com.ascend.feature.dashboard

import com.ascend.core.designsystem.sigil.RankTier
import com.ascend.core.designsystem.sigil.StatusClassVariant
import com.ascend.core.model.AttributeType
import com.ascend.core.model.ProgressionEvent
import com.ascend.core.model.ProgressionEventType
import com.ascend.core.model.Rank
import com.ascend.core.model.XpSourceType
import com.ascend.feature.dashboard.prototype.AttributeLine
import com.ascend.feature.dashboard.prototype.AttributeReward
import com.ascend.feature.dashboard.prototype.QuestCompletionSummary
import com.ascend.feature.dashboard.prototype.StatusEventOverlay
import com.ascend.feature.dashboard.prototype.StatusOverlayKind
import com.ascend.feature.dashboard.prototype.StatusPresentationPlan
import com.ascend.feature.dashboard.prototype.StatusPresentationStep
import com.ascend.feature.dashboard.prototype.StatusPrototypeData
import com.ascend.feature.dashboard.prototype.StatusPrototypeStateId

/**
 * Real class/specialization facts the ornate Status composition needs, resolved from the live
 * `ClassRepository` (primary + optional secondary). `variant` is [StatusClassVariant.NEUTRAL] when
 * the player has not chosen a class — in which case the composition renders no class ring, no class
 * bar, and no proficiency medallion.
 */
data class StatusClassInfo(
    val variant: StatusClassVariant,
    val classLevel: Int,
    val classXpInLevel: Int,
    val classXpForLevel: Int,
    val uniqueProficiency: Int,
    val secondaryVariant: StatusClassVariant?,
    val secondaryXpInLevel: Int?,
    val secondaryXpForLevel: Int?,
) {
    companion object {
        /** Neutral (no class chosen) — the sigil shows the unbound seal, no class layers. */
        val NEUTRAL =
            StatusClassInfo(
                variant = StatusClassVariant.NEUTRAL,
                classLevel = 0,
                classXpInLevel = 0,
                classXpForLevel = 0,
                uniqueProficiency = 0,
                secondaryVariant = null,
                secondaryXpInLevel = null,
                secondaryXpForLevel = null,
            )
    }
}

/**
 * Pure mapping from the **real** progression domain (plus the just-earned event batch) onto the
 * data model the approved ornate Status composition renders. No fake values are introduced: fields
 * the production panel does not yet surface (adaptive-training / daily-quest copy) are left blank
 * and are not drawn by [StatusScreen]. Keeping this a pure function makes the real→visual contract
 * unit-testable without Compose or repositories.
 */
object StatusComposition {
    /** Map a class id (as seeded in `ClassCatalog`) to its sigil identity. */
    fun variantOf(classId: String?): StatusClassVariant =
        when (classId) {
            "berserker" -> StatusClassVariant.BERSERKER
            "monk" -> StatusClassVariant.MONK
            "mage" -> StatusClassVariant.MAGE
            "assassin" -> StatusClassVariant.ASSASSIN
            "fighter" -> StatusClassVariant.FIGHTER
            "ranger" -> StatusClassVariant.RANGER
            "guardian" -> StatusClassVariant.GUARDIAN
            // null, unknown ids, and the retired `magician` all stay Neutral.
            else -> StatusClassVariant.NEUTRAL
        }

    /** The nine game ranks map 1:1 onto the nine sigil rank tiers (same order). */
    fun tierOf(rank: Rank): RankTier = RankTier.entries[rank.ordinal]

    /**
     * Derive the transient overlay + whether this batch is a "major" unlock (level/rank/class-level
     * up), used to pick the cinematic entrance. Picks the single most celebratory event present.
     */
    fun overlayFor(batch: List<ProgressionEvent>): StatusEventOverlay {
        if (batch.isEmpty()) return NONE_OVERLAY
        val types = batch.mapTo(HashSet()) { it.type }
        return when {
            ProgressionEventType.RANK_UP in types ->
                StatusEventOverlay(StatusOverlayKind.RANK_PROMOTION, "Rank promotion", "A new rank seal is forged")
            ProgressionEventType.LEVEL_UP in types ->
                StatusEventOverlay(StatusOverlayKind.PLAYER_LEVEL_UP, "Level up", "Your level rises")
            ProgressionEventType.CLASS_LEVEL_UP in types ->
                StatusEventOverlay(StatusOverlayKind.CLASS_LEVEL_UP, "Class level up", "Your class advances")
            ProgressionEventType.PROFICIENCY_GAINED in types ->
                StatusEventOverlay(StatusOverlayKind.PROFICIENCY, "Proficiency", "Class proficiency deepens")
            ProgressionEventType.ATTRIBUTE_CHANGED in types -> {
                val attr = batch.firstOrNull { it.type == ProgressionEventType.ATTRIBUTE_CHANGED }?.attribute
                StatusEventOverlay(
                    StatusOverlayKind.ATTRIBUTE,
                    "Attribute increase",
                    attr?.let { "${it.displayName} grew" } ?: "An attribute grew",
                    emphasizedAttribute = attr?.displayName,
                )
            }
            ProgressionEventType.CLASS_XP_GAINED in types ->
                StatusEventOverlay(StatusOverlayKind.CLASS_XP, "Class XP", "Class experience gained")
            ProgressionEventType.XP_GAINED in types ->
                StatusEventOverlay(StatusOverlayKind.PLAYER_XP, "XP gained", "Experience gained")
            else -> NONE_OVERLAY
        }
    }

    /** True when the batch crosses a level, class level, or rank — drives the cinematic entrance. */
    fun isMajorUnlock(batch: List<ProgressionEvent>): Boolean =
        batch.any {
            it.type == ProgressionEventType.LEVEL_UP ||
                it.type == ProgressionEventType.RANK_UP ||
                it.type == ProgressionEventType.CLASS_LEVEL_UP
        }

    /**
     * The ordered presentation for one drained batch. A **quest-sourced** batch (identified by
     * `sourceType`, never by XP/attribute types) presents Quest Complete first — carrying the real
     * quest title (`label`), identity (`sourceId`), and a reward summary built only from the batch's
     * deltas — then the resulting Ascension beat (rank / player level / class level) when the same
     * batch crossed one, so the Ascension is preserved rather than discarded. Ordinary XP/attribute
     * beats are NOT replayed separately for a quest batch; they are summarised inside the window.
     * Every non-quest batch is a single step wrapping [overlayFor] — identical to prior behaviour.
     */
    fun planFor(batch: List<ProgressionEvent>): StatusPresentationPlan {
        val steps =
            when {
                batch.isEmpty() -> listOf(StatusPresentationStep(NONE_OVERLAY))
                batch.none { it.sourceType.isQuestSource() } -> listOf(StatusPresentationStep(overlayFor(batch)))
                else -> questCompletionSteps(batch)
            }
        return StatusPresentationPlan(steps)
    }

    /** Quest Complete (with the deltas-only summary) first, then the resulting Ascension beat if any. */
    private fun questCompletionSteps(batch: List<ProgressionEvent>): List<StatusPresentationStep> {
        val title = batch.firstNotNullOfOrNull { it.label }?.takeIf { it.isNotBlank() } ?: "Daily Quest"
        val changedAttribute =
            batch.firstOrNull { it.type == ProgressionEventType.ATTRIBUTE_CHANGED && it.attribute != null }?.attribute
        val summary =
            QuestCompletionSummary(
                questId = batch.firstOrNull()?.sourceId.orEmpty(),
                title = title,
                xpGained = batch.filter { it.type == ProgressionEventType.XP_GAINED }.sumOf { it.delta }.clampToInt(),
                attributeGains =
                    batch
                        .filter { it.type == ProgressionEventType.ATTRIBUTE_CHANGED && it.attribute != null && it.delta > 0 }
                        .map { AttributeReward(it.attribute!!.displayName, it.delta.clampToInt()) },
            )
        val questStep =
            StatusPresentationStep(
                overlay =
                    StatusEventOverlay(
                        StatusOverlayKind.QUEST_COMPLETE,
                        "Quest complete",
                        title,
                        emphasizedAttribute = changedAttribute?.displayName,
                    ),
                questComplete = summary,
            )
        val ascension = ascensionOverlayOrNull(batch)?.let { StatusPresentationStep(it) }
        return listOfNotNull(questStep, ascension)
    }

    /** The single Ascension beat that follows a quest completion (highest tier present), or none. */
    private fun ascensionOverlayOrNull(batch: List<ProgressionEvent>): StatusEventOverlay? {
        val types = batch.mapTo(HashSet()) { it.type }
        return when {
            ProgressionEventType.RANK_UP in types ->
                StatusEventOverlay(StatusOverlayKind.RANK_PROMOTION, "Rank promotion", "A new rank seal is forged")
            ProgressionEventType.LEVEL_UP in types ->
                StatusEventOverlay(StatusOverlayKind.PLAYER_LEVEL_UP, "Level up", "Your level rises")
            ProgressionEventType.CLASS_LEVEL_UP in types ->
                StatusEventOverlay(StatusOverlayKind.CLASS_LEVEL_UP, "Class level up", "Your class advances")
            else -> null
        }
    }

    private fun XpSourceType.isQuestSource(): Boolean =
        this == XpSourceType.QUEST_COMPLETION ||
            this == XpSourceType.QUEST_PARTIAL ||
            this == XpSourceType.QUEST_OVER_COMPLETION

    fun map(
        hunterName: String,
        domain: StatusDomain,
        classInfo: StatusClassInfo,
        batch: List<ProgressionEvent>,
        reducedMotion: Boolean,
    ): StatusPrototypeData {
        val plan = planFor(batch)
        // The panel renders one overlay (chip / flash / burst): the Ascension beat when present, else
        // the batch's own overlay. The Quest Complete window is driven separately from plan.questComplete.
        val overlay = plan.panelOverlay
        val hasClass = classInfo.variant != StatusClassVariant.NEUTRAL
        val attributes =
            AttributeType.entries.map { type ->
                AttributeLine(
                    name = type.displayName,
                    value = (domain.attributes[type] ?: 0L).clampToInt(),
                    emphasized = type.displayName == overlay.emphasizedAttribute,
                )
            }
        val activeMedallion = attributes.indexOfFirst { it.emphasized }
        return StatusPrototypeData(
            stateId =
                if (overlay.kind == StatusOverlayKind.RANK_PROMOTION) {
                    StatusPrototypeStateId.RANK_PROMOTION
                } else {
                    StatusPrototypeStateId.STANDARD
                },
            variant = classInfo.variant,
            hunterName = hunterName,
            level = domain.level,
            rankLabel = domain.rank.displayName,
            trainingTier = domain.rank.ordinal + 1,
            title = classInfo.variant.classTitle,
            secondaryVariant = classInfo.secondaryVariant,
            playerXpInLevel = domain.currentLevelXp.clampToInt(),
            playerXpForLevel = domain.xpToNextLevel.clampToInt(),
            classLevel = classInfo.classLevel,
            classXpInLevel = classInfo.classXpInLevel,
            classXpForLevel = classInfo.classXpForLevel,
            secondaryClassXpInLevel = classInfo.secondaryXpInLevel,
            secondaryClassXpForLevel = classInfo.secondaryXpForLevel,
            uniqueProficiency = classInfo.uniqueProficiency,
            attributes = attributes,
            // Adaptive-training + daily-quest copy is not wired to production yet; left blank and
            // not drawn by the production panel (see StatusScreen).
            trainingFocus = "",
            pendingRecommendation = null,
            recentProgressionEvent = "",
            readinessState = "",
            recentPersonalRecord = null,
            questName = "",
            questProgress = 0,
            questTarget = 0,
            questIntervalState = null,
            overlay = overlay,
            reducedMotion = reducedMotion,
            majorUnlock = isMajorUnlock(batch),
            rankTier = tierOf(domain.rank),
            activeMedallionIndex = activeMedallion,
            showProficiencyMedallion = hasClass,
            presentationPlan = plan,
        )
    }

    private val NONE_OVERLAY = StatusEventOverlay(StatusOverlayKind.NONE, "", "")
}

/** Clamp a non-negative Long total to the Int range the visual model uses. */
internal fun Long.clampToInt(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
