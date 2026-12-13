package com.example.engine.battle

import com.example.model.BoardSlot
import com.example.model.StatusEffectInstance
import com.example.model.StatusEffectType
import kotlin.math.hypot

data class StatusTickResult(
    val dotDamageApplied: Int = 0,
    val logMessages: List<String> = emptyList()
)

class StatusEffectSystem {

    /**
     * Ticks Burn, Poison, Slow, Stun, and Heal on enemies, and handles Death-Triggered Splash damage.
     */
    fun tickEnemyStatuses(
        dt: Float,
        nowMs: Long,
        enemyManager: EnemyManager,
        soulManager: SoulCurrencyManager,
        soulsMultiplierBonus: Float = 1f
    ): StatusTickResult {
        if (dt <= 0f) return StatusTickResult()

        var totalDot = 0
        val logs = mutableListOf<String>()
        val enemies = enemyManager.snapshotEnemies()
        val deathSplashes = mutableListOf<Pair<Long, Int>>()

        for (enemy in enemies) {
            if (enemy.hp <= 0 || enemy.states.isEmpty()) continue

            var dotRaw = 0
            var healAmt = 0
            val updatedStates = mutableListOf<StatusEffectInstance>()

            for (effect in enemy.states) {
                val nextRemaining = effect.remainingSec - dt
                when (effect.type) {
                    StatusEffectType.BURN, StatusEffectType.POISON -> {
                        dotRaw += (effect.magnitude * dt).toInt().coerceAtLeast(1)
                    }
                    StatusEffectType.HEAL -> {
                        healAmt += (effect.magnitude * dt).toInt().coerceAtLeast(1)
                    }
                    StatusEffectType.STUN, StatusEffectType.SLOW, StatusEffectType.DEATH_SPLASH -> Unit
                }
                if (nextRemaining > 0f) {
                    updatedStates.add(effect.copy(remainingSec = nextRemaining))
                }
            }

            var current = enemy.copy(states = updatedStates)
            if (healAmt > 0) {
                current = current.copy(hp = (current.hp + healAmt).coerceAtMost(current.maxHp))
            }
            enemyManager.updateEnemy(current)

            if (dotRaw > 0) {
                val outcome = enemyManager.applyDamage(
                    enemyId = current.id,
                    rawDamage = dotRaw,
                    nowMs = nowMs,
                    soulsMultiplierBonus = soulsMultiplierBonus
                )
                if (outcome != null) {
                    totalDot += outcome.actualDamage
                    if (outcome.killedNow) {
                        soulManager.addSouls(outcome.soulsGranted)
                        soulManager.addEnemyMoney(outcome.enemyMoneyGranted)
                        logs.add("${current.prefabName} perished from status blight (+${outcome.soulsGranted} Souls)")
                        val splash = current.states.firstOrNull { it.type == StatusEffectType.DEATH_SPLASH }
                        if (splash != null) {
                            deathSplashes.add(current.id to splash.magnitude.toInt().coerceAtLeast(1))
                        }
                    }
                }
            }
        }

        // Resolve death-triggered splash damage against nearby enemies
        for ((deadId, splashDmg) in deathSplashes) {
            val deadEnemy = enemyManager.snapshotEnemies().firstOrNull { it.id == deadId } ?: continue
            val origin = enemyManager.positionFor(deadEnemy)
            for (other in enemyManager.snapshotEnemies()) {
                if (other.id == deadId || other.hp <= 0) continue
                val otherPos = enemyManager.positionFor(other)
                if (hypot(otherPos.row - origin.row, otherPos.col - origin.col) <= 2.2f) {
                    val outcome = enemyManager.applyDamage(other.id, splashDmg, nowMs)
                    if (outcome != null && outcome.killedNow) {
                        soulManager.addSouls(outcome.soulsGranted)
                        soulManager.addEnemyMoney(outcome.enemyMoneyGranted)
                        logs.add("Death splash slew ${other.prefabName}!")
                    }
                }
            }
        }

        return StatusTickResult(dotDamageApplied = totalDot, logMessages = logs)
    }

    /**
     * Ticks Heal and Stun status effects on player board units.
     */
    fun tickUnitStatuses(
        dt: Float,
        slots: List<BoardSlot>,
        unitManager: UnitManager
    ): List<BoardSlot> {
        if (dt <= 0f) return slots
        return slots.map { slot ->
            val card = slot.card ?: return@map slot
            if (slot.statusEffects.isEmpty()) return@map slot

            var updatedSlot = slot
            val nextEffects = mutableListOf<StatusEffectInstance>()
            for (effect in slot.statusEffects) {
                if (effect.type == StatusEffectType.HEAL) {
                    val heal = (effect.magnitude * dt).toInt().coerceAtLeast(1)
                    updatedSlot = unitManager.healUnit(updatedSlot, heal)
                }
                val rem = effect.remainingSec - dt
                if (rem > 0f) {
                    nextEffects.add(effect.copy(remainingSec = rem))
                }
            }
            updatedSlot.copy(statusEffects = nextEffects)
        }
    }
}
