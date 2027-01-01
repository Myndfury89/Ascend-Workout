package com.ascend.feature.quests

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.designsystem.textanim.CelebrationAttributeGain
import com.ascend.core.designsystem.textanim.RewardCelebrationModel
import com.ascend.core.designsystem.textanim.celebrationSummary
import com.ascend.core.designsystem.textanim.classAffinityBonusApplied
import com.ascend.core.domain.progression.SetSuggestion
import com.ascend.core.domain.progression.SetSuggestionEngine
import com.ascend.core.domain.progression.SetSuggestionInput
import com.ascend.core.domain.repository.CompleteQuestResult
import com.ascend.core.domain.repository.PlayerRepository
import com.ascend.core.domain.repository.QuestRepository
import com.ascend.core.model.Quest
import com.ascend.navigation.ActiveQuest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CompletionInfo(
    val xp: Long,
    val leveledUp: Boolean,
    val newLevel: Int,
    val celebration: RewardCelebrationModel,
)

data class ActiveQuestUiState(
    val isLoading: Boolean = true,
    val quest: Quest? = null,
    val suggestion: SetSuggestion? = null,
    val completion: CompletionInfo? = null,
)

@HiltViewModel
class QuestViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val questRepository: QuestRepository,
        private val playerRepository: PlayerRepository,
        private val setSuggestionEngine: SetSuggestionEngine,
    ) : ViewModel() {
        private val questId = savedStateHandle.toRoute<ActiveQuest>().questId
        private val completion = MutableStateFlow<CompletionInfo?>(null)

        val uiState: StateFlow<ActiveQuestUiState> =
            combine(questRepository.observeQuest(questId), completion) { quest, comp ->
                ActiveQuestUiState(
                    isLoading = false,
                    quest = quest,
                    suggestion = quest?.let(::suggestionFor),
                    completion = comp,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActiveQuestUiState())

        private fun suggestionFor(quest: Quest): SetSuggestion? {
            val objective = quest.primaryObjective ?: return null
            val remaining = objective.remaining.toInt()
            if (remaining <= 0) return null
            return setSuggestionEngine.suggest(
                SetSuggestionInput(
                    remaining = remaining,
                    preferredSetSize = objective.preferredSetSize ?: 10,
                    minimumSetSize = objective.minimumSetSize ?: 1,
                    maximumSetSize = objective.maximumSetSize,
                ),
            )
        }

        fun addProgress(value: Int) =
            viewModelScope.launch {
                val objective = uiState.value.quest?.primaryObjective ?: return@launch
                if (value > 0) questRepository.addProgress(objective.id, value.toDouble())
            }

        fun deleteEntry(entryId: String) =
            viewModelScope.launch {
                questRepository.deleteProgress(entryId)
            }

        fun complete() =
            viewModelScope.launch {
                val quest = uiState.value.quest ?: return@launch
                val before = playerRepository.observeProgress(LOCAL_USER_ID).first()
                when (val result = questRepository.completeQuest(quest.id)) {
                    is CompleteQuestResult.Completed -> {
                        val progress = playerRepository.observeProgress(LOCAL_USER_ID).first()
                        val gains =
                            result.attributeDeltas
                                .filter { it.value > 0L }
                                .map { CelebrationAttributeGain(it.key, it.value) }
                                .sortedBy { it.attribute.ordinal }
                        val level = progress?.level ?: result.newLevel
                        val into = progress?.currentLevelXp ?: 0L
                        val toNext = progress?.xpToNextLevel ?: 0L
                        val subtitle = quest.title
                        completion.value =
                            CompletionInfo(
                                xp = result.xpAwarded,
                                leveledUp = result.leveledUp,
                                newLevel = result.newLevel,
                                celebration =
                                    RewardCelebrationModel(
                                        title = "QUEST COMPLETE",
                                        subtitle = subtitle,
                                        xp = result.xpAwarded,
                                        gains = gains,
                                        level = level,
                                        leveledUp = result.leveledUp,
                                        xpIntoLevel = into,
                                        xpToNextLevel = toNext,
                                        classAffinityBonusApplied = result.rewardBreakdown.classAffinityBonusApplied(),
                                        levelBefore = before?.level ?: level,
                                        xpIntoLevelBefore = before?.currentLevelXp ?: 0L,
                                        xpToNextLevelBefore = before?.xpToNextLevel ?: toNext,
                                        spokenSummary =
                                            celebrationSummary(
                                                title = "Quest complete",
                                                subtitle = subtitle,
                                                xp = result.xpAwarded,
                                                gains = gains,
                                                level = level,
                                                xpIntoLevel = into,
                                                xpToNextLevel = toNext,
                                            ),
                                    ),
                            )
                    }
                    else -> Unit
                }
            }

        fun dismissCompletion() {
            completion.value = null
        }
    }
