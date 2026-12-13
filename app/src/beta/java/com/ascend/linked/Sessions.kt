package com.ascend.linked

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.room.withTransaction
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.common.workoutSourceName
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.WorkoutEntity
import com.ascend.core.database.entity.WorkoutSetEntity
import com.ascend.core.domain.repository.CompleteWorkoutResult
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.model.Workout
import com.ascend.core.model.XpSourceType
import java.time.Duration
import java.time.Instant
import java.util.UUID
import androidx.health.connect.client.records.ExerciseSessionRecord as Session

internal fun Session.kind(): Pair<String, Path> =
    when (exerciseType) {
        Session.EXERCISE_TYPE_STRENGTH_TRAINING, Session.EXERCISE_TYPE_WEIGHTLIFTING -> "Strength" to Path.BERSERKER
        Session.EXERCISE_TYPE_CALISTHENICS, Session.EXERCISE_TYPE_GYMNASTICS -> "Calisthenics" to Path.MONK
        Session.EXERCISE_TYPE_BOXING, Session.EXERCISE_TYPE_MARTIAL_ARTS -> "Combat" to Path.FIGHTER
        Session.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "Intervals" to Path.ASSASSIN
        Session.EXERCISE_TYPE_YOGA, Session.EXERCISE_TYPE_STRETCHING,
        Session.EXERCISE_TYPE_GUIDED_BREATHING, Session.EXERCISE_TYPE_PILATES,
        -> "Mobility" to Path.MAGE
        Session.EXERCISE_TYPE_RUNNING, Session.EXERCISE_TYPE_RUNNING_TREADMILL -> "Run" to Path.RANGER
        Session.EXERCISE_TYPE_BIKING, Session.EXERCISE_TYPE_BIKING_STATIONARY -> "Cycling" to Path.RANGER
        Session.EXERCISE_TYPE_WALKING, Session.EXERCISE_TYPE_HIKING -> "Walk" to Path.RANGER
        Session.EXERCISE_TYPE_SWIMMING_POOL, Session.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swim" to Path.RANGER
        Session.EXERCISE_TYPE_ROWING, Session.EXERCISE_TYPE_ROWING_MACHINE,
        Session.EXERCISE_TYPE_ELLIPTICAL, Session.EXERCISE_TYPE_STAIR_CLIMBING,
        Session.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE,
        -> "Cardio" to Path.RANGER
        else -> "General training" to Path.GUARDIAN
    }

internal fun Session.source(): String = workoutSourceName(metadata.dataOrigin.packageName)

private const val HISTORY_DAYS = 28L

internal suspend fun HealthConnectClient.sessions(since: Long): List<Session> {
    val now = Instant.now()
    val start = maxOf(Instant.ofEpochMilli(since), now.minus(Duration.ofDays(HISTORY_DAYS)))
    if (start >= now) return emptyList()
    val result = mutableListOf<Session>()
    var token: String? = null
    do {
        val page =
            readRecords(
                ReadRecordsRequest(
                    recordType = Session::class,
                    timeRangeFilter = TimeRangeFilter.between(start, now),
                    pageToken = token,
                ),
            )
        result.addAll(page.records)
        token = page.pageToken
    } while (token != null)
    return result.filter { it.startTime >= start && it.endTime <= now && it.endTime > it.startTime }
}

private const val MINUTE = 60L
private const val MATCH_WINDOW = 120000L

internal data class SyncReward(
    val count: Int = 0,
    val xp: Long = 0,
    val level: Int? = null,
    val classXp: Long = 0,
    val path: String? = null,
    val changed: Boolean = false,
)

internal class SessionImporter(private val db: AscendDatabase, private val workouts: WorkoutRepository) {
    suspend fun insert(
        records: List<Session>,
        previous: List<Workout>,
        assign: suspend () -> Unit,
    ): SyncReward {
        val saved = previous.filter { it.isCompleted }.map { it.performedAt }.toMutableList()
        val pending = mutableSetOf<String>()
        for (record in records.sortedBy { it.startTime }) {
            val start = record.startTime.toEpochMilli()
            val key = record.metadata.dataOrigin.packageName + ":" + record.metadata.id
            val id = "hc-" + UUID.nameUUIDFromBytes(key.toByteArray())
            if (saved.none { kotlin.math.abs(it - start) < MATCH_WINDOW }) {
                store(record, start, id)
                saved.add(start)
            }
            // Include matching sessions saved by earlier builds that never received an award.
            if (
                db.workoutDao().getWorkout(id)?.userId == LOCAL_USER_ID &&
                db.xpDao().find("AWARD", XpSourceType.WORKOUT_COMPLETION.name, id) == null
            ) {
                pending.add(id)
            }
        }
        if (pending.isEmpty()) return SyncReward()
        assign()
        var total = SyncReward()
        for (id in pending) {
            val result = workouts.completeWorkout(id)
            if (result !is CompleteWorkoutResult.Completed) continue
            total =
                SyncReward(
                    count = total.count + 1,
                    xp = total.xp + result.xpAwarded,
                    level = if (result.leveledUp) result.newLevel else total.level,
                    classXp = total.classXp + (result.rewardBreakdown.primaryClass?.classXp ?: 0L),
                )
        }
        return total
    }

    private suspend fun store(
        record: Session,
        start: Long,
        id: String,
    ) {
        db.withTransaction {
            val dao = db.workoutDao()
            if (dao.getWorkout(id) != null) return@withTransaction
            val (name, path) = record.kind()
            val movement = exercise(name, "Imported", path, "DURATION", "session-")
            if (db.exerciseDao().getById(movement.id) == null) db.exerciseDao().upsert(movement)
            val seconds = Duration.between(record.startTime, record.endTime).seconds.coerceAtLeast(1)
            val now = System.currentTimeMillis()
            dao.upsertWorkout(
                WorkoutEntity(
                    id = id,
                    userId = LOCAL_USER_ID,
                    title = "$name · ${record.source()}",
                    performedAt = start,
                    durationSeconds = seconds,
                    status = "COMPLETED",
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            dao.upsertSet(
                WorkoutSetEntity(
                    id = id,
                    workoutId = id,
                    exerciseId = movement.id,
                    durationSeconds = seconds,
                    volume = seconds.toDouble() / MINUTE,
                    unit = "minutes",
                    completedAt = record.endTime.toEpochMilli(),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
    }
}
