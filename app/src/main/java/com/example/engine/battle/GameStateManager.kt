package com.example.engine.battle

import com.example.data.CardCatalog
import com.example.data.WaveCatalog
import com.example.model.AttackStrike
import com.example.model.BattlePhaseState
import com.example.model.CardDefinition
import com.example.model.CardInstance
import com.example.model.ClearRewardType
import com.example.model.CombatLogEntry
import com.example.model.FloatingNumber
import com.example.model.Relic
import com.example.model.RewardSessionState
import com.example.model.WaveCompletionConfig
import com.example.model.WaveTable

class GameStateManager(
    waves: List<WaveTable>,
    completionConfig: WaveCompletionConfig = WaveCompletionConfig(),
    val boardManager: BoardManager = BoardManager(),
    val unitManager: UnitManager = UnitManager(),
    val enemyManager: EnemyManager = EnemyManager(
        pathPoints = WaveCatalog.defaultBoardPathPoints,
        escapeBehavior = completionConfig.escapeBehavior
    ),
    val soulManager: SoulCurrencyManager = SoulCurrencyManager(),
    val rewardManager: RewardManager = RewardManager(),
    val statusSystem: StatusEffectSystem = StatusEffectSystem()
) {
    val waveManager: WaveManager = WaveManager(waves = waves, config = completionConfig)
    val combatManager: CombatManager = CombatManager(unitManager, enemyManager, statusSystem, soulManager)

    var phase: BattlePhaseState = BattlePhaseState.PREPARING
        private set

    var altarIntegrity: Int = 3
        private set

    var killsCount: Int = 0
        private set

    var covenantCharge: Int = 0
        private set

    private val combatLog = mutableListOf<CombatLogEntry>()
    private val activeStrikes = mutableListOf<AttackStrike>()
    private val activeFloats = mutableListOf<FloatingNumber>()

    fun snapshotLog(): List<CombatLogEntry> = combatLog.toList()
    fun snapshotStrikes(): List<AttackStrike> = activeStrikes.toList()
    fun snapshotFloats(): List<FloatingNumber> = activeFloats.toList()

    fun consumeCovenantCharge(amount: Int) {
        covenantCharge = (covenantCharge - amount).coerceAtLeast(0)
    }

    fun startEncounter(
        initialBoardUnits: List<Pair<Int, CardInstance>>,
        reserveUnits: List<CardInstance>,
        relics: List<Relic>,
        initialSouls: Int,
        initialEnemyMoney: Int = 0,
        altarHp: Int = 3,
        spawnAllWaveEnemiesImmediately: Boolean = false
    ) {
        altarIntegrity = altarHp.coerceAtLeast(1)
        killsCount = 0
        covenantCharge = 0
        combatLog.clear()
        activeStrikes.clear()
        activeFloats.clear()
        rewardManager.finishSelection()

        soulManager.reset(initialSouls, initialEnemyMoney)
        boardManager.setupBoard(initialBoardUnits, reserveUnits)
        boardManager.recalculate(relics)
        waveManager.initEncounter()

        val hasFeather = relics.any { it.id == "seraph_feather" }
        val wave = waveManager.startCurrentWave(
            enemyManager = enemyManager,
            hpReductionFlat = if (hasFeather) 10 else 0,
            spawnAllImmediately = spawnAllWaveEnemiesImmediately
        )
        phase = BattlePhaseState.WAVE_RUNNING
        if (wave != null) {
            appendLog("Wave ${wave.waveIdx} started: ${wave.enemyName} x${wave.spawnCount}")
        }
    }

    fun pauseBattle() {
        if (phase == BattlePhaseState.WAVE_RUNNING) {
            waveManager.timer.pause()
            phase = BattlePhaseState.WAVE_PAUSED
            appendLog("Battle paused.")
        }
    }

    fun resumeBattle() {
        if (phase == BattlePhaseState.WAVE_PAUSED) {
            waveManager.timer.resume()
            phase = BattlePhaseState.WAVE_RUNNING
            appendLog("Battle resumed.")
        }
    }

    fun step(
        dt: Float,
        nowMs: Long,
        relics: List<Relic>,
        curseAmplifier: Float = 1f,
        globalSlowMultiplier: Float = 1f,
        frenzySlotIndex: Int? = null,
        frenzyActive: Boolean = false,
        bloodBonusActive: Boolean = false,
        showDamageNumbers: Boolean = true
    ) {
        if (phase != BattlePhaseState.WAVE_RUNNING || dt <= 0f) return

        activeStrikes.removeAll { nowMs - it.createdAtMs > 240L }
        activeFloats.removeAll { nowMs - it.createdAtMs > 900L }

        boardManager.recalculate(
            relics = relics,
            frenzySlotIndex = frenzySlotIndex,
            frenzyActive = frenzyActive,
            bloodBonusActive = bloodBonusActive
        )

        enemyManager.updateSpawningAndMovement(
            dt = dt,
            isPaused = false,
            globalSlowMultiplier = globalSlowMultiplier
        )

        val escaped = enemyManager.consumeEscapedCount()
        if (escaped > 0) {
            altarIntegrity = (altarIntegrity - escaped).coerceAtLeast(0)
            appendLog("$escaped enemy breached the altar! Integrity: $altarIntegrity")
            if (altarIntegrity <= 0) {
                triggerGameOver()
                return
            }
        }

        val hasChalice = relics.any { it.id == "covenant_chalice" }
        val hasFunnel = relics.any { it.id == "soul_funnel" }
        val summary = combatManager.tickCombat(
            dt = dt,
            nowMs = nowMs,
            phase = phase,
            waveIdx = waveManager.timer.currentWave,
            waveElapsedSec = waveManager.timer.currentPassedTime,
            boardManager = boardManager,
            curseAmplifier = curseAmplifier,
            soulsMultiplierBonus = if (hasFunnel) 1.25f else 1f,
            hasCovenantChalice = hasChalice,
            showDamageNumbers = showDamageNumbers
        )

        killsCount += summary.killsCount
        covenantCharge += summary.covenantGain
        activeStrikes.addAll(summary.strikes.takeLast(12))
        activeFloats.addAll(summary.floatingNumbers.takeLast(14))
        summary.logEntries.forEach { appendLogEntry(it) }

        val completed = waveManager.checkWaveCompletion(dt, enemyManager)
        if (completed) {
            onWaveCompleted(relics)
        }
    }

    private fun onWaveCompleted(relics: List<Relic>) {
        val wave = waveManager.currentWaveTable() ?: return
        // If enemies remain when timer expires under BREACH mode, reduce altar integrity if configured;
        // in LOOP_PERIMETER mode, surviving enemies breach on wave timeout if still alive.
        val remainingCount = enemyManager.snapshotEnemies().count { it.hp > 0 }
        if (remainingCount > 0 && waveManager.config.escapeBehavior == com.example.model.EnemyEscapeBehavior.LOOP_PERIMETER) {
            altarIntegrity = (altarIntegrity - 1).coerceAtLeast(0)
            appendLog("Wave ${wave.waveIdx} timer ended with $remainingCount foes alive! Integrity: $altarIntegrity")
            if (altarIntegrity <= 0) {
                triggerGameOver()
                return
            }
        }

        if (!waveManager.hasMoreWaves()) {
            phase = BattlePhaseState.VICTORY
            waveManager.timer.stopComponent()
            appendLog("Final Wave ${wave.waveIdx} cleared! Victory!")
            return
        }

        // Open reward-selection phase and pause battle progression
        val rewardType = when {
            wave.isBossWave -> ClearRewardType.BOSS_CLEAR
            wave.isEliteWave -> ClearRewardType.ELITE_CLEAR
            else -> ClearRewardType.WAVE_CLEAR
        }
        val rewardTable = WaveCatalog.rewardTableForWave(wave)
        rewardManager.setup(rewardType = rewardType, data = rewardTable)
        phase = BattlePhaseState.REWARD_SELECTION
        appendLog("Wave ${wave.waveIdx} complete. Reward selection opened.")
    }

    fun selectRewardCard(
        cardId: String,
        relics: List<Relic>,
        onCardCreated: (CardDefinition) -> CardInstance
    ): Boolean {
        if (phase != BattlePhaseState.REWARD_SELECTION) return false
        var addedCardName: String? = null
        val ok = rewardManager.giveReward(cardId, soulManager) { def ->
            val inst = onCardCreated(def)
            addedCardName = def.name
            val emptySlot = boardManager.snapshotSlots().firstOrNull { it.card == null }
            if (emptySlot != null) {
                boardManager.deployCardDirect(inst, emptySlot.row, emptySlot.col)
            } else {
                boardManager.addToReserve(inst)
            }
        }
        if (!ok) return false

        boardManager.recalculate(relics)
        appendLog("Chosen Covenant reward: ${addedCardName ?: cardId}")
        rewardManager.finishSelection()
        advanceWaveAfterReward(relics)
        return true
    }

    fun rerollRewardChoices(): RewardSessionState? {
        if (phase != BattlePhaseState.REWARD_SELECTION) return null
        val updated = rewardManager.reroll(soulManager) ?: return null
        appendLog("Rerolled reward choices (Remaining free: ${updated.rerollsRemaining})")
        return updated
    }

    fun skipRewardSelection(relics: List<Relic>): Boolean {
        if (phase != BattlePhaseState.REWARD_SELECTION) return false
        val ok = rewardManager.skip(soulManager)
        if (!ok) return false
        appendLog("Skipped card choice (+15 Souls).")
        rewardManager.finishSelection()
        advanceWaveAfterReward(relics)
        return true
    }

    private fun advanceWaveAfterReward(relics: List<Relic>) {
        if (waveManager.advanceToNextWave()) {
            val hasFeather = relics.any { it.id == "seraph_feather" }
            val next = waveManager.startCurrentWave(
                enemyManager = enemyManager,
                hpReductionFlat = if (hasFeather) 10 else 0
            )
            phase = BattlePhaseState.WAVE_RUNNING
            if (next != null) {
                appendLog("Wave ${next.waveIdx} started: ${next.enemyName} x${next.spawnCount}")
            }
        } else {
            phase = BattlePhaseState.VICTORY
            waveManager.timer.stopComponent()
        }
    }

    fun triggerGameOver() {
        phase = BattlePhaseState.GAME_OVER
        waveManager.timer.stopComponent()
        rewardManager.finishSelection()
        appendLog("Altar shattered. Game Over.")
    }

    fun appendLog(message: String) {
        val entry = combatManager.nextLogEntry(
            waveIdx = waveManager.timer.currentWave,
            waveElapsedSec = waveManager.timer.currentPassedTime,
            message = message
        )
        appendLogEntry(entry)
    }

    private fun appendLogEntry(entry: CombatLogEntry) {
        combatLog.add(entry)
        if (combatLog.size > 30) {
            combatLog.removeAt(0)
        }
    }
}
