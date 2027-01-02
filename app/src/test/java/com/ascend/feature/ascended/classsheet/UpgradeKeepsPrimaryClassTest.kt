package com.ascend.feature.ascended.classsheet

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ascend.core.data.repository.ClassRepositoryImpl
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.UserProfileEntity
import com.ascend.core.domain.progression.LevelCalculator
import com.ascend.core.model.ClassChangeSource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * An upgrade install keeps the previously selected primary class. PR 7 adds no Room change (schema
 * stays v18), so the selection simply lives on disk: a file-backed database closed and reopened at
 * the same version — an upgrade with no migration — reads the same primary back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class UpgradeKeepsPrimaryClassTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "ascend_upgrade_test.db"
    private val userId = "u1"

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun openDatabase(): AscendDatabase =
        Room.databaseBuilder(context, AscendDatabase::class.java, dbName).allowMainThreadQueries().build()

    @Test
    fun `the selected primary class survives a database close and reopen`() =
        runBlocking {
            // First launch: seed classes and equip Monk the way the class sheet does.
            var db = openDatabase()
            db.playerDao().upsertProfile(
                UserProfileEntity(id = userId, displayName = "Tester", createdAt = 0, updatedAt = 0),
            )
            var classes = ClassRepositoryImpl(db, db.classDao(), LevelCalculator())
            classes.seedDefinitions()
            classes.setClasses(userId, "monk", null, "class_sheet", ClassChangeSource.MANUAL)
            assertEquals("monk", classes.getSelection(userId).primaryClassId)
            db.close()

            // Upgrade install / relaunch: same on-disk schema (v18), no migration runs.
            db = openDatabase()
            classes = ClassRepositoryImpl(db, db.classDao(), LevelCalculator())
            val restored = classes.getSelection(userId)
            assertEquals("monk", restored.primaryClassId)
            assertEquals(ClassChangeSource.MANUAL.name, restored.changeSource)
            db.close()
        }
}
