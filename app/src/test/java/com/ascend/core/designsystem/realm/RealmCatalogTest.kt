package com.ascend.core.designsystem.realm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RealmCatalogTest {
    @Test
    fun `level thresholds match the approved realm bands`() {
        assertEquals(RealmId.ASHEN, RealmCatalog.realmForLevel(1).id)
        assertEquals(RealmId.ASHEN, RealmCatalog.realmForLevel(9).id)
        assertEquals(RealmId.THORNWATCH, RealmCatalog.realmForLevel(10).id)
        assertEquals(RealmId.FROSTSPIRE, RealmCatalog.realmForLevel(20).id)
        assertEquals(RealmId.EMBERFALL, RealmCatalog.realmForLevel(35).id)
        assertEquals(RealmId.VEIL, RealmCatalog.realmForLevel(50).id)
        assertEquals(RealmId.DAWN, RealmCatalog.realmForLevel(75).id)
        assertEquals(RealmId.DAWN, RealmCatalog.realmForLevel(100).id)
    }

    @Test
    fun `unlocks stay permanent when checking a lower current level`() {
        val unlocked = RealmCatalog.unlocked(highestLevel = 22)
        assertTrue(unlocked.any { it.id == RealmId.FROSTSPIRE })
        assertEquals(RealmId.THORNWATCH, RealmCatalog.realmForLevel(12).id)
    }

    @Test
    fun `crossing a threshold reports the newly unlocked realm`() {
        val unlocked = RealmCatalog.newlyUnlocked(previousHighest = 19, newHighest = 20)
        assertEquals(listOf(RealmId.FROSTSPIRE), unlocked.map { it.id })
    }
}
