package com.ascend.feature.onboarding

import com.ascend.core.model.ClassDefinition

/**
 * Classes the onboarding class step may save: every supplied definition that is already awake,
 * plus the current recommendation even when it is not awake yet. An id with no definition is excluded.
 */
internal fun selectableClassIds(
    definitions: List<ClassDefinition>,
    awakeIds: Set<String>,
    recommendedId: String?,
): Set<String> {
    val definedIds = definitions.map { it.id }.toSet()
    return definedIds.intersect(awakeIds + setOfNotNull(recommendedId))
}
