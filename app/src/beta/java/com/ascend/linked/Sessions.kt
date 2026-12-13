package com.ascend.linked

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.room.withTransaction
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.database.AscendDatabase
import com.ascend.core.database.entity.WorkoutEntity
import com.ascend.core.database.entity.WorkoutSetEntity
import com.ascend.core.domain.repository.WorkoutRepository
import com.ascend.core.model.Workout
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

internal fun Session.source(): String =
    when (val origin = metadata.dataOrigin.packageName) {
        "com.sec.android.app.shealth" -> "Samsung Health"
        "com.jefit.jefit" -> "JEFIT"
        "com.strava" -> "Strava"
        "com.fitbit.FitbitMobile" -> "Fitbit"
        else -> origin
    }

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

internal class SessionImporter(private val db: AscendDatabase, private val workouts: WorkoutRepository) {
    suspend fun insert(
        records: List<Session>,
        previous: List<Workout>,
        joined: Long,
    ): Int {
        val saved = previous.filter { it.isCompleted }.map { it.performedAt }.toMutableList()
        var count = 0
        for (record in records.sortedBy { it.startTime }) {
            val start = record.startTime.toEpochMilli()
            if (saved.none { kotlin.math.abs(it - start) < MATCH_WINDOW } && store(record, start, joined)) {
                saved.add(start)
                count++
            }
        }
        return count
    }

    private suspend fun store(
        record: Session,
        start: Long,
        joined: Long,
    ): Boolean =
        db.withTransaction {
            val key = record.metadata.dataOrigin.packageName + ":" + record.metadata.id
            val id = "hc-" + UUID.nameUUIDFromBytes(key.toByteArray())
            val dao = db.workoutDao()
            if (dao.getWorkout(id) != null) return@withTransaction false
            val (name, path) = record.kind()
            val movement = exercise(name, "Imported", path, "DURATION", "session-")
            if (db.exerciseDao().getById(movement.id) == null) db.exerciseDao().upsert(movement)
            val seconds = Duration.between(record.startTime, record.endTime).seconds.coerceAtLeast(1)
            val now = System.currentTimeMillis()
            val historical = start < joined
            dao.upsertWorkout(
                WorkoutEntity(
                    id = id,
                    userId = LOCAL_USER_ID,
                    title = "$name · ${record.source()}",
                    performedAt = start,
                    durationSeconds = seconds,
                    status = if (historical) "COMPLETED" else "IN_PROGRESS",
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
            if (!historical) workouts.completeWorkout(id)
            true
        }
}
