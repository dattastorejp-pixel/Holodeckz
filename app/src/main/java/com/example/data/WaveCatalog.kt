package com.example.data

import com.example.model.BattleRewardTable
import com.example.model.CardRarity
import com.example.model.PathPoint
import com.example.model.WaveTable

object WaveCatalog {

    val defaultBoardPathPoints: List<PathPoint> = listOf(
        PathPoint(-0.24f, -0.24f),
        PathPoint(-0.24f, 4.24f),
        PathPoint(4.24f, 4.24f),
        PathPoint(4.24f, -0.24f)
    )

    fun buildEncounterWaves(
        isEliteEncounter: Boolean,
        isBossEncounter: Boolean,
        difficultyScale: Int = 1
    ): List<WaveTable> {
        val total = when {
            isBossEncounter -> 6
            isEliteEncounter -> 5
            else -> 4
        }
        return (1..total).map { waveIdx ->
            val bossWave = isBossEncounter && waveIdx == total
            val eliteWave = (isEliteEncounter && waveIdx == total) || (isBossEncounter && waveIdx == total - 1)
            val enemyName = when {
                bossWave -> "Seraph of Ash"
                eliteWave -> "Winged Executioner"
                waveIdx % 2 == 0 -> "Bone Stalker"
                else -> "Fallen Zealot"
            }
            WaveTable(
                id = 100 + waveIdx,
                waveIdx = waveIdx,
                isBossWave = bossWave,
                isEliteWave = eliteWave,
                waveId = "wave_$waveIdx",
                enemyName = enemyName,
                baseHp = (30 + difficultyScale * 8) * if (bossWave) 3 else if (eliteWave) 2 else 1,
                incHpValue = 12 * difficultyScale,
                baseSpeed = if (bossWave) 0.95f else if (eliteWave) 1.25f else 1.35f,
                incSpeedValue = 0.06f,
                baseExp = 10 + waveIdx * 5,
                spawnCount = if (bossWave) 3 else (3 + waveIdx / 2).coerceAtMost(6),
                waveTime = if (bossWave) 26f else 18f,
                delayTime = 0.75f,
                baseDefense = if (bossWave) 4 else if (eliteWave) 2 else 1,
                enemyMoneyReward = 8 + waveIdx * 3,
                soulDropMultiplier = if (bossWave) 2.0f else if (eliteWave) 1.5f else 1.0f,
                isSandbagBoss = false
            )
        }
    }

    fun rewardTableForWave(waveTable: WaveTable): BattleRewardTable {
        return when {
            waveTable.isBossWave -> BattleRewardTable(
                id = 3,
                cardRarity = CardRarity.COVENANT,
                cardChoiceCount = 3,
                soul = 120,
                relicChoiceCount = 1,
                rerollCount = 1
            )
            waveTable.isEliteWave -> BattleRewardTable(
                id = 2,
                cardRarity = CardRarity.RARE,
                cardChoiceCount = 3,
                soul = 60,
                relicChoiceCount = 1,
                rerollCount = 1
            )
            else -> BattleRewardTable(
                id = 1,
                cardRarity = CardRarity.COMMON,
                cardChoiceCount = 3,
                soul = 25,
                rerollCount = 1
            )
        }
    }
}
