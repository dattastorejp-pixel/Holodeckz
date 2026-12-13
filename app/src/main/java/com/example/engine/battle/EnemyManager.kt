package com.example.engine.battle

import com.example.model.BattleEnemy
import com.example.model.EnemyArchetype
import com.example.model.EnemyEscapeBehavior
import com.example.model.PathPoint
import com.example.model.StatusEffectInstance
import com.example.model.StatusEffectType
import com.example.model.WaveTable
import kotlin.math.hypot

data class EnemyDamageOutcome(
    val enemy: BattleEnemy,
    val actualDamage: Int,
    val killedNow: Boolean,
    val soulsGranted: Int,
    val enemyMoneyGranted: Int,
    val eliteRewardGranted: Boolean
)

class EnemyManager(
    private val pathPoints: List<PathPoint>,
    private val escapeBehavior: EnemyEscapeBehavior = EnemyEscapeBehavior.LOOP_PERIMETER,
    private val defenseFormula: (rawDmg: Int, def: Int) -> Int = { raw, def ->
        (raw - def).coerceAtLeast(1)
    }
) {
    private val activeEnemies: MutableList<BattleEnemy> = mutableListOf()
    private var nextEnemyId: Long = 1L

    private var pendingSpawnWave: WaveTable? = null
    private var remainingToSpawn: Int = 0
    private var spawnDelayTimer: Float = 0f
    private var escapedCount: Int = 0

    private val segmentLengths: List<Float> = buildSegmentLengths()
    val totalPathLength: Float = segmentLengths.sum().coerceAtLeast(1f)

    private fun buildSegmentLengths(): List<Float> {
        if (pathPoints.size < 2) return listOf(1f)
        val count = if (escapeBehavior == EnemyEscapeBehavior.LOOP_PERIMETER) {
            pathPoints.size
        } else {
            pathPoints.size - 1
        }
        return (0 until count).map { idx ->
            val a = pathPoints[idx]
            val b = pathPoints[(idx + 1) % pathPoints.size]
            hypot(b.row - a.row, b.col - a.col).coerceAtLeast(0.01f)
        }
    }

    fun snapshotEnemies(): List<BattleEnemy> = activeEnemies.toList()

    fun hasPendingOrLivingEnemies(): Boolean {
        return remainingToSpawn > 0 || activeEnemies.any { it.hp > 0 }
    }

    fun consumeEscapedCount(): Int {
        val count = escapedCount
        escapedCount = 0
        return count
    }

    fun beginWaveSpawning(waveTable: WaveTable, hpReductionFlat: Int = 0, spawnAllImmediately: Boolean = false) {
        activeEnemies.clear()
        escapedCount = 0
        pendingSpawnWave = waveTable
        remainingToSpawn = waveTable.spawnCount.coerceAtLeast(1)
        spawnDelayTimer = 0f

        if (spawnAllImmediately) {
            for (i in 0 until remainingToSpawn) {
                spawnSingleEnemy(waveTable, initialOffset = i * 1.15f, hpReductionFlat = hpReductionFlat)
            }
            remainingToSpawn = 0
        } else {
            // Spawn lead enemy immediately so board has immediate action
            spawnSingleEnemy(waveTable, initialOffset = 0.25f, hpReductionFlat = hpReductionFlat)
            remainingToSpawn -= 1
            spawnDelayTimer = waveTable.delayTime.coerceAtLeast(0f)
        }
    }

    fun spawnSingleEnemy(
        waveTable: WaveTable,
        initialOffset: Float = 0f,
        hpReductionFlat: Int = 0
    ): BattleEnemy {
        val scaledHp = (waveTable.baseHp + waveTable.incHpValue * (waveTable.waveIdx - 1) - hpReductionFlat)
            .coerceAtLeast(10)
        val scaledSpeed = (waveTable.baseSpeed + waveTable.incSpeedValue * (waveTable.waveIdx - 1))
            .coerceAtLeast(0.25f)
        val archetype = when {
            waveTable.isBossWave -> EnemyArchetype.ASH_BOSS
            waveTable.isEliteWave -> EnemyArchetype.SERAPH_ACOLYTE
            waveTable.waveIdx % 2 == 0 -> EnemyArchetype.BONE_STALKER
            else -> EnemyArchetype.ZEALOT
        }

        val enemy = BattleEnemy(
            id = nextEnemyId++,
            archetype = archetype,
            hp = scaledHp,
            maxHp = scaledHp,
            enemyDef = waveTable.baseDefense,
            currentPathIdx = 0,
            pathProgress = initialOffset % totalPathLength,
            speedTilesPerSec = scaledSpeed,
            currentSpeed = scaledSpeed,
            enemyMoney = waveTable.enemyMoneyReward,
            soulDropMultiplier = waveTable.soulDropMultiplier,
            prefabName = waveTable.enemyName,
            grantsEliteReward = waveTable.isEliteWave,
            hasGrantedEliteReward = false,
            isSandbagBoss = waveTable.isSandbagBoss,
            isBoss = waveTable.isBossWave,
            hasGrantedDeathReward = false
        )
        activeEnemies.add(enemy)
        return enemy
    }

    fun updateSpawningAndMovement(dt: Float, isPaused: Boolean, globalSlowMultiplier: Float = 1f) {
        if (isPaused || dt <= 0f) return

        val wave = pendingSpawnWave
        if (wave != null && remainingToSpawn > 0) {
            spawnDelayTimer -= dt
            while (spawnDelayTimer <= 0f && remainingToSpawn > 0) {
                spawnSingleEnemy(wave)
                remainingToSpawn -= 1
                spawnDelayTimer += wave.delayTime.coerceAtLeast(0.15f)
            }
        }

        val iter = activeEnemies.listIterator()
        while (iter.hasNext()) {
            val enemy = iter.next()
            if (enemy.hp <= 0) continue

            val isStunned = enemy.states.any { it.type == StatusEffectType.STUN && it.remainingSec > 0f }
            val slowPct = enemy.states
                .filter { it.type == StatusEffectType.SLOW && it.remainingSec > 0f }
                .maxOfOrNull { it.magnitude } ?: 0f

            val effectiveSpeed = if (isStunned) {
                0f
            } else {
                enemy.speedTilesPerSec * (1f - slowPct.coerceIn(0f, 0.85f)) * globalSlowMultiplier
            }

            val nextProgress = enemy.pathProgress + effectiveSpeed * dt
            if (nextProgress >= totalPathLength && escapeBehavior == EnemyEscapeBehavior.BREACH_AND_DESPAWN) {
                escapedCount += 1
                iter.remove()
                continue
            }

            val wrapped = nextProgress % totalPathLength
            val pathIdx = computePathIndex(wrapped)
            iter.set(
                enemy.copy(
                    currentPathIdx = pathIdx,
                    pathProgress = wrapped,
                    currentSpeed = effectiveSpeed
                )
            )
        }
    }

    fun applyDamage(
        enemyId: Long,
        rawDamage: Int,
        nowMs: Long,
        curseAmplifier: Float = 1f,
        soulsMultiplierBonus: Float = 1f
    ): EnemyDamageOutcome? {
        val idx = activeEnemies.indexOfFirst { it.id == enemyId }
        if (idx < 0) return null
        val enemy = activeEnemies[idx]
        if (enemy.hp <= 0) return null

        val amplified = (rawDamage * curseAmplifier).toInt().coerceAtLeast(1)
        val actual = defenseFormula(amplified, enemy.enemyDef)
        val newHp = (enemy.hp - actual).coerceAtLeast(0)
        val killedNow = newHp == 0 && !enemy.hasGrantedDeathReward

        val soulsGranted = if (killedNow) {
            (8 * enemy.soulDropMultiplier * soulsMultiplierBonus).toInt().coerceAtLeast(1)
        } else 0
        val moneyGranted = if (killedNow) enemy.enemyMoney else 0
        val eliteGranted = if (killedNow && enemy.grantsEliteReward && !enemy.hasGrantedEliteReward) true else false

        val updated = enemy.copy(
            hp = newHp,
            hasGrantedDeathReward = enemy.hasGrantedDeathReward || killedNow,
            hasGrantedEliteReward = enemy.hasGrantedEliteReward || eliteGranted,
            lastHitAtMs = nowMs
        )
        activeEnemies[idx] = updated

        return EnemyDamageOutcome(
            enemy = updated,
            actualDamage = actual,
            killedNow = killedNow,
            soulsGranted = soulsGranted,
            enemyMoneyGranted = moneyGranted,
            eliteRewardGranted = eliteGranted
        )
    }

    fun applyStatusEffect(enemyId: Long, effect: StatusEffectInstance) {
        val idx = activeEnemies.indexOfFirst { it.id == enemyId }
        if (idx < 0) return
        val enemy = activeEnemies[idx]
        val filtered = enemy.states.filterNot { it.type == effect.type }
        activeEnemies[idx] = enemy.copy(states = filtered + effect)
    }

    fun updateEnemy(updated: BattleEnemy) {
        val idx = activeEnemies.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            activeEnemies[idx] = updated
        }
    }

    fun purgeDeadEnemies(): List<BattleEnemy> {
        val dead = activeEnemies.filter { it.hp <= 0 }
        activeEnemies.removeAll { it.hp <= 0 }
        return dead
    }

    fun positionFor(enemy: BattleEnemy): PathPoint {
        if (pathPoints.isEmpty()) return PathPoint(0.5f, 0.5f)
        if (pathPoints.size == 1) return pathPoints[0]

        var remaining = (enemy.pathProgress % totalPathLength + totalPathLength) % totalPathLength
        for (i in segmentLengths.indices) {
            val len = segmentLengths[i]
            if (remaining <= len || i == segmentLengths.lastIndex) {
                val t = (remaining / len).coerceIn(0f, 1f)
                val a = pathPoints[i]
                val b = pathPoints[(i + 1) % pathPoints.size]
                return PathPoint(
                    row = a.row + (b.row - a.row) * t,
                    col = a.col + (b.col - a.col) * t
                )
            }
            remaining -= len
        }
        return pathPoints.last()
    }

    fun isFacingLeft(enemy: BattleEnemy): Boolean {
        val idx = computePathIndex(enemy.pathProgress)
        val a = pathPoints[idx]
        val b = pathPoints[(idx + 1) % pathPoints.size]
        return b.col < a.col
    }

    private fun computePathIndex(progress: Float): Int {
        var remaining = (progress % totalPathLength + totalPathLength) % totalPathLength
        for (i in segmentLengths.indices) {
            val len = segmentLengths[i]
            if (remaining <= len) return i
            remaining -= len
        }
        return 0
    }
}
