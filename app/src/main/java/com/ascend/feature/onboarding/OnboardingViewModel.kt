package com.ascend.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.classes.ClassAwakeningRepository
import com.ascend.core.domain.onboarding.AgeSafetyClassifier
import com.ascend.core.domain.onboarding.AssessmentQuestSuggester
import com.ascend.core.domain.onboarding.ClassAffinityAssessor
import com.ascend.core.domain.onboarding.CreateInitialQuestScheduleUseCase
import com.ascend.core.domain.onboarding.InitialQuestPlanGenerator
import com.ascend.core.domain.onboarding.QuestActivityProfileCatalog
import com.ascend.core.domain.onboarding.QuestPlanCandidate
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.OnboardingRepository
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.domain.repository.QuestTemplateRepository
import com.ascend.core.model.ClassChangeSource
import com.ascend.core.model.onboarding.AgeRange
import com.ascend.core.model.onboarding.AgeSafetyCategory
import com.ascend.core.model.onboarding.ClassAffinityResult
import com.ascend.core.model.onboarding.ONBOARDING_VERSION
import com.ascend.core.model.onboarding.OnboardingState
import com.ascend.core.model.onboarding.OnboardingStep
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

/**
 * Drives the resumable onboarding stepper. Persists progress + provisional answers after each step
 * so an interruption resumes in place, gates below-minimum-age users out of profile creation, and on
 * completion writes the profile, provisional assessment, class selection, affinity, and plan — then
 * routes to the existing production Status via the app-entry gate. Awards nothing.
 */
@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val onboardingRepository: OnboardingRepository,
        private val playerRepository: PlayerRepository,
        private val classRepository: ClassRepository,
        private val awakeningRepository: ClassAwakeningRepository,
        private val questTemplateRepository: QuestTemplateRepository,
        private val ageClassifier: AgeSafetyClassifier,
        private val affinityAssessor: ClassAffinityAssessor,
        private val planGenerator: InitialQuestPlanGenerator,
        private val assessmentSuggester: AssessmentQuestSuggester,
        private val initialQuestSchedule: CreateInitialQuestScheduleUseCase,
    ) : ViewModel() {
        private val userId = LOCAL_USER_ID
        private val _uiState = MutableStateFlow(OnboardingUiState())
        val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch { questTemplateRepository.seed() }
            viewModelScope.launch {
                // Seed then load class definitions so the class-selection cards render real data
                // (attributes, proficiency, tags) rather than name-only placeholders.
                classRepository.seedDefinitions()
                val definitions = classRepository.definitions()
                // Starters are awake from the definition flag before any profile row exists.
                val awakeIds = awakeningRepository.ids(userId)
                val saved = onboardingRepository.getState(userId)
                val assessment = onboardingRepository.getAssessment(userId)
                val draft = assessment?.let { it.toDraft() } ?: OnboardingDraft()
                val category = assessment?.ageSafetyCategory ?: AgeSafetyCategory.NOT_PROVIDED
                _uiState.update {
                    it.copy(
                        loading = false,
                        currentStep = resumeAssessmentStep(saved?.currentStep),
                        draft = draft,
                        ageSafetyCategory = category,
                        classDefinitions = definitions,
                        awakeClassIds = awakeIds,
                    )
                }
            }
        }

        fun updateDraft(transform: (OnboardingDraft) -> OnboardingDraft) {
            _uiState.update { it.copy(draft = transform(it.draft), validationError = null) }
        }

        fun setReducedMotion(value: Boolean) = _uiState.update { it.copy(reducedMotion = value) }

        /** Selecting an age range immediately classifies it; below-minimum routes to eligibility. */
        fun selectAgeRange(range: AgeRange) {
            val category = ageClassifier.classify(range)
            _uiState.update {
                it.copy(
                    draft = it.draft.copy(ageRange = range),
                    ageSafetyCategory = category,
                    ageIneligible = !ageClassifier.canOnboard(category),
                    validationError = null,
                )
            }
        }

        fun back() {
            val current = _uiState.value.currentStep
            val previous = previousAssessmentStep(current) ?: return
            _uiState.update { it.copy(currentStep = previous, validationError = null) }
        }

        /** Advance if the current step validates; optionally record it as skipped. */
        fun next(skip: Boolean = false) {
            val state = _uiState.value
            val error = if (skip) null else validate(state)
            if (error != null) {
                _uiState.update { it.copy(validationError = error) }
                return
            }
            val current = state.currentStep
            val nextStep = nextAssessmentStep(current)
            if (nextStep == null) {
                return
            } else if (nextStep == OnboardingStep.COMPLETION) {
                recordOrigin()
            } else {
                viewModelScope.launch { advanceTo(current, nextStep, skip) }
            }
        }

        private suspend fun advanceTo(
            from: OnboardingStep,
            to: OnboardingStep,
            skipped: Boolean,
        ) {
            // Persist progress + provisional answers so an interruption resumes in place. Never for a
            // below-minimum-age user (no persisted profile/assessment is created for them).
            if (!_uiState.value.ageIneligible) {
                persistProgress(from, to, skipped)
            }
            when (to) {
                OnboardingStep.CLASS_AFFINITY -> computeAffinity()
                OnboardingStep.PLAN_REVIEW -> generatePlan()
                else -> Unit
            }
            _uiState.update { it.copy(currentStep = to, validationError = null) }
        }

        private suspend fun persistProgress(
            from: OnboardingStep,
            to: OnboardingStep,
            skipped: Boolean,
        ) {
            val now = System.currentTimeMillis()
            val existing = onboardingRepository.getState(userId)
            val started = existing?.startedAt ?: now
            val completedSteps = (existing?.completedSteps ?: emptySet()) + if (!skipped) setOf(from) else emptySet()
            val skippedSteps = (existing?.skippedSteps ?: emptySet()) + if (skipped) setOf(from) else emptySet()
            onboardingRepository.saveState(
                userId,
                OnboardingState(
                    currentStep = to,
                    completedSteps = completedSteps,
                    skippedSteps = skippedSteps,
                    startedAt = started,
                ),
            )
            onboardingRepository.saveAssessment(
                _uiState.value.draft.toAssessment(userId, _uiState.value.ageSafetyCategory, now),
            )
        }

        private suspend fun computeAffinity() {
            val state = _uiState.value
            val assessment = state.draft.toAssessment(userId, state.ageSafetyCategory, System.currentTimeMillis())
            val result = affinityAssessor.assess(assessment, classRepository.definitions())
            val selectable =
                selectableClassIds(state.classDefinitions, state.awakeClassIds, result.recommendedClassId)
            // A pick that is no longer awake or recommended cannot be saved, so follow the new recommendation.
            val selected =
                state.draft.selectedClassId?.takeIf { it in selectable } ?: result.recommendedClassId
            _uiState.update {
                it.copy(
                    affinity = result,
                    draft = it.draft.copy(selectedClassId = selected),
                )
            }
        }

        private suspend fun generatePlan() {
            val now = System.currentTimeMillis()
            val assessment = _uiState.value.draft.toAssessment(userId, _uiState.value.ageSafetyCategory, now)
            val candidates =
                questTemplateRepository.getTemplates().mapNotNull { template ->
                    QuestActivityProfileCatalog.forTemplate(template.id)?.let { QuestPlanCandidate(template, it) }
                }
            val plan = planGenerator.generate(assessment, candidates, now)
            val skipped = onboardingRepository.getState(userId)?.skippedSteps ?: emptySet()
            val suggestions = assessmentSuggester.suggest(assessment, skipped)
            _uiState.update { it.copy(plan = plan.copy(assessmentSuggestions = suggestions)) }
        }

        /** Save the origin record and show the closing screen. Completion is marked only after Begin. */
        fun recordOrigin() {
            val state = _uiState.value
            if (state.ageIneligible || state.completed) return
            viewModelScope.launch { recordOriginNow() }
        }

        private suspend fun recordOriginNow() {
            val state = _uiState.value
            if (state.ageIneligible || state.completed) return
            val now = System.currentTimeMillis()
            val category = state.ageSafetyCategory
            val draft = withPreservedDefaults(state.draft)
            playerRepository.ensureLocalPlayer(draft.displayName.ifBlank { "Hunter" })
            onboardingRepository.saveDisplayName(userId, draft.displayName.ifBlank { "Hunter" })
            playerRepository.setWeightUnit(userId, draft.weightUnit)
            onboardingRepository.saveSafetyProfile(userId, category, ageClassifier.socialDefaults(category))
            onboardingRepository.saveAssessment(draft.toAssessment(userId, category, now))
            val assessment = draft.toAssessment(userId, category, now)
            val affinity = affinityAssessor.assess(assessment, classRepository.definitions())
            val selectable =
                selectableClassIds(
                    state.classDefinitions,
                    state.awakeClassIds,
                    affinity.recommendedClassId,
                )
            val selected =
                when {
                    draft.selectedClassId == null -> affinity.recommendedClassId
                    draft.selectedClassId in selectable -> draft.selectedClassId
                    else -> affinity.recommendedClassId
                }
            val ready = state.copy(draft = draft.copy(selectedClassId = selected), affinity = affinity)
            saveClassSelection(ready)
            onboardingRepository.saveAffinity(userId, affinity, now)
            val candidates =
                questTemplateRepository.getTemplates().mapNotNull { template ->
                    QuestActivityProfileCatalog.forTemplate(template.id)?.let { QuestPlanCandidate(template, it) }
                }
            val skipped = onboardingRepository.getState(userId)?.skippedSteps ?: emptySet()
            val plan =
                planGenerator.generate(assessment, candidates, now).copy(
                    assessmentSuggestions = assessmentSuggester.suggest(assessment, skipped),
                )
            onboardingRepository.savePlan(plan)
            initialQuestSchedule.create(userId, plan)
            onboardingRepository.saveState(
                userId,
                (onboardingRepository.getState(userId) ?: OnboardingState(startedAt = now)).copy(
                    currentStep = OnboardingStep.COMPLETION,
                ),
            )
            _uiState.update {
                it.copy(
                    draft = draft.copy(selectedClassId = selected),
                    affinity = affinity,
                    plan = plan,
                    currentStep = OnboardingStep.COMPLETION,
                )
            }
        }

        /** Mark onboarding complete only after the closing screen's Begin action. */
        fun complete() {
            val state = _uiState.value
            if (state.ageIneligible || state.completed) return
            viewModelScope.launch {
                recordOriginNow()
                val now = System.currentTimeMillis()
                onboardingRepository.saveState(
                    userId,
                    (onboardingRepository.getState(userId) ?: OnboardingState(startedAt = now)).copy(
                        currentStep = OnboardingStep.COMPLETION,
                        completedAt = now,
                    ),
                )
                onboardingRepository.markCompleted(userId, ONBOARDING_VERSION)
                _uiState.update { it.copy(completed = true, currentStep = OnboardingStep.COMPLETION) }
            }
        }

        /**
         * Saves the chosen class when it is a definition that is awake or the current recommendation.
         * The recommendation is awakened only when the player picked it and it was not already awake.
         * Runs after [com.ascend.core.domain.repository.PlayerRepository.ensureLocalPlayer] so the
         * awakening row's profile foreign key exists, and before [ClassRepository.setClasses].
         */
        private suspend fun saveClassSelection(state: OnboardingUiState) {
            val selectable =
                selectableClassIds(
                    state.classDefinitions,
                    state.awakeClassIds,
                    state.affinity?.recommendedClassId,
                )
            val selectedId = state.draft.selectedClassId?.takeIf { it in selectable } ?: return
            val affinity = state.affinity
            if (
                affinity != null &&
                selectedId == affinity.recommendedClassId &&
                !awakeningRepository.isAwake(userId, selectedId)
            ) {
                awakeningRepository.awaken(
                    userId = userId,
                    classId = selectedId,
                    source = AwakeningSource.ONBOARDING_RECOMMENDATION,
                    evidenceJson = onboardingAwakeningEvidence(affinity),
                )
            }
            classRepository.setClasses(
                userId,
                selectedId,
                null,
                selectionReason = "onboarding",
                changeSource = ClassChangeSource.ONBOARDING,
            )
        }

        private fun onboardingAwakeningEvidence(affinity: ClassAffinityResult): String =
            awakeningEvidenceJson.encodeToString(
                OnboardingAwakeningEvidence(
                    score = affinity.classScores[affinity.recommendedClassId] ?: 0.0,
                    evidenceKeys = affinity.evidenceKeys,
                ),
            )

        private fun validate(state: OnboardingUiState): String? {
            val d = state.draft
            return when (state.currentStep) {
                OnboardingStep.BASIC_PROFILE ->
                    when {
                        d.displayName.isBlank() -> "Enter a display name to continue."
                        d.ageRange == null -> "Select an age range to continue."
                        !d.safetyAcknowledged -> "Please acknowledge the safety note to continue."
                        else -> null
                    }
                OnboardingStep.TRAINING_BACKGROUND ->
                    if (d.trainingFrequency == null) "Choose how you want to begin." else null
                OnboardingStep.EQUIPMENT_ENVIRONMENT -> if (d.environment == null) "Select where you'll train." else null
                OnboardingStep.AVAILABILITY ->
                    when {
                        d.trainingDays == null -> "Choose how many days you can train."
                        d.sessionDuration == null -> "Choose a typical session length."
                        else -> null
                    }
                OnboardingStep.PHYSIOLOGY_LIMITATIONS ->
                    if (!d.safetyAcknowledged) "Please acknowledge the safety note to continue." else null
                else -> null
            }
        }
    }

private fun resumeAssessmentStep(saved: OnboardingStep?): OnboardingStep =
    when (saved) {
        null, OnboardingStep.WELCOME -> OnboardingStep.WELCOME
        OnboardingStep.BASIC_PROFILE, OnboardingStep.GOALS, OnboardingStep.PHYSIOLOGY_LIMITATIONS ->
            OnboardingStep.BASIC_PROFILE
        OnboardingStep.TRAINING_BACKGROUND, OnboardingStep.ACTIVITY_PREFERENCES,
        OnboardingStep.EQUIPMENT_ENVIRONMENT, OnboardingStep.AVAILABILITY,
        -> OnboardingStep.TRAINING_BACKGROUND
        OnboardingStep.ABILITY_SNAPSHOT, OnboardingStep.CLASS_AFFINITY, OnboardingStep.PLAN_REVIEW ->
            OnboardingStep.ABILITY_SNAPSHOT
        OnboardingStep.COMPLETION -> OnboardingStep.COMPLETION
    }

private fun nextAssessmentStep(current: OnboardingStep): OnboardingStep? =
    when (current) {
        OnboardingStep.WELCOME -> OnboardingStep.BASIC_PROFILE
        OnboardingStep.BASIC_PROFILE -> OnboardingStep.TRAINING_BACKGROUND
        OnboardingStep.TRAINING_BACKGROUND -> OnboardingStep.ABILITY_SNAPSHOT
        OnboardingStep.ABILITY_SNAPSHOT -> OnboardingStep.COMPLETION
        else -> null
    }

private fun previousAssessmentStep(current: OnboardingStep): OnboardingStep? =
    when (current) {
        OnboardingStep.BASIC_PROFILE -> OnboardingStep.WELCOME
        OnboardingStep.TRAINING_BACKGROUND -> OnboardingStep.BASIC_PROFILE
        OnboardingStep.ABILITY_SNAPSHOT -> OnboardingStep.TRAINING_BACKGROUND
        OnboardingStep.COMPLETION -> OnboardingStep.ABILITY_SNAPSHOT
        else -> null
    }

private fun withPreservedDefaults(draft: OnboardingDraft): OnboardingDraft =
    draft.copy(
        primaryGoal = draft.primaryGoal ?: com.ascend.core.model.onboarding.PrimaryGoal.GENERAL_HEALTH,
        environment = draft.environment ?: com.ascend.core.model.onboarding.TrainingEnvironment.HOME,
        trainingDays = draft.trainingDays ?: com.ascend.core.model.onboarding.TrainingDaysPerWeek.FLEXIBLE,
        sessionDuration = draft.sessionDuration ?: com.ascend.core.model.onboarding.SessionDuration.MIN_20_30,
        trainingFrequency =
            draft.trainingFrequency
                ?: com.ascend.core.model.onboarding.TrainingFrequency.NEW_OR_RETURNING,
    )

private val awakeningEvidenceJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class OnboardingAwakeningEvidence(
    val score: Double,
    val evidenceKeys: List<String>,
)
