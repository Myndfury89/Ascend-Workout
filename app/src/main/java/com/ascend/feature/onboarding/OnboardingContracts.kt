package com.ascend.feature.onboarding

import com.ascend.core.common.WeightUnit
import com.ascend.core.model.ClassDefinition
import com.ascend.core.model.onboarding.AbilitySnapshot
import com.ascend.core.model.onboarding.ActivityDomain
import com.ascend.core.model.onboarding.ActivityPreference
import com.ascend.core.model.onboarding.AgeRange
import com.ascend.core.model.onboarding.AgeSafetyCategory
import com.ascend.core.model.onboarding.Availability
import com.ascend.core.model.onboarding.BodyMetrics
import com.ascend.core.model.onboarding.ClassAffinityResult
import com.ascend.core.model.onboarding.Equipment
import com.ascend.core.model.onboarding.ExperienceLevel
import com.ascend.core.model.onboarding.InitialAssessment
import com.ascend.core.model.onboarding.InitialQuestPlan
import com.ascend.core.model.onboarding.Limitation
import com.ascend.core.model.onboarding.OnboardingStep
import com.ascend.core.model.onboarding.OptionalSex
import com.ascend.core.model.onboarding.PhysiologyProfile
import com.ascend.core.model.onboarding.PrimaryGoal
import com.ascend.core.model.onboarding.Provenance
import com.ascend.core.model.onboarding.SessionDuration
import com.ascend.core.model.onboarding.TimeWindow
import com.ascend.core.model.onboarding.TrainingDaysPerWeek
import com.ascend.core.model.onboarding.TrainingEnvironment
import com.ascend.core.model.onboarding.TrainingFrequency
import com.ascend.core.model.onboarding.Weekday

/**
 * How the user chooses to begin the assessment on the Training history step. This is a UI navigation
 * choice only — it decides which sub-content to show (import vs. manual benchmarks vs. nothing) and is
 * deliberately NOT a [TrainingFrequency] answer. Picking "Enter my current abilities" says nothing
 * about how often someone trains, so it must never be mapped onto, or inferred from, training
 * frequency. It is held in the draft but never written into the persisted [InitialAssessment].
 */
enum class OnboardingEntryPath { IMPORT, MANUAL, START_FRESH }

/**
 * The in-progress onboarding answers. Weight is held canonically in kilograms (converted at the
 * input boundary); [weightUnit] is display-only. Nothing here is verified — it becomes a
 * [Provenance.SELF_REPORTED] [InitialAssessment] on completion.
 */
data class OnboardingDraft(
    val displayName: String = "",
    val ageRange: AgeRange? = null,
    val heightCm: Double? = null,
    val currentWeightKg: Double? = null,
    val goalWeightKg: Double? = null,
    val weightUnit: WeightUnit = WeightUnit.KILOGRAMS,
    val primaryGoal: PrimaryGoal? = null,
    val secondaryGoals: Set<PrimaryGoal> = emptySet(),
    val trainingFrequency: TrainingFrequency? = null,
    val experience: Map<ActivityDomain, ExperienceLevel> = emptyMap(),
    val preferences: Set<ActivityPreference> = emptySet(),
    val equipment: Set<Equipment> = emptySet(),
    val environment: TrainingEnvironment? = null,
    val trainingDays: TrainingDaysPerWeek? = null,
    val sessionDuration: SessionDuration? = null,
    val preferredDays: Set<Weekday> = emptySet(),
    val preferredWindows: Set<TimeWindow> = emptySet(),
    val restDays: Set<Weekday> = emptySet(),
    val ability: AbilitySnapshot = AbilitySnapshot(),
    val sex: OptionalSex = OptionalSex.NOT_SET,
    val waistCircumferenceCm: Double? = null,
    val estimatedBodyFatPercent: Double? = null,
    val limitations: Set<Limitation> = emptySet(),
    val safetyAcknowledged: Boolean = false,
    val selectedClassId: String? = null,
    /** UI navigation choice for the Training history step; never persisted as training frequency. */
    val entryPath: OnboardingEntryPath? = null,
) {
    fun toAssessment(
        userId: String,
        category: AgeSafetyCategory,
        now: Long,
    ): InitialAssessment {
        val availability =
            if (trainingDays == null && sessionDuration == null) {
                null
            } else {
                Availability(
                    trainingDays = trainingDays ?: TrainingDaysPerWeek.FLEXIBLE,
                    sessionDuration = sessionDuration ?: SessionDuration.MIN_20_30,
                    preferredDays = preferredDays,
                    preferredTimeWindows = preferredWindows,
                    restDayPreferences = restDays,
                )
            }
        return InitialAssessment(
            userId = userId,
            primaryGoal = primaryGoal,
            secondaryGoals = secondaryGoals.toList(),
            trainingFrequency = trainingFrequency,
            activityExperience = experience,
            activityPreferences = preferences,
            abilitySnapshot = ability.takeUnless { it.isEmpty },
            equipment = equipment,
            environment = environment,
            availability = availability,
            physiology =
                PhysiologyProfile(
                    sex = sex,
                    waistCircumferenceCm = waistCircumferenceCm,
                    estimatedBodyFatPercent = estimatedBodyFatPercent,
                ),
            bodyMetrics = BodyMetrics(heightCm = heightCm, currentWeightKg = currentWeightKg, goalWeightKg = goalWeightKg),
            limitations = limitations,
            ageSafetyCategory = category,
            provenance = Provenance.SELF_REPORTED,
            selfReportedAt = now,
        )
    }
}

/** Rebuild an editable draft from a persisted (in-progress) assessment, for resume. */
fun InitialAssessment.toDraft(): OnboardingDraft =
    OnboardingDraft(
        heightCm = bodyMetrics.heightCm,
        currentWeightKg = bodyMetrics.currentWeightKg,
        goalWeightKg = bodyMetrics.goalWeightKg,
        primaryGoal = primaryGoal,
        secondaryGoals = secondaryGoals.toSet(),
        trainingFrequency = trainingFrequency,
        experience = activityExperience,
        preferences = activityPreferences,
        equipment = equipment,
        environment = environment,
        trainingDays = availability?.trainingDays,
        sessionDuration = availability?.sessionDuration,
        preferredDays = availability?.preferredDays ?: emptySet(),
        preferredWindows = availability?.preferredTimeWindows ?: emptySet(),
        restDays = availability?.restDayPreferences ?: emptySet(),
        ability = abilitySnapshot ?: AbilitySnapshot(),
        sex = physiology.sex,
        waistCircumferenceCm = physiology.waistCircumferenceCm,
        estimatedBodyFatPercent = physiology.estimatedBodyFatPercent,
        limitations = limitations,
    )

/** Immutable UI state for the onboarding stepper. */
data class OnboardingUiState(
    val loading: Boolean = true,
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val draft: OnboardingDraft = OnboardingDraft(),
    val ageSafetyCategory: AgeSafetyCategory = AgeSafetyCategory.NOT_PROVIDED,
    val ageIneligible: Boolean = false,
    val reducedMotion: Boolean = false,
    val validationError: String? = null,
    val affinity: ClassAffinityResult? = null,
    val classDefinitions: List<ClassDefinition> = emptyList(),
    /** Class ids that are already awake for this player, including starters flagged `startsAwake`. */
    val awakeClassIds: Set<String> = emptySet(),
    val plan: InitialQuestPlan? = null,
    val completed: Boolean = false,
    /**
     * Whether a real training-history import path is wired up. No import service exists in this build,
     * so this stays false and the Training history step honestly directs the user to manual entry
     * instead of offering an import action that cannot run.
     */
    val importAvailable: Boolean = false,
) {
    /** The ordered content steps shown in the progress indicator (Welcome/Completion excluded). */
    val progressSteps: List<OnboardingStep>
        get() =
            listOf(
                OnboardingStep.BASIC_PROFILE,
                OnboardingStep.TRAINING_BACKGROUND,
                OnboardingStep.ABILITY_SNAPSHOT,
            )

    /** 1-based position of the current step among content steps, or 0 for Welcome/Completion. */
    val progressIndex: Int get() = progressSteps.indexOf(currentStep) + 1

    val progressTotal: Int get() = progressSteps.size
}
