package com.example

import com.example.data.CardCatalog
import com.example.engine.SynergyEngine
import com.example.model.CardInstance
import com.example.model.MapNodeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SynergyEngineTest {

    @Test
    fun demonDevoursAdjacentMeatAndGainsAtk() {
        val board = SynergyEngine.createEmptyBoard().toMutableList()
        val demon = CardInstance("d1", CardCatalog.demon)
        val meat = CardInstance("m1", CardCatalog.meat)

        board[5] = board[5].copy(card = demon)
        board[6] = board[6].copy(card = meat)

        val result = SynergyEngine.resolveDevours(board, relics = emptyList())
        assertEquals(18, result.updatedBoard[5].card?.displayAtk)
        assertNull(result.updatedBoard[6].card)
    }

    @Test
    fun flaterrerBoostsHighestAtkAdjacentUnit() {
        val board = SynergyEngine.createEmptyBoard().toMutableList()
        val flaterrer = CardInstance("f1", CardCatalog.flaterrer)
        val skull = CardInstance("s1", CardCatalog.skull) // base 5 ATK
        val hellbat = CardInstance("h1", CardCatalog.hellbat) // base 15 ATK

        board[5] = board[5].copy(card = flaterrer)
        board[1] = board[1].copy(card = skull)
        board[6] = board[6].copy(card = hellbat)

        val stats = SynergyEngine.recalculateBoardStats(board, relics = emptyList())
        // Hellbat has higher ATK (15 vs 5), so Hellbat receives Flaterrer +40% SPD
        assertTrue(stats[6].buffNotes.any { it.contains("Flaterrer") })
        assertTrue(stats[1].buffNotes.none { it.contains("Flaterrer") })
    }

    @Test
    fun generatedMapStartsAtBattleAndEndsAtBoss() {
        val map = SynergyEngine.generateRunMap(seed = 42L)
        val row0 = map.filter { it.row == 0 }
        val row6 = map.filter { it.row == 6 }

        assertEquals(1, row0.size)
        assertEquals(MapNodeType.BATTLE, row0.first().type)
        assertTrue(row0.first().available)

        assertEquals(1, row6.size)
        assertEquals(MapNodeType.BOSS, row6.first().type)
        assertTrue(map.all { it.row == 6 || it.nextIds.isNotEmpty() })
    }

    @Test
    fun enemyPerimeterLoopTraversesAllFourEdges() {
        val side = SynergyEngine.PERIMETER_LENGTH / 4f
        val (topR, topC) = SynergyEngine.enemyGridPosition(0f)
        val (rightR, rightC) = SynergyEngine.enemyGridPosition(side)
        val (bottomR, bottomC) = SynergyEngine.enemyGridPosition(side * 2f)
        val (leftR, leftC) = SynergyEngine.enemyGridPosition(side * 3f)
        val (wrapR, wrapC) = SynergyEngine.enemyGridPosition(SynergyEngine.PERIMETER_LENGTH)

        // Strictly outside the 0..4 tile bounds along the outer border
        assertEquals(-0.24f, topR, 0.01f)
        assertEquals(-0.24f, topC, 0.01f)
        assertEquals(-0.24f, rightR, 0.01f)
        assertEquals(4.24f, rightC, 0.01f)
        assertEquals(4.24f, bottomR, 0.01f)
        assertEquals(4.24f, bottomC, 0.01f)
        assertEquals(4.24f, leftR, 0.01f)
        assertEquals(-0.24f, leftC, 0.01f)
        assertEquals(topR, wrapR, 0.01f)
        assertEquals(topC, wrapC, 0.01f)
    }

    @Test
    fun waveSpawnerDistributesTotalHpAcrossRunningEnemies() {
        val (enemies, _) = SynergyEngine.spawnWaveEnemies(
            wave = 2,
            totalWaveHp = 100,
            isElite = false,
            isBoss = false,
            nextIdStart = 1L
        )
        assertTrue(enemies.size >= 3)
        assertEquals(100, enemies.sumOf { it.hp })
    }
}
