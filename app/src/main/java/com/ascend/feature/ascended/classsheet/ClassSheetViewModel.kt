package com.ascend.feature.ascended.classsheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.designsystem.sigil.ClassKey
import com.ascend.core.designsystem.sigil.RankTier
import com.ascend.core.domain.build.BuildClass
import com.ascend.core.domain.build.BuildProfileRepository
import com.ascend.core.domain.build.BuildProfileSnapshot
import com.ascend.core.domain.build.ClassBuildSignatures
import com.ascend.core.domain.classes.ClassAwakeningRepository
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.model.ClassChangeSource
import com.ascend.core.model.ClassDefinition
import com.ascend.core.model.PlayerClassSelection
import com.ascend.core.model.Rank
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One class row on the sheet. [progress] is present only for Locked classes. */
data class ClassSheetEntry(
    val id: String,
    val name: String,
    val title: String,
    val awake: Boolean,
    val equipped: Boolean,
    val starter: Boolean,
    val classKey: ClassKey,
    val coverage: Double,
    val progress: LockedProgress?,
    /** The player's current rank tier, driving the sigil geometry — the same tier Status shows. */
    val rankTier: RankTier,
)

/** Read-model for the class sheet: every class once, plus a transient refusal [message]. */
data class ClassSheetUiState(
    val loading: Boolean = true,
    val entries: List<ClassSheetEntry> = emptyList(),
    val equippedId: String? = null,
    val message: String? = null,
)

/**
 * Backs the "Change class" sheet on Your Ascended. The ONLY writer on the Your Ascended surface, and
 * it writes only through [ClassRepository.setClasses] with [ClassChangeSource.MANUAL] — which records
 * history and leaves every class's Class XP and proficiency ledgers untouched. Locked classes can
 * never be equipped: awakening is re-checked at write time, so a stale row cannot slip a Locked class
 * through.
 */
@HiltViewModel
class ClassSheetViewModel
    @Inject
    constructor(
        private val classRepository: ClassRepository,
        private val awakeningRepository: ClassAwakeningRepository,
        buildProfileRepository: BuildProfileRepository,
        playerRepository: PlayerRepository,
    ) : ViewModel() {
        private val userId = LOCAL_USER_ID
        private val message = MutableStateFlow<String?>(null)

        // The player's current rank tier (same mapping Status uses); default INITIATE before any progress.
        private val rankTier = playerRepository.observeProgress(userId).map { rankTierOf(it?.rank) }

        val uiState: StateFlow<ClassSheetUiState> =
            combine(
                classRepository.observeDefinitions(),
                awakeningRepository.observe(userId),
                classRepository.observeSelection(userId),
                buildProfileRepository.observe(userId),
                combine(message, rankTier) { refusal, tier -> refusal to tier },
            ) { definitions, awakeIds, selection, snapshot, refusalAndTier ->
                buildState(definitions, awakeIds, selection, snapshot, refusalAndTier.first, refusalAndTier.second)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ClassSheetUiState())

        /**
         * Equip [classId] as the primary class. Re-checks that the class exists, is enabled and is
         * awake at write time; a Locked id writes nothing and surfaces a refusal. Equipping the
         * current primary is a no-op. A secondary equal to the new primary is cleared.
         */
        fun equip(classId: String) {
            viewModelScope.launch {
                val definition = classRepository.definition(classId)?.takeIf { it.enabled } ?: return@launch
                when {
                    !awakeningRepository.isAwake(userId, classId) ->
                        message.value = "${definition.name} hasn't awakened yet."
                    else -> equipAwake(classId)
                }
            }
        }

        private suspend fun equipAwake(classId: String) {
            val selection = classRepository.getSelection(userId)
            if (selection.primaryClassId == classId) return
            classRepository.setClasses(
                userId = userId,
                primaryClassId = classId,
                secondaryClassId = selection.secondaryClassId?.takeUnless { it == classId },
                selectionReason = SELECTION_REASON,
                changeSource = ClassChangeSource.MANUAL,
            )
            message.value = null
        }

        /** Clear a refusal message once the UI has shown it. */
        fun consumeMessage() {
            message.value = null
        }

        private fun buildState(
            definitions: List<ClassDefinition>,
            awakeIds: Set<String>,
            selection: PlayerClassSelection,
            snapshot: BuildProfileSnapshot?,
            refusal: String?,
            tier: RankTier,
        ): ClassSheetUiState {
            val entries =
                definitions
                    .filter { it.enabled }
                    .map { definition -> entryFor(definition, awakeIds, selection, snapshot, tier) }
            return ClassSheetUiState(
                loading = false,
                entries = sortEntries(entries),
                equippedId = selection.primaryClassId,
                message = refusal,
            )
        }

        private fun entryFor(
            definition: ClassDefinition,
            awakeIds: Set<String>,
            selection: PlayerClassSelection,
            snapshot: BuildProfileSnapshot?,
            tier: RankTier,
        ): ClassSheetEntry {
            val awake = definition.id in awakeIds
            val affinity = snapshot?.affinities?.ranked?.firstOrNull { it.buildClass.id == definition.id }
            val buildClass = BuildClass.fromId(definition.id)
            val progress =
                if (awake || buildClass == null) {
                    null
                } else {
                    LockedProgressFormatter.format(affinity, ClassBuildSignatures.of(buildClass), snapshot?.profile)
                }
            return ClassSheetEntry(
                id = definition.id,
                name = definition.name,
                title = definition.classTitle,
                awake = awake,
                equipped = definition.id == selection.primaryClassId,
                starter = definition.startsAwake,
                classKey = classKeyFor(definition.id),
                coverage = affinity?.coverage ?: NO_COVERAGE,
                progress = progress,
                rankTier = tier,
            )
        }

        /** Map the player's [Rank] to its parallel [RankTier]; null (no progress yet) reads as the lowest tier. */
        private fun rankTierOf(rank: Rank?): RankTier = RankTier.entries[(rank ?: Rank.INITIATE).ordinal]

        /** Data-driven: a class id matches a [ClassKey] by name; anything else renders Neutral. */
        private fun classKeyFor(classId: String): ClassKey =
            ClassKey.entries.firstOrNull { it.name.equals(classId, ignoreCase = true) } ?: ClassKey.NEUTRAL

        /** Equipped first, then awake (starters first, then by name), then Locked by coverage desc then name. */
        private fun sortEntries(entries: List<ClassSheetEntry>): List<ClassSheetEntry> {
            val equipped = entries.filter { it.equipped }
            val awake =
                entries
                    .filter { it.awake && !it.equipped }
                    .sortedWith(compareByDescending<ClassSheetEntry> { it.starter }.thenBy { it.name })
            val locked =
                entries
                    .filter { !it.awake && !it.equipped }
                    .sortedWith(compareByDescending<ClassSheetEntry> { it.coverage }.thenBy { it.name })
            return equipped + awake + locked
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val SELECTION_REASON = "class_sheet"
            const val NO_COVERAGE = 0.0
        }
    }
