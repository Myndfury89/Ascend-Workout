package com.ascend.linked

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.database.AscendDatabase
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.classes.ClassAwakeningRepository
import com.ascend.core.domain.classes.TrainingDay
import com.ascend.core.domain.classes.TrainingPaths
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.model.AttributeType
import com.ascend.core.model.ClassChangeSource
import com.ascend.core.model.Workout
import com.ascend.core.model.WorkoutSet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

internal val permission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

private fun WorkoutSet.path(): String =
    when {
        exerciseName.contains("boxing", true) -> "fighter"
        weight != null -> "berserker"
        exerciseId in setOf("ex-mobility", "ex-stretch") -> "mage"
        exerciseId in setOf("ex-burpee", "ex-jumpingjack", "ex-jumprope") -> "assassin"
        primaryAttribute == AttributeType.ENDURANCE -> "ranger"
        primaryAttribute == AttributeType.RECOVERY -> "mage"
        primaryAttribute == AttributeType.AGILITY -> "assassin"
        else -> "monk"
    }

private fun Workout.vote(tags: Map<String, String>): TrainingDay? {
    val day = Instant.ofEpochMilli(performedAt).atZone(ZoneId.systemDefault()).toLocalDate()
    val votes = sets.map { tags[it.exerciseId] ?: it.path() }
    return TrainingPaths.winner(votes, null)?.let { TrainingDay(day, it) }
}

@HiltViewModel
internal class TrainingModel
    @Inject
    constructor(
        private val app: Application,
        private val db: AscendDatabase,
        private val workouts: WorkoutRepository,
        private val classes: ClassRepository,
        private val awakenings: ClassAwakeningRepository,
    ) : ViewModel() {
        private val prefs = app.getSharedPreferences("training_sources", 0)
        private val lock = Mutex()
        private val joined = prefs.getLong("joined", System.currentTimeMillis())
        var linked by mutableStateOf(prefs.getBoolean("linked", false))
            private set
        var history by mutableStateOf(prefs.getBoolean("history", false))
            private set
        var message by mutableStateOf("")
        var identity by mutableStateOf<String?>(null)
            private set

        init {
            prefs.edit().putLong("joined", joined).apply()
        }

        fun disconnect() {
            linked = false
            history = false
            prefs.edit().putBoolean("linked", false).putBoolean("history", false).apply()
            message = "Sync off. Saved workouts remain on this phone."
        }

        fun connect(
            past: Boolean,
            setup: Boolean,
        ) {
            history = past
            linked = true
            prefs.edit().putBoolean("linked", true).putBoolean("history", past).apply()
            refresh(setup)
        }

        fun refresh(setup: Boolean) {
            viewModelScope.launch {
                lock.withLock {
                    if (!setup) extendCatalog(db.exerciseDao())
                    if (linked) readSessions(setup)
                    if (!setup) assign()
                }
            }
        }

        @Suppress("TooGenericExceptionCaught")
        private suspend fun readSessions(setup: Boolean) {
            try {
                val client = HealthConnectClient.getOrCreate(app)
                if (permission !in client.permissionController.getGrantedPermissions()) {
                    disconnect()
                    message = "Exercise permission is off. Reconnect or log manually."
                    return
                }
                val past = history
                val records = client.sessions(if (past) 0 else joined)
                if (!linked || past != history) return
                val sources =
                    records.groupingBy { it.source() }.eachCount().entries.joinToString { "${it.key} · ${it.value}" }
                val added =
                    if (setup) {
                        "Import after setup"
                    } else {
                        val importer = SessionImporter(db, workouts)
                        val count = importer.insert(records, logs(), joined)
                        "$count new"
                    }
                message =
                    if (records.isEmpty()) {
                        "No shared sessions yet. Check Exercise sharing in your source app, or log a workout."
                    } else {
                        "$sources · $added"
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                message = "Sync incomplete (${error.javaClass.simpleName}). Check Health Connect and retry."
            }
        }

        private suspend fun logs() = workouts.observeWorkoutsForUser(LOCAL_USER_ID).first().filter { it.isCompleted }

        suspend fun assign() {
            val current = classes.getSelection(LOCAL_USER_ID).primaryClassId
            val exercises = workouts.observeExercises().first()
            val paths =
                exercises.associate { item ->
                    item.id to Path.entries.firstOrNull { it.tag in item.tags }?.name?.lowercase()
                }.mapNotNull { (id, path) -> path?.let { id to it } }.toMap()
            val votes = logs().mapNotNull { it.vote(paths) }
            val next = TrainingPaths.assign(votes, LocalDate.now(), current, history)
            if (next != null && current != next && classes.definition(next)?.enabled == true) {
                awakenings.awaken(LOCAL_USER_ID, next, AwakeningSource.BUILD_AFFINITY)
                classes.setClasses(LOCAL_USER_ID, next, null, "Training days", ClassChangeSource.SYSTEM)
            }
            identity = classes.definition(classes.getSelection(LOCAL_USER_ID).primaryClassId)?.name
        }
    }
