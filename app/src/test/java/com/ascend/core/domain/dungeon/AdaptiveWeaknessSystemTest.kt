package com.ascend.core.domain.dungeon

import com.ascend.core.model.Difficulty
import com.ascend.core.model.Workout
import com.ascend.core.model.WorkoutSet
import com.ascend.core.model.WorkoutStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveWeaknessSystemTest {
    private val day = 86_400_000L
    private val boss = 0

    @Test
    fun mixedUnitsNormalizeToMetersBeforeBaseline() {
        assertEquals(1000.0, DistanceNormalizer.toMeters(1.0, "km")!!, 0.0)
        assertEquals(1609.344, DistanceNormalizer.toMeters(1.0, "mi")!!, 0.0001)
        val history =
            listOf(
                distanceSession(day, 5.0, "km", "run"),
                distanceSession(day * 2, 3.0, "mi", "run"),
                distanceSession(day * 3, 5000.0, "m", "run"),
            )
        val baseline =
            PersonalBaselineCalculator.baseline(history, "run", MeasuredMetric.DISTANCE_METERS, day * 4)
        assertEquals(5000.0, baseline.typical28Day!!, 0.01)
        assertEquals(3, baseline.comparableSessions)
    }

    @Test
    fun fivePlayersCanDefeatTheSameBoss() {
        val trial = AdaptiveBoss.starter(day * 10, "UTC").copy(bossIndex = boss)
        val beginner = distanceSession(day * 11, 3.0, "km", "run")
        val veteranHistory = (1..24).map { liftSession(day * it, 100.0, 5, "bench") }
        val veteran = liftSession(day * 30, 100.0, 5, "bench")
        val boxerHistory =
            listOf(
                durationSession(day * 11, 1500, "ex-boxing", "Boxing"),
                durationSession(day * 12, 1500, "ex-boxing", "Boxing"),
                durationSession(day * 13, 2400, "ex-boxing", "Boxing"),
            )
        val boxer = durationSession(day * 14, 1800, "ex-boxing", "Boxing")
        val mobilityHistory = (1..3).map { durationSession(day * it, 1200, "ex-mobility", "Mobility") }
        val mobility = durationSession(day * 11, 1500, "ex-mobility", "Mobility")
        val newbie = durationSession(day * 11, 600, "ex-walk", "Walk")

        val beginnerScore = AdaptiveBoss.score(trial, listOf(beginner), day * 11)
        val veteranScore = AdaptiveBoss.score(trial, veteranHistory + veteran, day * 30)
        val boxerScore = AdaptiveBoss.score(trial, boxerHistory + boxer, day * 14)
        val mobilityScore = AdaptiveBoss.score(trial, mobilityHistory + mobility, day * 11)
        val newbieScore = AdaptiveBoss.score(trial, listOf(newbie), day * 11)

        assertEquals(AdaptiveBoss.HP, beginnerScore.damage)
        assertEquals(AdaptiveBoss.HP, veteranScore.damage)
        assertEquals(AdaptiveBoss.HP, boxerScore.damage)
        assertEquals(AdaptiveBoss.HP, mobilityScore.damage)
        assertEquals(AdaptiveBoss.HP, newbieScore.damage)
        assertEquals(PerformanceDataTier.BASIC, ActivityPerformanceProfiler.tier(boxer))
        assertFalse(ActivityPerformanceProfiler.ADVANCED_AVAILABLE)
        assertEquals(CombatFeedback.HIT, beginnerScore.recap?.feedback)
        assertEquals(CombatFeedback.CRITICAL_HIT, veteranScore.recap?.feedback)
        assertEquals(CombatFeedback.HEAVY_CRITICAL, boxerScore.recap?.feedback)
        assertEquals(CombatFeedback.BREAKTHROUGH, mobilityScore.recap?.feedback)
        assertEquals(CombatFeedback.HIT, newbieScore.recap?.feedback)
        assertFalse(veteranScore.recap!!.verifiedPr)
        assertFalse(boxerScore.recap!!.verifiedPr)
        assertTrue(mobilityScore.recap!!.verifiedPr)
    }

    @Test
    fun combatNeverExceedsOneHundredTwentyPercent() {
        val capped = CombatModifierCalculator.combatPercent(15, classAffinity = true)
        assertEquals(120, capped)
        assertEquals(120, CombatModifierCalculator.combatPercent(40, classAffinity = true))
        assertEquals(100, CombatModifierCalculator.combatPercent(0, classAffinity = false))
        assertEquals(1000, CombatModifierCalculator.hitDamage(100))
        assertEquals(1200, CombatModifierCalculator.hitDamage(120))
        assertEquals(1200, CombatModifierCalculator.hitDamage(150))
        assertEquals(3, AdaptiveWeaknessBalance.BONUS_SMALL)
        assertEquals(5, AdaptiveWeaknessBalance.BONUS_MEANINGFUL)
        assertEquals(10, AdaptiveWeaknessBalance.BONUS_SIGNIFICANT)
        assertEquals(15, AdaptiveWeaknessBalance.BONUS_VERIFIED_PR)
        assertEquals("HIT", AdaptiveWeaknessBalance.FEEDBACK_HIT)
        assertEquals("HEAVY CRITICAL", AdaptiveWeaknessBalance.FEEDBACK_HEAVY_CRITICAL)
        assertEquals("BREAKTHROUGH", AdaptiveWeaknessBalance.FEEDBACK_BREAKTHROUGH)
        assertEquals("EXECUTION", AdaptiveWeaknessBalance.FEEDBACK_EXECUTION)
        assertEquals("ClassAffinity", AdaptiveWeaknessBalance.CLASS_AFFINITY)
        assertEquals("Guard Break", WeaknessCombatEffects.name(WeaknessCategory.ENDURANCE))
        assertEquals("Swift Strikes", WeaknessCombatEffects.name(WeaknessCategory.VELOCITY))
        assertEquals(15, AdaptiveWeaknessBalance.WEAKNESS_CAP_PERCENT)
        assertEquals(5, AdaptiveWeaknessBalance.CLASS_AFFINITY_PERCENT)
        assertEquals(120, AdaptiveWeaknessBalance.HARD_CAP_PERCENT)
        assertEquals("+0%", AdaptiveWeaknessBalance.BASE_DAMAGE_ZERO)
        assertEquals("CAPPED AT 120%", AdaptiveWeaknessBalance.CAPPED_AT_HARD_CAP)
    }

    @Test
    fun combatOverlayShowsAppliedBonusPercentages() {
        val met = recap(bonus = 0, combat = 100, feedback = CombatFeedback.CRITICAL_HIT)
        assertEquals(listOf("+0%"), CombatFeedbackResolver.percentCopy(met).lines)
        assertTrue(CombatFeedbackResolver.accessibilityLabel(met).contains("+0%"))

        val meaningful = recap(bonus = 5, combat = 105, feedback = CombatFeedback.CRITICAL_HIT)
        assertEquals(listOf("+5% CRITICAL DAMAGE"), CombatFeedbackResolver.percentCopy(meaningful).lines)

        val heavy = recap(bonus = 10, combat = 110, feedback = CombatFeedback.HEAVY_CRITICAL)
        assertEquals(listOf("+10% CRITICAL DAMAGE"), CombatFeedbackResolver.percentCopy(heavy).lines)

        val breakthrough =
            recap(
                bonus = 15,
                combat = 120,
                feedback = CombatFeedback.BREAKTHROUGH,
                classAffinity = true,
            )
        assertEquals(
            listOf("+15% CRITICAL DAMAGE", "+5% CLASS RESONANCE", "TOTAL 120%"),
            CombatFeedbackResolver.percentCopy(breakthrough).lines,
        )
        val spoken = CombatFeedbackResolver.accessibilityLabel(breakthrough)
        assertTrue(spoken.contains("+15% CRITICAL DAMAGE"))
        assertTrue(spoken.contains("+5% CLASS RESONANCE"))
        assertTrue(spoken.contains("TOTAL 120%"))

        val trimmed = recap(bonus = 20, combat = 120, feedback = CombatFeedback.BREAKTHROUGH, classAffinity = true)
        assertTrue(CombatFeedbackResolver.percentCopy(trimmed).lines.contains("CAPPED AT 120%"))
        assertTrue(CombatFeedbackResolver.accessibilityLabel(trimmed).contains("CAPPED AT 120%"))
    }

    @Test
    fun meaningfulImprovementAwardsFivePercentCriticalDamage() {
        val history =
            listOf(
                distanceSession(day, 5.0, "km", "run"),
                distanceSession(day * 2, 5.0, "km", "run"),
                distanceSession(day * 3, 8.0, "km", "run"),
            )
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val improved = distanceSession(day * 5, 5.45, "km", "run")
        val progress = AdaptiveBoss.score(trial, history + improved, day * 5)
        assertEquals(CombatFeedback.CRITICAL_HIT, progress.recap?.feedback)
        assertEquals(5, progress.recap?.weaknessBonusPercent)
        assertEquals(105, progress.combatPercent)
        assertEquals(listOf("+5% CRITICAL DAMAGE"), CombatFeedbackResolver.percentCopy(progress.recap!!).lines)
    }

    @Test
    fun classAffinityAddsResonanceAndCanReachTheCap() {
        val history = (1..3).map { runningSession(day * it, 5.0) }
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val record = runningSession(day * 5, 6.0)
        val progress = AdaptiveBoss.score(trial, history + record, day * 5, classId = "ranger")
        assertEquals(CombatFeedback.BREAKTHROUGH, progress.recap?.feedback)
        assertTrue(progress.recap!!.classAffinity)
        assertEquals(15, progress.recap?.weaknessBonusPercent)
        assertEquals(120, progress.combatPercent)
        assertEquals(
            listOf("+15% CRITICAL DAMAGE", "+5% CLASS RESONANCE", "TOTAL 120%"),
            CombatFeedbackResolver.percentCopy(progress.recap!!).lines,
        )
    }

    @Test
    fun noiseMarginIgnoresTinyDistanceJitter() {
        val band =
            MicroProgressionEvaluator.band(
                previous = 5000.0,
                current = 5100.0,
                lifetimePr = 5000.0,
                experience = ActivityExperience.BEGINNER,
                metric = MeasuredMetric.DISTANCE_METERS,
            )
        assertEquals(MicroProgressionBand.MAINTAIN, band)
    }

    @Test
    fun experienceIsPerActivityNotCharacterLevel() {
        val runHistory = (1..3).map { distanceSession(day * it, 3.0, "km", "run") }
        val liftHistory = (1..24).map { liftSession(day * it, 80.0, 5, "bench") }
        val run = PersonalBaselineCalculator.baseline(runHistory, "run", MeasuredMetric.DISTANCE_METERS, day * 4)
        val lift = PersonalBaselineCalculator.baseline(liftHistory, "bench", MeasuredMetric.LOAD, day * 30)
        assertEquals(ActivityExperience.BEGINNER, run.experience)
        assertEquals(ActivityExperience.VETERAN, lift.experience)
        assertNotEquals(run.experience, lift.experience)
    }

    @Test
    fun victoryDoesNotRequireAPersonalRecord() {
        val history = (1..4).map { liftSession(day * it, 60.0, 8, "squat") }
        val trial = AdaptiveBoss.starter(day * 5, "UTC").copy(bossIndex = 1)
        val same = liftSession(day * 6, 60.0, 8, "squat")
        val progress = AdaptiveBoss.score(trial, history + same, day * 6)
        assertEquals(AdaptiveBoss.HP, progress.damage)
        assertEquals("CRITICAL HIT", progress.recap?.headline)
        assertEquals(CombatFeedback.CRITICAL_HIT, progress.recap?.feedback)
        assertTrue(progress.combatPercent >= 100)
        assertTrue(progress.combatPercent <= 120)
    }

    @Test
    fun pausedIntervalsExcludeActivityTimestamps() {
        val trial =
            AdaptiveBoss.starter(day, "UTC").copy(
                pausedIntervals = listOf(PauseInterval(day * 2, day * 4)),
            )
        val during = durationSession(day * 3, 600, "ex-walk", "Walk")
        val after = durationSession(day * 5, 600, "ex-walk", "Walk")
        assertEquals(0, AdaptiveBoss.score(trial, listOf(during), day * 3).damage)
        assertEquals(AdaptiveBoss.HP, AdaptiveBoss.score(trial, listOf(during, after), day * 5).damage)
    }

    @Test
    fun machinePressStaysSeparateFromBarbellBench() {
        val history =
            listOf(
                liftSession(day, 40.0, 10, "machine-press"),
                liftSession(day * 2, 80.0, 5, "barbell-bench"),
            )
        val machine =
            PersonalBaselineCalculator.baseline(history, "machine-press", MeasuredMetric.LOAD, day * 3)
        val barbell =
            PersonalBaselineCalculator.baseline(history, "barbell-bench", MeasuredMetric.LOAD, day * 3)
        assertEquals(40.0, machine.typical28Day!!, 0.0)
        assertEquals(80.0, barbell.typical28Day!!, 0.0)
    }

    @Test
    fun criticalHitFiresWhenBaselineIsMetExactly() {
        val history = (1..3).map { distanceSession(day * it, 5.0, "km", "run") }
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val met = distanceSession(day * 5, 5.0, "km", "run")
        val progress = AdaptiveBoss.score(trial, history + met, day * 5)
        assertEquals(AdaptiveBoss.HP, progress.damage)
        assertEquals("CRITICAL HIT", progress.recap?.headline)
        assertEquals(CombatFeedback.CRITICAL_HIT, progress.recap?.feedback)
        assertEquals(1, progress.recap?.criticalHits?.size)
        assertEquals(0.0, progress.recap!!.criticalHits.single().overPercent, 0.01)
        assertEquals(100, progress.combatPercent)
        assertEquals(CriticalHitTier.STANDARD, progress.recap?.tier)
        assertEquals(1000, progress.recap?.hitDamage)
    }

    @Test
    fun criticalHitShowsPercentWhenBaselineIsExceeded() {
        val history =
            listOf(
                distanceSession(day, 5.0, "km", "run"),
                distanceSession(day * 2, 5.0, "km", "run"),
                distanceSession(day * 3, 8.0, "km", "run"),
            )
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val over = distanceSession(day * 5, 5.5, "km", "run")
        val progress = AdaptiveBoss.score(trial, history + over, day * 5)
        assertEquals("HEAVY CRITICAL", progress.recap?.headline)
        assertTrue(progress.recap!!.criticalHits.any { it.overPercent > 0.0 })
        assertTrue(progress.combatPercent <= 120)
        assertEquals(CombatFeedback.HEAVY_CRITICAL, progress.recap?.feedback)
        assertEquals(100, progress.recap?.overkill)
    }

    @Test
    fun criticalHitDoesNotFireWhenBaselineIsNotMet() {
        val history = (1..3).map { distanceSession(day * it, 5.0, "km", "run") }
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val short = distanceSession(day * 5, 3.0, "km", "run")
        val progress = AdaptiveBoss.score(trial, history + short, day * 5)
        assertEquals(AdaptiveBoss.HP, progress.damage)
        assertEquals("HIT", progress.recap?.headline)
        assertEquals(CombatFeedback.HIT, progress.recap?.feedback)
        assertTrue(progress.recap!!.criticalHits.isEmpty())
    }

    @Test
    fun pausedActivityNeverProducesACriticalHit() {
        val history = (1..3).map { distanceSession(day * it, 5.0, "km", "run") }
        val trial =
            AdaptiveBoss.starter(day * 4, "UTC").copy(
                bossIndex = 0,
                suspended = true,
                suspendedAt = day * 5,
            )
        val during = distanceSession(day * 6, 5.0, "km", "run")
        val progress = AdaptiveBoss.score(trial, history + during, day * 6)
        assertEquals(0, progress.damage)
        assertEquals(null, progress.recap)
    }

    @Test
    fun velocityEffectUsesSwiftStrikesRatherThanCriticalHit() {
        val effect = BossWeaknessCatalog.profileFor(16)!!.combatEffect
        assertTrue(effect.contains("Swift strikes"))
        assertFalse(effect.contains("CRITICAL HIT"))
        assertFalse(effect.contains("critical strikes", ignoreCase = true))
    }

    @Test
    fun verifiedPersonalRecordUsesNoiseMargin() {
        val history = (1..3).map { distanceSession(day * it, 5.0, "km", "run") }
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val jitter = distanceSession(day * 5, 5.2, "km", "run")
        val record = distanceSession(day * 5, 6.0, "km", "run")
        val jitterProgress = AdaptiveBoss.score(trial, history + jitter, day * 5)
        val recordProgress = AdaptiveBoss.score(trial, history + record, day * 5)
        assertFalse(jitterProgress.recap!!.verifiedPr)
        assertTrue(recordProgress.recap!!.verifiedPr)
        assertEquals("BREAKTHROUGH", recordProgress.recap?.headline)
        assertEquals(CombatFeedback.BREAKTHROUGH, recordProgress.recap?.feedback)
        assertEquals(CriticalHitTier.PERSONAL_RECORD, recordProgress.recap?.tier)
        assertEquals(15, recordProgress.recap?.exploit?.combatBonusPercent)
        assertEquals(1150, recordProgress.recap?.hitDamage)
        assertTrue(recordProgress.combatPercent <= 120)
    }

    @Test
    fun personalRecordBonusHonorsCooldown() {
        val history = (1..3).map { distanceSession(day * it, 5.0, "km", "run") }
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val first = distanceSession(day * 5, 6.0, "km", "run")
        val firstProgress = AdaptiveBoss.score(trial, history + first, day * 5)
        assertEquals(CombatFeedback.BREAKTHROUGH, firstProgress.recap?.feedback)
        val rewards =
            BossRewardState(
                lastPrBonusAt = mapOf("run:DISTANCE_METERS" to day * 5),
                countedPrWorkoutIds = setOf(first.id),
                lifetimePrCount = 1,
                recordMarks = setOf(0),
                recordMarkWorkouts = mapOf(0 to first.id),
            )
        val second = distanceSession(day * 8, 7.0, "km", "run")
        val cooled = AdaptiveBoss.score(trial, history + first + second, day * 8, rewards = rewards)
        assertTrue(cooled.recap!!.verifiedPr)
        assertNotEquals(CombatFeedback.BREAKTHROUGH, cooled.recap?.feedback)
        assertTrue((cooled.recap?.exploit?.combatBonusPercent ?: 0) < 15)
        assertTrue(cooled.combatPercent <= 120)
        val later = distanceSession(day * 13, 8.5, "km", "run")
        val afterCooldown = AdaptiveBoss.score(trial, history + first + second + later, day * 13, rewards = rewards)
        assertEquals(CombatFeedback.BREAKTHROUGH, afterCooldown.recap?.feedback)
    }

    @Test
    fun missingDataNeverCreatesAPersonalRecord() {
        val trial = AdaptiveBoss.starter(day * 4, "UTC").copy(bossIndex = 0)
        val boxing = durationSession(day * 5, 1800, "ex-boxing", "Boxing")
        val progress = AdaptiveBoss.score(trial, listOf(boxing), day * 5)
        assertEquals(AdaptiveBoss.HP, progress.damage)
        assertFalse(progress.recap!!.verifiedPr)
        assertNotEquals("BREAKTHROUGH", progress.recap?.headline)
        assertEquals(CombatFeedback.HIT, progress.recap?.feedback)
    }

    @Test
    fun durationDoesNotInventRepsOrRounds() {
        val boxing = durationSession(day, 1800, "ex-boxing", "Boxing")
        val metrics = ActivityPerformanceProfiler.profiles(boxing).map { it.metric }.toSet()
        assertTrue(MeasuredMetric.DURATION_SECONDS in metrics)
        assertFalse(MeasuredMetric.REPS in metrics)
        assertFalse(MeasuredMetric.LOAD in metrics)
    }

    private fun recap(
        bonus: Int,
        combat: Int,
        feedback: CombatFeedback,
        classAffinity: Boolean = false,
    ) = WeaknessRecap(
        headline = CombatFeedbackResolver.headline(feedback),
        exploit = null,
        combatEffect = "Guard Break",
        combatPercent = combat,
        hitDamage = CombatModifierCalculator.hitDamage(combat),
        feedback = feedback,
        classAffinity = classAffinity,
        weaknessBonusPercent = bonus,
    )

    private fun runningSession(
        time: Long,
        km: Double,
    ): Workout {
        val id = "d-running-$time"
        val set = WorkoutSet(id, id, "running", "Running", null, 0, null, null, null, km, km, "km", time)
        return Workout(id, "me", "Running", null, Difficulty.EASY, WorkoutStatus.COMPLETED, time, null, listOf(set))
    }

    private fun distanceSession(
        time: Long,
        distance: Double,
        unit: String,
        exerciseId: String,
    ): Workout {
        val id = "d-$exerciseId-$time"
        val set =
            WorkoutSet(id, id, exerciseId, "Run", null, 0, null, null, null, distance, distance, unit, time)
        return Workout(id, "me", "Run", null, Difficulty.EASY, WorkoutStatus.COMPLETED, time, null, listOf(set))
    }

    private fun liftSession(
        time: Long,
        weight: Double,
        reps: Int,
        exerciseId: String,
    ): Workout {
        val id = "l-$exerciseId-$time"
        val set =
            WorkoutSet(id, id, exerciseId, exerciseId, null, 0, reps, weight, null, null, weight * reps, "kg", time)
        return Workout(id, "me", "Lift", null, Difficulty.EASY, WorkoutStatus.COMPLETED, time, null, listOf(set))
    }

    private fun durationSession(
        time: Long,
        seconds: Int,
        exerciseId: String,
        name: String,
    ): Workout {
        val id = "t-$exerciseId-$time"
        val set =
            WorkoutSet(
                id,
                id,
                exerciseId,
                name,
                null,
                0,
                null,
                null,
                seconds.toLong(),
                null,
                seconds.toDouble(),
                "seconds",
                time,
            )
        return Workout(
            id,
            "me",
            name,
            null,
            Difficulty.EASY,
            WorkoutStatus.COMPLETED,
            time,
            seconds.toLong(),
            listOf(set),
        )
    }
}
