package com.ascend.feature.ascended.classsheet

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.common.BuildFlags
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.data.repository.BuildProfileRepositoryImpl
import com.ascend.core.data.repository.ClassAwakeningRepositoryImpl
import com.ascend.core.data.repository.ClassRepositoryImpl
import com.ascend.core.data.repository.PlayerRepositoryImpl
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.designsystem.sigil.ClassKey
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.progression.LevelCalculator
import com.ascend.core.model.ClassChangeSource
import com.ascend.core.model.ClassSlot
import com.ascend.core.model.XpSourceType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
private class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ClassSheetViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var db: AscendDatabase
    private lateinit var classes: ClassRepositoryImpl
    private lateinit var awakening: ClassAwakeningRepositoryImpl
    private lateinit var buildProfile: BuildProfileRepositoryImpl
    private lateinit var player: PlayerRepositoryImpl
    private lateinit var collectors: CoroutineScope

    private val userId = LOCAL_USER_ID

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db =
            Room.inMemoryDatabaseBuilder(ctx, AscendDatabase::class.java)
                .setQueryExecutor(mainRule.dispatcher.asExecutor())
                .setTransactionExecutor(mainRule.dispatcher.asExecutor())
                .allowMainThreadQueries()
                .build()
        classes = ClassRepositoryImpl(db, db.classDao(), LevelCalculator())
        awakening = ClassAwakeningRepositoryImpl(db.classAwakeningDao(), db.classDao(), BuildFlags(isDebug = false))
        buildProfile = BuildProfileRepositoryImpl(db.buildProfileDao())
        player = PlayerRepositoryImpl(db, db.playerDao(), LevelCalculator())
        collectors = CoroutineScope(mainRule.dispatcher)
        runBlocking {
            db.playerDao().upsertProfile(
                UserProfileEntity(id = userId, displayName = "Tester", createdAt = 0, updatedAt = 0),
            )
            classes.seedDefinitions()
            // Fresh Strength onboarding lands on Berserker.
            classes.setClasses(userId, "berserker", null, "onboarding", ClassChangeSource.ONBOARDING)
        }
    }

    @After
    fun tearDown() {
        collectors.cancel()
        db.close()
    }

    private fun idle() = mainRule.dispatcher.scheduler.advanceUntilIdle()

    /** A ViewModel with a live collector so its WhileSubscribed state flow is hot. */
    private fun activeViewModel(): ClassSheetViewModel {
        val vm = ClassSheetViewModel(classes, awakening, buildProfile, player)
        collectors.launch { vm.uiState.collect {} }
        idle()
        return vm
    }

    private fun primaryHistory() =
        runBlocking { classes.getHistory(userId) }.filter { it.slot == ClassSlot.PRIMARY }

    @Test
    fun `lists all seven classes with awake and locked state`() {
        val state = activeViewModel().uiState.value
        assertEquals(7, state.entries.size)
        val byId = state.entries.associateBy { it.id }
        assertTrue(byId.getValue("berserker").awake)
        assertTrue(byId.getValue("monk").awake)
        assertTrue(byId.getValue("mage").awake)
        listOf("assassin", "fighter", "ranger", "guardian").forEach { id ->
            assertFalse("$id should be locked", byId.getValue(id).awake)
        }
        // Each class shows its own catalog sigil (D1), never a shared Neutral.
        assertEquals(ClassKey.ASSASSIN, byId.getValue("assassin").classKey)
        assertEquals(ClassKey.GUARDIAN, byId.getValue("guardian").classKey)
        assertEquals("berserker", state.equippedId)
    }

    @Test
    fun `equipping an awake class sets it as primary with MANUAL source`() {
        val vm = activeViewModel()
        vm.equip("monk")
        idle()
        val selection = runBlocking { classes.getSelection(userId) }
        assertEquals("monk", selection.primaryClassId)
        assertEquals(ClassChangeSource.MANUAL.name, selection.changeSource)
        assertEquals("class_sheet", selection.selectionReason)
    }

    @Test
    fun `equipping a locked class is refused and writes nothing`() {
        val vm = activeViewModel()
        vm.equip("assassin")
        idle()
        val selection = runBlocking { classes.getSelection(userId) }
        assertEquals("berserker", selection.primaryClassId)
        assertTrue(vm.uiState.value.message?.contains("Assassin") == true)
        // No history row for assassin was written.
        assertFalse(primaryHistory().any { it.classId == "assassin" })
    }

    @Test
    fun `switching classes keeps class xp and proficiency ledgers`() {
        runBlocking {
            awakening.awaken(userId, "ranger", AwakeningSource.BUILD_AFFINITY)
            classes.awardClassXp(userId, "berserker", 200, XpSourceType.WORKOUT_COMPLETION, "w1")
            classes.awardProficiency(userId, "FORCE", 40, XpSourceType.WORKOUT_COMPLETION, "w1")
            classes.awardClassXp(userId, "ranger", 120, XpSourceType.WORKOUT_COMPLETION, "w2")
        }
        val vm = activeViewModel()
        vm.equip("ranger")
        idle()
        vm.equip("berserker")
        idle()
        runBlocking {
            assertEquals(200L, classes.totalClassXp(userId, "berserker"))
            assertEquals(40L, classes.totalProficiency(userId, "FORCE"))
            assertEquals(120L, classes.totalClassXp(userId, "ranger"))
        }
    }

    @Test
    fun `equipping the current class is a no-op`() {
        val before = primaryHistory().size
        val vm = activeViewModel()
        vm.equip("berserker")
        idle()
        assertEquals(before, primaryHistory().size)
        assertEquals("berserker", runBlocking { classes.getSelection(userId) }.primaryClassId)
    }

    @Test
    fun `a secondary equal to the new primary is cleared`() {
        runBlocking { classes.setClasses(userId, "berserker", "monk", "onboarding", ClassChangeSource.ONBOARDING) }
        val vm = activeViewModel()
        vm.equip("monk")
        idle()
        val selection = runBlocking { classes.getSelection(userId) }
        assertEquals("monk", selection.primaryClassId)
        assertNull(selection.secondaryClassId)
    }

    @Test
    fun `a class awakened while the sheet is open becomes selectable`() {
        val vm = activeViewModel()
        assertFalse(vm.uiState.value.entries.first { it.id == "guardian" }.awake)
        runBlocking { awakening.awaken(userId, "guardian", AwakeningSource.BUILD_AFFINITY) }
        idle()
        assertTrue(vm.uiState.value.entries.first { it.id == "guardian" }.awake)
        vm.equip("guardian")
        idle()
        assertEquals("guardian", runBlocking { classes.getSelection(userId) }.primaryClassId)
    }

    @Test
    fun `class history records the switch from the class sheet`() {
        val vm = activeViewModel()
        vm.equip("monk")
        idle()
        val history = primaryHistory()
        val current = history.last()
        assertEquals("monk", current.classId)
        assertEquals(ClassChangeSource.MANUAL.name, current.changeSource)
        assertEquals("class_sheet", current.selectionReason)
        assertNull(current.endedAt)
    }
}
