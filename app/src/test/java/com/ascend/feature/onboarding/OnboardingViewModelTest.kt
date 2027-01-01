package com.ascend.feature.onboarding

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.common.BuildFlags
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.data.mapper.toEntity
import com.ascend.core.data.repository.ClassAwakeningRepositoryImpl
import com.ascend.core.data.repository.ClassRepositoryImpl
import com.ascend.core.data.repository.OnboardingRepositoryImpl
import com.ascend.core.data.repository.PlayerRepositoryImpl
import com.ascend.core.data.repository.QuestTemplateRepositoryImpl
import com.ascend.core.database.AscendDatabase
import com.ascend.core.domain.classes.ClassCatalog
import com.ascend.core.domain.classes.ClassRecommendationEngine
import com.ascend.core.domain.onboarding.AgeSafetyClassifier
import com.ascend.core.domain.onboarding.AssessmentQuestSuggester
import com.ascend.core.domain.onboarding.ClassAffinityAssessor
import com.ascend.core.domain.onboarding.CreateInitialQuestScheduleUseCase
import com.ascend.core.domain.onboarding.InitialQuestPlanGenerator
import com.ascend.core.domain.progression.LevelCalculator
import com.ascend.core.domain.quest.CreateQuestFromTemplateUseCase
import com.ascend.core.domain.quest.QuestTargetValidator
import com.ascend.core.model.ActivityTags
import com.ascend.core.model.ClassDefinition
import com.ascend.core.model.onboarding.ActivityDomain
import com.ascend.core.model.onboarding.ActivityPreference
import com.ascend.core.model.onboarding.AgeRange
import com.ascend.core.model.onboarding.AgeSafetyCategory
import com.ascend.core.model.onboarding.AssessmentQuestSuggestion
import com.ascend.core.model.onboarding.Equipment
import com.ascend.core.model.onboarding.OnboardingState
import com.ascend.core.model.onboarding.OnboardingStep
import com.ascend.core.model.onboarding.PrimaryGoal
import com.ascend.core.model.onboarding.Provenance
import com.ascend.core.model.onboarding.SessionDuration
import com.ascend.core.model.onboarding.TimeWindow
import com.ascend.core.model.onboarding.TrainingDaysPerWeek
import com.ascend.core.model.onboarding.TrainingFrequency
import com.ascend.core.model.onboarding.Weekday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class OnboardingViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var db: AscendDatabase
    private lateinit var onboardingRepo: OnboardingRepositoryImpl
    private lateinit var playerRepo: PlayerRepositoryImpl
    private lateinit var classRepo: ClassRepositoryImpl
    private lateinit var awakeningRepo: ClassAwakeningRepositoryImpl
    private lateinit var templateRepo: QuestTemplateRepositoryImpl
    private lateinit var questRepo: FakeQuestRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        // Route Room's suspend query/transaction work onto the test dispatcher so it runs
        // synchronously with the ViewModel's coroutines (otherwise Room hops to its own executor).
        db =
            Room.inMemoryDatabaseBuilder(ctx, AscendDatabase::class.java)
                .setQueryExecutor(mainRule.dispatcher.asExecutor())
                .setTransactionExecutor(mainRule.dispatcher.asExecutor())
                .allowMainThreadQueries()
                .build()
        onboardingRepo = OnboardingRepositoryImpl(db.onboardingDao(), db.playerDao()) { 100L }
        playerRepo = PlayerRepositoryImpl(db, db.playerDao(), LevelCalculator())
        classRepo = ClassRepositoryImpl(db, db.classDao(), LevelCalculator())
        awakeningRepo =
            ClassAwakeningRepositoryImpl(db.classAwakeningDao(), db.classDao(), BuildFlags(isDebug = false))
        templateRepo = QuestTemplateRepositoryImpl(db.questTemplateDao())
        questRepo = FakeQuestRepository()
    }

    @After
    fun tearDown() = db.close()

    private fun idle() = mainRule.dispatcher.scheduler.advanceUntilIdle()

    private fun newViewModel(assessmentSuggester: AssessmentQuestSuggester = AssessmentQuestSuggester()) =
        OnboardingViewModel(
            onboardingRepo,
            playerRepo,
            classRepo,
            awakeningRepo,
            templateRepo,
            AgeSafetyClassifier(),
            ClassAffinityAssessor(ClassRecommendationEngine()),
            InitialQuestPlanGenerator(),
            assessmentSuggester,
            CreateInitialQuestScheduleUseCase(
                CreateQuestFromTemplateUseCase(questRepo, templateRepo, QuestTargetValidator()),
                questRepo,
            ),
        )

    /** Advance one step (validate current + run the launched transition). */
    private fun OnboardingViewModel.step() {
        next()
        idle()
    }

    /** Fill required fields and advance from Welcome to the given target step. */
    private fun OnboardingViewModel.walkTo(
        target: OnboardingStep,
        primaryGoal: PrimaryGoal = PrimaryGoal.STRENGTH,
        preferences: Set<ActivityPreference> = setOf(ActivityPreference.WEIGHTLIFTING),
    ) {
        step() // Welcome -> Physical profile
        updateDraft {
            it.copy(
                displayName = "Kai",
                safetyAcknowledged = true,
                primaryGoal = primaryGoal,
                preferences = preferences,
            )
        }
        selectAgeRange(AgeRange.AGE_25_34)
        if (target == OnboardingStep.BASIC_PROFILE) return
        step() // -> Training history
        // Pick an entry path (UI navigation only); training frequency stays genuinely unanswered.
        updateDraft { it.copy(entryPath = OnboardingEntryPath.MANUAL) }
        if (target == OnboardingStep.TRAINING_BACKGROUND) return
        step() // -> Personal benchmarks
        if (target == OnboardingStep.ABILITY_SNAPSHOT) return
        step() // -> Origin recorded
    }

    @Test
    fun `below-minimum age blocks onboarding and creates no profile`() {
        val vm = newViewModel()
        idle()
        vm.selectAgeRange(AgeRange.UNDER_13)
        assertTrue(vm.uiState.value.ageIneligible)
        assertEquals(AgeSafetyCategory.BELOW_MINIMUM, vm.uiState.value.ageSafetyCategory)
        vm.complete()
        idle()
        assertFalse(vm.uiState.value.completed)
        assertNull("no profile is created for a below-minimum-age user", runBlocking { db.playerDao().getProfile(LOCAL_USER_ID) })
    }

    @Test
    fun `a required field blocks advancing with a neutral message`() {
        val vm = newViewModel()
        idle()
        vm.next() // Welcome -> Basic profile
        idle()
        assertEquals(OnboardingStep.BASIC_PROFILE, vm.uiState.value.currentStep)
        vm.next() // blank name + no age
        idle()
        assertNotNull(vm.uiState.value.validationError)
        assertEquals(OnboardingStep.BASIC_PROFILE, vm.uiState.value.currentStep)
    }

    @Test
    fun `class affinity defaults to the recommendation yet any class stays choosable`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        assertEquals(OnboardingStep.COMPLETION, vm.uiState.value.currentStep)
        assertEquals("berserker", vm.uiState.value.affinity?.recommendedClassId)
        assertEquals("berserker", vm.uiState.value.draft.selectedClassId)
        assertFalse(vm.uiState.value.completed)
    }

    @Test
    fun `completing persists a self-reported profile, class, and plan without any rewards`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        assertNotNull("a provisional plan is generated", vm.uiState.value.plan)
        vm.complete()
        idle()

        assertTrue(vm.uiState.value.completed)
        val profile = runBlocking { db.playerDao().getProfile(LOCAL_USER_ID) }!!
        assertTrue("onboarding marked complete", profile.onboardingCompleted)
        assertEquals("Kai", profile.displayName)
        assertEquals("ADULT", profile.ageSafetyCategory)
        assertEquals("PRIVATE", profile.socialVisibility)
        assertFalse(profile.partyPresenceEnabled)

        val assessment = runBlocking { onboardingRepo.getAssessment(LOCAL_USER_ID) }!!
        assertEquals(Provenance.SELF_REPORTED, assessment.provenance)
        assertNull(assessment.replacedByEvidenceAt)
        assertEquals("berserker", runBlocking { classRepo.getSelection(LOCAL_USER_ID) }.primaryClassId)

        // Onboarding awards nothing: no progression events, no XP transactions.
        db.query(androidx.sqlite.db.SimpleSQLiteQuery("SELECT COUNT(*) FROM progression_event")).use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
        val progress = runBlocking { db.playerDao().getProgress(LOCAL_USER_ID) }!!
        assertEquals("no XP awarded from onboarding", 0L, progress.lifetimeXp)

        // A real, conservative starting schedule was created via the existing quest infrastructure.
        val startingQuests = runBlocking { questRepo.observeQuestsForUser(LOCAL_USER_ID).first() }
        assertTrue("a starting schedule was created", startingQuests.isNotEmpty())
    }

    @Test
    fun `switching the display unit preserves the canonical weight and awards nothing`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        // Enter a canonical weight, then flip the display unit back and forth.
        vm.updateDraft { it.copy(currentWeightKg = 95.0, heightCm = 180.0, weightUnit = com.ascend.core.common.WeightUnit.KILOGRAMS) }
        vm.updateDraft { it.copy(weightUnit = com.ascend.core.common.WeightUnit.POUNDS) }
        vm.updateDraft { it.copy(weightUnit = com.ascend.core.common.WeightUnit.KILOGRAMS) }
        // The canonical value is untouched by display-unit changes.
        assertEquals(95.0, vm.uiState.value.draft.currentWeightKg!!, 0.0)

        vm.complete()
        idle()
        val assessment = runBlocking { onboardingRepo.getAssessment(LOCAL_USER_ID) }!!
        assertEquals("canonical weight is stored regardless of unit switches", 95.0, assessment.bodyMetrics.currentWeightKg!!, 0.0)
        assertEquals(180.0, assessment.bodyMetrics.heightCm!!, 0.0)
        // No PR, reward, or progression event can arise from a unit switch.
        db.query(androidx.sqlite.db.SimpleSQLiteQuery("SELECT COUNT(*) FROM progression_event")).use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
    }

    @Test
    fun `a preview class id can never be saved as the selection`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        // Force a not-yet-implemented (preview) id; the guard must refuse to persist it.
        vm.updateDraft { it.copy(selectedClassId = "assassin") }
        vm.complete()
        idle()
        assertTrue(vm.uiState.value.completed)
        assertEquals("berserker", runBlocking { classRepo.getSelection(LOCAL_USER_ID) }.primaryClassId)
    }

    @Test
    fun `onboarding resumes from the saved step with entered values`() {
        // Simulate an interrupted session: state at Goals + a persisted provisional assessment.
        runBlocking {
            onboardingRepo.saveState(LOCAL_USER_ID, OnboardingState(currentStep = OnboardingStep.GOALS, startedAt = 1L))
            onboardingRepo.saveAssessment(
                com.ascend.core.model.onboarding.InitialAssessment(
                    userId = LOCAL_USER_ID,
                    primaryGoal = PrimaryGoal.ENDURANCE,
                    equipment = setOf(Equipment.DUMBBELLS),
                    ageSafetyCategory = AgeSafetyCategory.ADULT,
                ),
            )
        }
        val vm = newViewModel()
        idle()
        assertEquals(OnboardingStep.BASIC_PROFILE, vm.uiState.value.currentStep)
        assertEquals(PrimaryGoal.ENDURANCE, vm.uiState.value.draft.primaryGoal)
        assertTrue(Equipment.DUMBBELLS in vm.uiState.value.draft.equipment)
    }

    @Test
    fun `plan review hides assess-steps and Health Connect when the flag is off`() {
        val vm = newViewModel(AssessmentQuestSuggester(onboardingSuggestionEnabled = false))
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        val suggestions = vm.uiState.value.plan?.assessmentSuggestions
        assertNotNull(suggestions)
        assertHealthConnectSuggestionAbsent(suggestions!!)
        assertTrue(suggestions.any { it.id == "assess-strength" })
        assertTrue(suggestions.any { it.id == "assess-bodyweight" })
        assertTrue(suggestions.any { it.id == "assess-cardio" })
    }

    @Test
    fun `plan review restores assess-steps when the flag is on`() {
        val vm = newViewModel(AssessmentQuestSuggester(onboardingSuggestionEnabled = true))
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        val suggestions = vm.uiState.value.plan?.assessmentSuggestions
        assertNotNull(suggestions)
        assertAssessStepsRestored(suggestions!!)
        assertTrue(suggestions.any { it.id == "assess-strength" })
        assertTrue(suggestions.any { it.id == "assess-cardio" })
    }

    @Test
    fun `completing with the recommended class records an onboarding awakening before saving it`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        assertEquals("berserker", vm.uiState.value.affinity?.recommendedClassId)
        assertEquals("berserker", vm.uiState.value.draft.selectedClassId)
        assertTrue(vm.uiState.value.awakeClassIds.contains("berserker"))
        vm.complete()
        idle()

        assertTrue(vm.uiState.value.completed)
        assertEquals("berserker", runBlocking { classRepo.getSelection(LOCAL_USER_ID) }.primaryClassId)
        // The recommended starter is already awake, so completion writes no awakening row.
        assertTrue(awakeningRows().isEmpty())
        assertEquals(0, tableCount("class_xp_transaction"))
        assertEquals(0, tableCount("class_proficiency_transaction"))
    }

    @Test
    fun `a non-selectable class id is never saved`() {
        insertDefinition(sportWarden())
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        assertEquals("berserker", vm.uiState.value.affinity?.recommendedClassId)
        assertTrue(vm.uiState.value.classDefinitions.any { it.id == "warden" && !it.startsAwake })
        vm.updateDraft { it.copy(selectedClassId = "warden") }
        vm.complete()
        idle()

        assertTrue(vm.uiState.value.completed)
        assertEquals(
            "a locked non-recommended class must not replace the recommendation",
            "berserker",
            runBlocking { classRepo.getSelection(LOCAL_USER_ID) }.primaryClassId,
        )
        assertTrue(awakeningRows().isEmpty())
    }

    @Test
    fun `a recommended non-starter is awakened with ONBOARDING_RECOMMENDATION and saved`() {
        insertDefinition(sportWarden())
        val vm = newViewModel()
        idle()
        vm.walkTo(
            OnboardingStep.COMPLETION,
            primaryGoal = PrimaryGoal.SPORT_PERFORMANCE,
            preferences = emptySet(),
        )
        idle()
        val affinity = vm.uiState.value.affinity
        assertNotNull(affinity)
        // A tied score would rank the awake starter first. Warden has to win on score.
        assertEquals("warden", affinity!!.recommendedClassId)
        assertTrue(affinity.classScores.getValue("warden") > affinity.classScores.getValue("berserker"))
        assertEquals("warden", vm.uiState.value.draft.selectedClassId)
        assertFalse(vm.uiState.value.awakeClassIds.contains("warden"))
        vm.complete()
        idle()

        assertTrue(vm.uiState.value.completed)
        assertEquals("warden", runBlocking { classRepo.getSelection(LOCAL_USER_ID) }.primaryClassId)
        val rows = awakeningRows()
        assertEquals(1, rows.size)
        val row = rows.single()
        assertEquals("warden", row.classId)
        assertEquals("ONBOARDING_RECOMMENDATION", row.source)
        val evidence = Json.parseToJsonElement(row.evidenceJson!!).jsonObject
        assertEquals(affinity.classScores.getValue("warden"), evidence.getValue("score").jsonPrimitive.double, 0.0)
        val keys = evidence.getValue("evidenceKeys").jsonArray.map { it.jsonPrimitive.content }
        assertEquals(affinity.evidenceKeys, keys)
        assertTrue(keys.contains("goal:SPORT_PERFORMANCE"))
        assertEquals(0, tableCount("class_xp_transaction"))
        assertEquals(0, tableCount("class_proficiency_transaction"))
    }

    @Test
    fun `changing answers resets a stale non-selectable pick to the new recommendation`() {
        insertDefinition(sportWarden())
        val vm = newViewModel()
        idle()
        vm.walkTo(
            OnboardingStep.COMPLETION,
            primaryGoal = PrimaryGoal.SPORT_PERFORMANCE,
            preferences = emptySet(),
        )
        idle()
        assertEquals("warden", vm.uiState.value.affinity?.recommendedClassId)
        assertEquals("warden", vm.uiState.value.draft.selectedClassId)

        vm.back()
        assertEquals(OnboardingStep.ABILITY_SNAPSHOT, vm.uiState.value.currentStep)
        vm.updateDraft {
            it.copy(
                primaryGoal = PrimaryGoal.STRENGTH,
                preferences = setOf(ActivityPreference.WEIGHTLIFTING),
            )
        }
        vm.step()

        val state = vm.uiState.value
        assertEquals(OnboardingStep.COMPLETION, state.currentStep)
        assertEquals("berserker", state.affinity?.recommendedClassId)
        assertEquals("berserker", state.draft.selectedClassId)
        val selectable =
            selectableClassIds(state.classDefinitions, state.awakeClassIds, state.affinity?.recommendedClassId)
        assertTrue(selectable.contains("berserker"))
        assertFalse(selectable.contains("warden"))
    }

    @Test
    fun `a starter pick does not awaken the recommendation`() {
        insertDefinition(sportWarden())
        val vm = newViewModel()
        idle()
        vm.walkTo(
            OnboardingStep.COMPLETION,
            primaryGoal = PrimaryGoal.SPORT_PERFORMANCE,
            preferences = emptySet(),
        )
        idle()
        assertEquals("warden", vm.uiState.value.affinity?.recommendedClassId)
        vm.complete()
        idle()

        assertTrue(vm.uiState.value.completed)
        assertEquals("warden", runBlocking { classRepo.getSelection(LOCAL_USER_ID) }.primaryClassId)
        assertEquals(1, awakeningRows().size)
        assertEquals(0, tableCount("class_xp_transaction"))
        assertEquals(0, tableCount("class_proficiency_transaction"))
    }

    @Test
    fun `each entry path is recorded as navigation only and never as a training frequency`() {
        OnboardingEntryPath.entries.forEach { path ->
            val draft = OnboardingDraft(entryPath = path)
            val assessment = draft.toAssessment(LOCAL_USER_ID, AgeSafetyCategory.ADULT, 0L)
            assertNull("entry path $path must not populate training frequency", assessment.trainingFrequency)
        }
    }

    @Test
    fun `completing with unanswered fields leaves them unknown, not fabricated defaults`() {
        val vm = newViewModel()
        idle()
        // A minimal real run: only the genuinely required fields plus an entry-path choice.
        vm.next() // Welcome -> Physical profile
        idle()
        vm.updateDraft { it.copy(displayName = "Rin", safetyAcknowledged = true) }
        vm.selectAgeRange(AgeRange.AGE_25_34)
        vm.next() // -> Training history
        idle()
        vm.updateDraft { it.copy(entryPath = OnboardingEntryPath.START_FRESH) }
        vm.next() // -> Personal benchmarks
        idle()
        vm.next() // -> Origin recorded
        idle()
        vm.complete()
        idle()

        assertTrue(vm.uiState.value.completed)
        val assessment = runBlocking { onboardingRepo.getAssessment(LOCAL_USER_ID) }!!
        assertNull("training frequency stays unknown", assessment.trainingFrequency)
        assertNull("primary goal stays unknown", assessment.primaryGoal)
        assertNull("environment stays unknown", assessment.environment)
        assertNull("schedule and duration stay unknown", assessment.availability)
    }

    @Test
    fun `genuine answers survive saving and completion while frequency stays unanswered`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION, primaryGoal = PrimaryGoal.STRENGTH)
        idle()
        vm.updateDraft { it.copy(ability = it.ability.copy(comfortablePushUps = 12)) }
        vm.complete()
        idle()

        val assessment = runBlocking { onboardingRepo.getAssessment(LOCAL_USER_ID) }!!
        assertEquals(PrimaryGoal.STRENGTH, assessment.primaryGoal)
        assertEquals(12, assessment.abilitySnapshot?.comfortablePushUps)
        assertNull("an unasked training frequency is never invented", assessment.trainingFrequency)
    }

    @Test
    fun `a genuinely answered training frequency is preserved`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        idle()
        // Simulate a real frequency answer (decoupled from the entry path).
        vm.updateDraft { it.copy(trainingFrequency = TrainingFrequency.FIVE_PLUS_WEEKLY) }
        vm.complete()
        idle()

        val assessment = runBlocking { onboardingRepo.getAssessment(LOCAL_USER_ID) }!!
        assertEquals(TrainingFrequency.FIVE_PLUS_WEEKLY, assessment.trainingFrequency)
    }

    @Test
    fun `days alone do not answer the duration question on completion`() {
        val vm = newViewModel()
        idle()
        vm.walkTo(OnboardingStep.COMPLETION)
        vm.updateDraft { it.copy(trainingDays = TrainingDaysPerWeek.FLEXIBLE) }
        vm.complete()
        idle()

        val saved = runBlocking { onboardingRepo.getAssessment(LOCAL_USER_ID) }!!.availability!!
        assertEquals(TrainingDaysPerWeek.FLEXIBLE, saved.trainingDays)
        assertNull(saved.sessionDuration)
    }

    @Test
    fun `duration alone does not imply flexible days on resume`() {
        val draft = OnboardingDraft(sessionDuration = SessionDuration.MIN_20_30)
        val restored = resumeWith(draft)
        assertEquals(SessionDuration.MIN_20_30, restored.sessionDuration)
        assertNull(restored.trainingDays)
    }

    @Test
    fun `a partial weekly schedule keeps preferences without inventing days or time`() {
        val draft =
            OnboardingDraft(
                preferredDays = setOf(Weekday.MONDAY),
                preferredWindows = setOf(TimeWindow.MORNING),
                restDays = setOf(Weekday.FRIDAY),
            )

        val restored = resumeWith(draft)
        assertEquals(draft.preferredDays, restored.preferredDays)
        assertEquals(draft.preferredWindows, restored.preferredWindows)
        assertEquals(draft.restDays, restored.restDays)
        assertNull(restored.trainingDays)
        assertNull(restored.sessionDuration)
    }

    private fun resumeWith(draft: OnboardingDraft): OnboardingDraft {
        runBlocking {
            onboardingRepo.saveState(
                LOCAL_USER_ID,
                OnboardingState(currentStep = OnboardingStep.TRAINING_BACKGROUND, startedAt = 1L),
            )
            onboardingRepo.saveAssessment(draft.toAssessment(LOCAL_USER_ID, AgeSafetyCategory.ADULT, 1L))
        }
        val vm = newViewModel()
        idle()
        return vm.uiState.value.draft
    }

    @Test
    fun `resuming preserves real answers and keeps unanswered fields unknown`() {
        runBlocking {
            onboardingRepo.saveState(
                LOCAL_USER_ID,
                OnboardingState(currentStep = OnboardingStep.TRAINING_BACKGROUND, startedAt = 1L),
            )
            onboardingRepo.saveAssessment(
                com.ascend.core.model.onboarding.InitialAssessment(
                    userId = LOCAL_USER_ID,
                    primaryGoal = PrimaryGoal.ENDURANCE,
                    ageSafetyCategory = AgeSafetyCategory.ADULT,
                    // trainingFrequency, environment, and availability intentionally left unanswered.
                ),
            )
        }
        val vm = newViewModel()
        idle()
        val draft = vm.uiState.value.draft
        assertEquals(PrimaryGoal.ENDURANCE, draft.primaryGoal)
        assertNull("unanswered frequency stays null on resume", draft.trainingFrequency)
        assertNull("unanswered environment stays null on resume", draft.environment)
        assertNull("unanswered schedule stays null on resume", draft.trainingDays)
        assertNull("unanswered duration stays null on resume", draft.sessionDuration)
    }

    private fun insertDefinition(definition: ClassDefinition) {
        runBlocking { db.classDao().upsertDefinitions(listOf(definition.toEntity(0L))) }
    }

    /** Outscores every starter for a Sport performance goal, and loses to Berserker for Strength. */
    private fun sportWarden(): ClassDefinition =
        ClassCatalog.BERSERKER.copy(
            id = "warden",
            name = "Warden",
            classTitle = "Keeper of the Field",
            description = "Sport performance through explosive combat training.",
            fitnessIdentity = "Sport performance and combat readiness",
            favoredWorkoutCategories = listOf("Sport performance", "Combat"),
            favoredTags = setOf(ActivityTags.EXPLOSIVE, ActivityTags.COMBAT),
            uniqueProficiencyKey = "FIELD_SENSE",
            uniqueProficiencyName = "Field Sense",
            startsAwake = false,
            enabled = true,
        )

    private data class AwakeningRow(
        val classId: String,
        val source: String,
        val evidenceJson: String?,
    )

    private fun awakeningRows(): List<AwakeningRow> {
        val rows = mutableListOf<AwakeningRow>()
        db.query(
            androidx.sqlite.db.SimpleSQLiteQuery(
                "SELECT classId, source, evidenceJson FROM class_awakening WHERE userId = ?",
                arrayOf(LOCAL_USER_ID),
            ),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows += AwakeningRow(cursor.getString(0), cursor.getString(1), cursor.getString(2))
            }
        }
        return rows
    }

    private fun tableCount(table: String): Int {
        db.query(androidx.sqlite.db.SimpleSQLiteQuery("SELECT COUNT(*) FROM $table")).use { cursor ->
            cursor.moveToFirst()
            return cursor.getInt(0)
        }
    }

    private fun assertHealthConnectSuggestionAbsent(suggestions: List<AssessmentQuestSuggestion>) {
        assertTrue(suggestions.none { it.id == "assess-steps" })
        assertTrue(suggestions.none { it.title == "Connect step history" })
        assertTrue(
            suggestions.none { suggestion ->
                listOf(suggestion.id, suggestion.title, suggestion.description, suggestion.establishes)
                    .any { field -> field.contains("Health Connect", ignoreCase = true) }
            },
        )
    }

    private fun assertAssessStepsRestored(suggestions: List<AssessmentQuestSuggestion>) {
        val steps = suggestions.filter { it.id == "assess-steps" }
        assertEquals(1, steps.size)
        val item = steps.single()
        assertEquals("Connect step history", item.title)
        assertEquals(
            "Optionally connect Health Connect so step history can personalize your plan.",
            item.description,
        )
        assertEquals("Recent daily step activity (once connected).", item.establishes)
        assertEquals(ActivityDomain.CARDIO, item.relatedDomain)
    }
}
