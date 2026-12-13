package com.ascend.linked

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.common.WeightUnit
import com.ascend.core.database.AscendDatabase
import com.ascend.core.designsystem.motion.ReducedMotionController
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.classes.ClassAwakeningRepository
import com.ascend.core.domain.classes.TrainingDay
import com.ascend.core.domain.classes.TrainingPaths
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.OnboardingRepository
import com.ascend.core.domain.repository.PlayerRepository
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
        private val player: PlayerRepository,
        private val onboarding: OnboardingRepository,
        private val controller: ReducedMotionController,
        private val db: AscendDatabase,
        private val workouts: WorkoutRepository,
        private val classes: ClassRepository,
        private val awakenings: ClassAwakeningRepository,
    ) : ViewModel() {
        val profile = db.playerDao().observeProfile(LOCAL_USER_ID)

        suspend fun saveName(name: String) {
            db.playerDao().updateDisplayName(LOCAL_USER_ID, name, System.currentTimeMillis())
        }

        suspend fun measurements() = onboarding.getAssessment(LOCAL_USER_ID)?.bodyMetrics

        val units = player.observeWeightUnit(LOCAL_USER_ID)
        val motion = controller.observe()
        var sources by mutableStateOf(emptyMap<String, Int>())
            private set

        fun setUnit(unit: WeightUnit) = viewModelScope.launch { player.setWeightUnit(LOCAL_USER_ID, unit) }

        fun reduceMotion(value: Boolean) = viewModelScope.launch { controller.setInAppReducedMotion(value) }

        fun openHealthSettings() {
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
            runCatching { app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { message = "Open Health Connect in Android settings." }
        }

        private val prefs = app.getSharedPreferences("training_sources", 0)
        private val lock = Mutex()
        private var immediate = prefs.getBoolean("immediate", false)
        private val joined = prefs.getLong("joined", System.currentTimeMillis())
        var linked by mutableStateOf(prefs.getBoolean("linked", false))
            private set
        var history by mutableStateOf(prefs.getBoolean("history", false))
            private set
        var celebration by mutableStateOf<SyncReward?>(null)
        var message by mutableStateOf("")
        var identity by mutableStateOf<String?>(null)
            private set

        init {
            prefs.edit().putLong("joined", joined).apply()
        }

        fun disconnect() {
            sources = emptyMap()
            linked = false
            history = false
            immediate = false
            prefs.edit().putBoolean("immediate", false).apply()
            prefs.edit().putBoolean("linked", false).putBoolean("history", false).apply()
            message = "Sync off. Saved workouts remain on this phone."
        }

        fun connect(
            past: Boolean,
            setup: Boolean,
        ) {
            if (!past) prefs.edit().putLong("since", System.currentTimeMillis()).apply()
            history = past
            linked = true
            prefs.edit().putBoolean("linked", true).putBoolean("history", past).apply()
            refresh(setup)
        }

        fun refresh(setup: Boolean) {
            viewModelScope.launch {
                lock.withLock {
                    if (!setup) extendCatalog(db.exerciseDao())
                    val prior = if (linked && !setup) classes.getSelection(LOCAL_USER_ID).primaryClassId else null
                    val reward = if (linked) readSessions(setup) else null
                    if (!setup && (reward == null || reward.count == 0)) assign()
                    if (reward != null && reward.count > 0) {
                        val changed = prior != classes.getSelection(LOCAL_USER_ID).primaryClassId
                        celebration = reward.copy(path = identity, changed = changed)
                    }
                }
            }
        }

        @Suppress("TooGenericExceptionCaught")
        private suspend fun readSessions(setup: Boolean): SyncReward? {
            try {
                val client = HealthConnectClient.getOrCreate(app)
                if (permission !in client.permissionController.getGrantedPermissions()) {
                    disconnect()
                    message = "Exercise permission is off. Reconnect or log manually."
                    return null
                }
                val past = history
                val records = client.sessions(if (past) 0 else prefs.getLong("since", joined))
                if (!linked || past != history) return null
                if (past && !setup && !prefs.getBoolean("assessed", false)) {
                    immediate = records.isNotEmpty()
                    prefs.edit().putBoolean("assessed", true).putBoolean("immediate", immediate).apply()
                }
                sources = records.groupingBy { it.source() }.eachCount()
                val summary = sources.entries.joinToString { "${it.key} · ${it.value}" }
                val reward =
                    if (setup) null else SessionImporter(db, workouts).insert(records, logs(), ::assign)
                val added = if (reward == null) "Import after setup" else "${reward.count} new"
                message =
                    if (records.isEmpty()) {
                        "No shared sessions yet. Check Exercise sharing in your source app, or log a workout."
                    } else {
                        "$summary · $added"
                    }
                return reward
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                message = "Sync incomplete (${error.javaClass.simpleName}). Check Health Connect and retry."
                return null
            }
        }

        val timeline = workouts.observeWorkoutsForUser(LOCAL_USER_ID)

        internal suspend fun logs() = timeline.first().filter { it.isCompleted }

        suspend fun assign() {
            val current = classes.getSelection(LOCAL_USER_ID).primaryClassId
            val exercises = workouts.observeExercises().first()
            val paths =
                exercises.associate { item ->
                    item.id to Path.entries.firstOrNull { it.tag in item.tags }?.name?.lowercase()
                }.mapNotNull { (id, path) -> path?.let { id to it } }.toMap()
            val votes = logs().mapNotNull { it.vote(paths) }
            val next = TrainingPaths.assign(votes, LocalDate.now(), current, immediate)
            if (next != null && current != next && classes.definition(next)?.enabled == true) {
                awakenings.awaken(LOCAL_USER_ID, next, AwakeningSource.BUILD_AFFINITY)
                classes.setClasses(LOCAL_USER_ID, next, null, "Training days", ClassChangeSource.SYSTEM)
            }
            identity = classes.definition(classes.getSelection(LOCAL_USER_ID).primaryClassId)?.name
        }
    }
