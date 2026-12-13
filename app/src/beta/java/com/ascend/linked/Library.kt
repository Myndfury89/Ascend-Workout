package com.ascend.linked

import com.ascend.core.database.dao.ExerciseDao
import com.ascend.core.database.entity.ExerciseEntity

internal enum class Path(val attribute: String, val tag: String) {
    BERSERKER("STRENGTH", "HEAVY_STRENGTH"),
    MONK("STRENGTH", "BODYWEIGHT"),
    MAGE("RECOVERY", "RECOVERY"),
    ASSASSIN("AGILITY", "HIGH_INTENSITY_CARDIO"),
    FIGHTER("AGILITY", "COMBAT"),
    RANGER("ENDURANCE", "STEADY_STATE_CARDIO"),
    GUARDIAN("DISCIPLINE", "MUSCULAR_ENDURANCE"),
}

internal fun exercise(
    name: String,
    category: String,
    path: Path,
    mode: String,
    prefix: String = "extra-",
): ExerciseEntity {
    val now = System.currentTimeMillis()
    return ExerciseEntity(
        id = prefix + name.lowercase().replace(' ', '-'),
        name = name,
        category = category,
        primaryAttribute = path.attribute,
        measurementType = mode,
        defaultUnit = if (mode == "DURATION") "seconds" else "reps",
        tags = path.tag,
        isWeighted = mode == "WEIGHT_AND_REPS",
        createdAt = now,
        updatedAt = now,
    )
}

internal suspend fun extendCatalog(dao: ExerciseDao) {
    val existing = dao.ids().toSet()
    val additions = mutableListOf<ExerciseEntity>()

    fun add(
        category: String,
        path: Path,
        names: String,
        mode: String = "DURATION",
    ) {
        names.split('|').forEach { additions.add(exercise(it, category, path, mode)) }
    }

    add("Weights", Path.BERSERKER, UPPER + "|" + LOWER, "WEIGHT_AND_REPS")
    add("Calisthenics", Path.MONK, BODY, "REPETITIONS")
    add("Cardio", Path.RANGER, CARDIO)
    add("Combat", Path.FIGHTER, COMBAT)
    add("Intervals", Path.ASSASSIN, "Sprint intervals|Shuttle runs|Battle ropes|HIIT|Box jumps (timed)|Agility ladder")
    add("Mobility", Path.MAGE, "Yoga|Pilates|Foam rolling|Hip mobility|Shoulder mobility|Breathing practice|Tai chi")
    add("Conditioning", Path.GUARDIAN, "Farmer carry|Suitcase carry|Sled push|Sled drag|Wall sit|Rucking|Sandbag carry")
    val missing = additions.filterNot { it.id in existing }
    if (missing.isNotEmpty()) dao.upsertAll(missing)
}

private const val UPPER =
    "Incline bench press|Dumbbell bench press|Dumbbell fly|Cable crossover|Chest press machine|Pec deck|" +
        "Overhead press|Arnold press|Lateral raise|Front raise|Reverse fly|Face pull|Lat pulldown|Seated cable row|" +
        "Barbell row|One-arm dumbbell row|T-bar row|Shrugs|Biceps curl|Hammer curl|Preacher curl|Cable curl|" +
        "Triceps pushdown|Overhead triceps extension|Skull crusher|Incline dumbbell press|Close grip bench press"
private const val LOWER =
    "Front squat|Goblet squat|Leg press|Hack squat|Romanian deadlift|Sumo deadlift|Trap bar deadlift|Hip thrust|" +
        "Leg extension|Seated leg curl|Lying leg curl|Standing calf raise|Seated calf raise|Bulgarian split squat|" +
        "Weighted step-up|Cable kickback|Kettlebell swing|Hip abduction|Hip adduction|Cable crunch"
private const val BODY =
    "Chin-ups|Dips|Diamond push-ups|Incline push-ups|Decline push-ups|Pike push-ups|Inverted rows|Muscle-ups|" +
        "Hanging knee raises|Leg raises|Crunches|Bicycle crunches|Mountain climbers|Glute bridges|Step-ups|" +
        "Air squats|Jump squats|Reverse lunges|Russian twists|Dead bugs|Bird dogs|Calf raises"
private const val CARDIO =
    "Walking|Treadmill walking|Treadmill running|Incline walking|Cycling|Stationary bike|Elliptical|Stair climber|" +
        "Swimming|Hiking|Dancing|Basketball|Soccer|Tennis|Pickleball|Indoor rowing"
private const val COMBAT =
    "Boxing|Heavy bag boxing|Shadowboxing|Speed bag|Pad work|Kickboxing|Martial arts|Wrestling|Brazilian jiu-jitsu"
