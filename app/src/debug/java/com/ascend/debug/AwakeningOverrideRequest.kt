package com.ascend.debug

import com.ascend.core.domain.classes.ClassCatalog

/** Turns the override's text argument into catalog class ids that do not already start awake. */
internal object AwakeningOverrideRequest {
    const val ALL = "all"

    private val lockedIds = ClassCatalog.ALL.filterNot { it.startsAwake }.map { it.id }

    /** Unknown ids are dropped, so a typo never writes an awakening row for a class that does not exist. */
    fun parse(argument: String?): List<String> {
        val requested = argument.orEmpty().split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return if (ALL in requested) lockedIds else lockedIds.filter { it in requested }
    }
}
