package com.ascend.core.domain.training.ranking

import com.ascend.core.domain.classes.ClassCatalog
import com.ascend.core.model.ProgressionDimension
import com.ascend.core.model.ProgressionRecommendationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The four promoted classes gain the approved progression preferences; the ranker reads a row per class. */
class ClassProgressionPreferenceSevenClassTest {
    @Test
    fun `every seeded class has a progression preference row`() {
        ClassCatalog.ALL.forEach {
            assertFalse("${it.id} needs a preference", ClassProgressionPreferenceCatalog.byId(it.id) == null)
        }
        assertEquals(ClassCatalog.ALL.size, ClassProgressionPreferenceCatalog.ALL.size)
    }

    @Test
    fun `each new class has the approved favored dimensions`() {
        assertEquals(
            listOf(
                ProgressionDimension.CARDIO_INTERVAL,
                ProgressionDimension.CARDIO_PACE,
                ProgressionDimension.REPS,
                ProgressionDimension.VARIATION,
                ProgressionDimension.TEMPO,
                ProgressionDimension.REST,
            ),
            ClassProgressionPreferenceCatalog.byId("assassin")!!.favoredDimensions,
        )
        assertEquals(
            listOf(
                ProgressionDimension.LOAD,
                ProgressionDimension.REPS,
                ProgressionDimension.SETS,
                ProgressionDimension.CARDIO_INTERVAL,
                ProgressionDimension.VARIATION,
                ProgressionDimension.REST,
            ),
            ClassProgressionPreferenceCatalog.byId("fighter")!!.favoredDimensions,
        )
        assertEquals(
            listOf(
                ProgressionDimension.CARDIO_DISTANCE,
                ProgressionDimension.CARDIO_DURATION,
                ProgressionDimension.CARDIO_INCLINE,
                ProgressionDimension.CARDIO_PACE,
                ProgressionDimension.REPS,
            ),
            ClassProgressionPreferenceCatalog.byId("ranger")!!.favoredDimensions,
        )
        assertEquals(
            listOf(
                ProgressionDimension.LOAD,
                ProgressionDimension.EXTERNAL_LOAD,
                ProgressionDimension.SETS,
                ProgressionDimension.TEMPO,
                ProgressionDimension.REST,
            ),
            ClassProgressionPreferenceCatalog.byId("guardian")!!.favoredDimensions,
        )
    }

    @Test
    fun `guardian discourages reduce rest and the others do not`() {
        val guardian = ClassProgressionPreferenceCatalog.byId("guardian")!!
        assertTrue(ProgressionRecommendationType.REDUCE_REST in guardian.discouragedRecommendationTypes)
        listOf("assassin", "fighter", "ranger").forEach {
            val discouraged = ClassProgressionPreferenceCatalog.byId(it)!!.discouragedRecommendationTypes
            assertFalse(
                "$it should not discourage reduce rest",
                ProgressionRecommendationType.REDUCE_REST in discouraged,
            )
        }
    }

    @Test
    fun `new class preference tags mirror their class definition tags`() {
        listOf("assassin", "fighter", "ranger", "guardian").forEach { id ->
            assertEquals(
                "$id preference tags",
                ClassCatalog.byId(id)!!.favoredTags,
                ClassProgressionPreferenceCatalog.byId(id)!!.favoredTags,
            )
        }
    }

    @Test
    fun `every favored dimension is a real progression dimension`() {
        ClassProgressionPreferenceCatalog.ALL.forEach { pref ->
            pref.favoredDimensions.forEach { assertTrue(it in ProgressionDimension.entries) }
        }
    }
}
