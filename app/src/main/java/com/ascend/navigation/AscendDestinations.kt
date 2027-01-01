package com.ascend.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector
import com.ascend.R
import kotlinx.serialization.Serializable

// Type-safe navigation routes (Navigation-Compose 2.8+).
@Serializable
data object Status

@Serializable
data object Quests

@Serializable
data object Workout

@Serializable
data object Calendar

@Serializable
data object Progress

// Detail destination pushed on top of the Quests tab.
@Serializable
data class ActiveQuest(val questId: String)

// Training Grounds library, pushed on top of the Workout tab (not a bottom-bar tab).
@Serializable
data object TrainingGrounds

// Log-workout flow pushed on top of the Workout tab. The optional exerciseId preselects a movement
// in the picker (set when entered from Training Grounds); the FAB path passes null.
@Serializable
data class LogWorkout(val exerciseId: String? = null, val workoutId: String? = null)

// Read-only Build Analysis (Build Characteristics + Class Affinity), pushed from the Status tab.
@Serializable
data object BuildAnalysis

// The production "Your Ascended" surface (figure + class sheet), pushed from the Status tab. Not a
// bottom-bar tab; the five primary destinations are unchanged.
@Serializable
data object YourAscended

// Account: Community identity + sign-in (AuthScreen). Community-only; not required for the core loop.
// Registered only when BuildConfig.COMMUNITY_ENABLED is true (off for the beta).
@Serializable
data object Account

// Community social surfaces, reached from Account when COMMUNITY_ENABLED is true. No deep links.
@Serializable
data object Friends

@Serializable
data class FriendProfile(val userId: String)

@Serializable
data object ShareSettings

/** The five primary destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    STATUS(Status, R.string.dest_status, Icons.Filled.Dashboard),
    QUESTS(Quests, R.string.dest_quests, Icons.Filled.CheckCircle),
    WORKOUT(Workout, R.string.dest_workout, Icons.Filled.FitnessCenter),
    CALENDAR(Calendar, R.string.dest_calendar, Icons.Filled.CalendarMonth),
    PROGRESS(Progress, R.string.dest_progress, Icons.Filled.TrendingUp),
}
