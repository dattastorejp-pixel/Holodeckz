package com.example.engine.battle

import com.example.data.CardCatalog
import com.example.model.AttackStrike
import com.example.model.BattlePhaseState
import com.example.model.CombatLogEntry
import com.example.model.FloatingNumber
import com.example.model.StatusEffectInstance
import com.example.model.StatusEffectType
import com.example.model.WaveCompletionConfig

data class CombatTickSummary(
    val strikes: List<AttackStrike>,
    val floatingNumbers: List<FloatingNumber>,
    val logEntries: List<CombatLogEntry>,
    val covenantGain: Int,
    val killsCount: Int,
    val eliteRewardTriggered: Boolean
)

class CombatManager(
    private val unitManager: UnitManager,
    private val enemyManager: EnemyManager,
    private val statusSystem: StatusEffectSystem,
    private val soulManager: SoulCurrencyManager
) {
    private var nextStrikeId = 1L
    private var nextFloatId = 1L
    private var nextLogId = 1L

    fun tickCombat(
        dt: Float,
        nowMs: Long,
        phase: BattlePhaseState,
        waveIdx: Int,
        waveElapsedSec: Float,
        boardManager: BoardManager,
        curseAmplifier: Float,
        soulsMultiplierBonus: Float,
        hasCovenantChalice: Boolean,
        showDamageNumbers: Boolean
    ): CombatTickSummary {
        if (phase != BattlePhaseState.WAVE_RUNNING || dt <= 0f) {
            return CombatTickSummary(emptyList(), emptyList(), emptyList(), 0, 0, false)
        }

        val strikes = mutableListOf<AttackStrike>()
        val floats = mutableListOf<FloatingNumber>()
        val logs = mutableListOf<CombatLogEntry>()
        var covGain = 0
        var kills = 0
        var eliteGranted = false

        // 1. Tick unit statuses (Heal/Stun)
        val statusUpdatedSlots = statusSystem.tickUnitStatuses(dt, boardManager.snapshotSlots(), unitManager)

        // 2. Unit target acquisition, range checks, cooldowns & attacks
        val afterAttackSlots = statusUpdatedSlots.map { slot ->
            val card = slot.card
            if (card == null || slot.effectiveAttacksPerSec <= 0f || unitManager.isUnitStunned(slot)) {
                slot
            } else {
                var charge = slot.attackCharge + slot.effectiveAttacksPerSec * dt
                var pulse = slot.pulseTick
                if (charge >= 1f) {
                    val target = unitManager.findTargetInRange(
                        slot = slot,
                        enemies = enemyManager.snapshotEnemies(),
                        enemyPositionProvider = enemyManager::positionFor
                    )
                    if (target != null) {
                        charge -= 1f
                        pulse = nowMs
                        val pos = enemyManager.positionFor(target)
                        val outcome = enemyManager.applyDamage(
                            enemyId = target.id,
                            rawDamage = slot.effectiveAtk,
                            nowMs = nowMs,
                            curseAmplifier = curseAmplifier,
                            soulsMultiplierBonus = soulsMultiplierBonus
                        )
                        if (outcome != null) {
                            strikes.add(
                                AttackStrike(
                                    id = nextStrikeId++,
                                    fromRow = slot.row + 0.5f,
                                    fromCol = slot.col + 0.5f,
                                    toRow = pos.row,
                                    toCol = pos.col,
                                    createdAtMs = nowMs
                                )
                            )
                            covGain += if (hasCovenantChalice) 8 else 6

                            // Card-specific modular status applications
                            if (card.definition.id == CardCatalog.plagueCrowUnit.id) {
                                enemyManager.applyStatusEffect(
                                    target.id,
                                    StatusEffectInstance(StatusEffectType.POISON, remainingSec = 3.5f, magnitude = 5f, sourceId = card.instanceId)
                                )
                                soulManager.addSouls(1)
                            } else if (card.definition.id == CardCatalog.gluttonImp.id) {
                                enemyManager.applyStatusEffect(
                                    target.id,
                                    StatusEffectInstance(StatusEffectType.BURN, remainingSec = 3.0f, magnitude = 6f, sourceId = card.instanceId)
                                )
                            } else if (card.definition.id == CardCatalog.skull.id) {
                                enemyManager.applyStatusEffect(
                                    target.id,
                                    StatusEffectInstance(StatusEffectType.DEATH_SPLASH, remainingSec = 4.0f, magnitude = 8f, sourceId = card.instanceId)
                                )
                            }

                            if (showDamageNumbers) {
                                floats.add(
                                    FloatingNumber(
                                        id = nextFloatId++,
                                        text = "-${outcome.actualDamage}",
                                        row = pos.row.toInt().coerceIn(0, 3),
                                        col = pos.col.toInt().coerceIn(0, 3),
                                        isCrit = outcome.actualDamage >= 18,
                                        createdAtMs = nowMs
                                    )
                                )
                            }

                            if (outcome.killedNow) {
                                kills += 1
                                soulManager.addSouls(outcome.soulsGranted)
                                soulManager.addEnemyMoney(outcome.enemyMoneyGranted)
                                if (outcome.eliteRewardGranted) eliteGranted = true
                                logs.add(
                                    CombatLogEntry(
                                        id = nextLogId++,
                                        waveIdx = waveIdx,
                                        waveElapsedSec = waveElapsedSec,
                                        message = "${card.definition.name} slew ${target.prefabName} (+${outcome.soulsGranted} Souls)"
                                    )
                                )
                            }
                        }
                    } else if (card.definition.id == CardCatalog.soulLantern.id) {
                        charge -= 1f
                        pulse = nowMs
                        covGain += 4
                        if (showDamageNumbers) {
                            floats.add(
                                FloatingNumber(
                                    id = nextFloatId++,
                                    text = "+4 Cov",
                                    row = slot.row,
                                    col = slot.col,
                                    isBuff = true,
                                    createdAtMs = nowMs
                                )
                            )
                        }
                    } else {
                        // Hold charge ready at 1.0 until an enemy enters attack range
                        charge = 1f
                    }
                }
                slot.copy(attackCharge = charge, pulseTick = pulse)
            }
        }

        boardManager.updateSlots(afterAttackSlots)

        // 3. Tick modular status effects on enemies (Burn, Poison, Slow, Stun, Heal, Death Splash)
        val statusRes = statusSystem.tickEnemyStatuses(
            dt = dt,
            nowMs = nowMs,
            enemyManager = enemyManager,
            soulManager = soulManager,
            soulsMultiplierBonus = soulsMultiplierBonus
        )
        statusRes.logMessages.forEach { msg ->
            logs.add(CombatLogEntry(nextLogId++, waveIdx, waveElapsedSec, msg))
        }

        enemyManager.purgeDeadEnemies()

        return CombatTickSummary(
            strikes = strikes,
            floatingNumbers = floats,
            logEntries = logs,
            covenantGain = covGain,
            killsCount = kills,
            eliteRewardTriggered = eliteGranted
        )
    }

    fun nextLogEntry(waveIdx: Int, waveElapsedSec: Float, message: String): CombatLogEntry {
        return CombatLogEntry(nextLogId++, waveIdx, waveElapsedSec, message)
    }
}
