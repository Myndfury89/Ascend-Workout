package com.ascend.core.domain.classes

import com.ascend.core.domain.build.BuildProfileSnapshot
import com.ascend.core.domain.build.BuildTuning
import com.ascend.core.domain.build.ClassAffinity
import com.ascend.core.domain.build.ClassBuildSignatures
import com.ascend.core.domain.repository.ClassRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

/**
 * Persists a permanent [AwakeningSource.BUILD_AFFINITY] row for every defined, enabled class a
 * cached Build snapshot marks dominant-eligible.
 *
 * The Build calculator scores all seven signatures, including classes that are not seeded yet.
 * Awakenings are limited to definitions that exist and are enabled, so an unseeded class cannot
 * gain a permanent row. A later snapshot never revokes a row. This use case writes only through
 * [ClassAwakeningRepository.awaken]: no XP, proficiency, or selection.
 */
class EvaluateClassAwakeningUseCase
    @Inject
    constructor(
        private val classRepository: ClassRepository,
        private val awakeningRepository: ClassAwakeningRepository,
    ) {
        /**
         * Awakens each newly eligible class and returns the ids that were stored on this pass,
         * in snapshot rank order.
         */
        suspend fun evaluate(
            userId: String,
            snapshot: BuildProfileSnapshot,
        ): List<String> {
            val defined = classRepository.definitions().filter { it.enabled }.map { it.id }.toSet()
            val awake = awakeningRepository.ids(userId)
            val awakened = mutableListOf<String>()
            for (affinity in snapshot.affinities.ranked) {
                val id = affinity.buildClass.id
                if (!affinity.dominantEligible || id !in defined || id in awake) continue
                val stored =
                    awakeningRepository.awaken(
                        userId = userId,
                        classId = id,
                        source = AwakeningSource.BUILD_AFFINITY,
                        evidenceJson = evidenceFor(affinity, snapshot.computedAt),
                        awakenedAt = snapshot.computedAt,
                    )
                if (stored) awakened += id
            }
            return awakened
        }

        private fun evidenceFor(
            affinity: ClassAffinity,
            computedAt: Long,
        ): String {
            val top = ClassBuildSignatures.of(affinity.buildClass).topCharacteristic?.name
            return evidenceJson.encodeToString(
                AwakeningEvidence(
                    coverage = affinity.coverage,
                    gate = dominantCoverageGate,
                    topCharacteristic = top,
                    computedAt = computedAt,
                ),
            )
        }

        private companion object {
            /** The calculator's default coverage gate (`BuildTuning.dominantCoverageGate`). */
            val dominantCoverageGate: Double = BuildTuning().dominantCoverageGate

            val evidenceJson: Json = Json { ignoreUnknownKeys = true }
        }
    }

@Serializable
private data class AwakeningEvidence(
    val coverage: Double,
    val gate: Double,
    val topCharacteristic: String?,
    val computedAt: Long,
)
