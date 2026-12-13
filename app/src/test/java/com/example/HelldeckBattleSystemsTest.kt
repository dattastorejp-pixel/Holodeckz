package com.example

import com.example.data.CardCatalog
import com.example.data.WaveCatalog
import com.example.engine.battle.BoardManager
import com.example.engine.battle.CombatManager
import com.example.engine.battle.EnemyManager
import com.example.engine.battle.GameStateManager
import com.example.engine.battle.RewardManager
import com.example.engine.battle.SoulCurrencyManager
import com.example.engine.battle.StatusEffectSystem
import com.example.engine.battle.UnitManager
import com.example.engine.battle.WaveManager
import com.example.engine.battle.WaveTimerComponent
import com.example.model.BattlePhaseState
import com.example.model.BattleRewardTable
import com.example.model.CardInstance
import com.example.model.CardRarity
import com.example.model.ClearRewardType
import com.example.model.EnemyArchetype
import com.example.model.EnemyEscapeBehavior
import com.example.model.StatusEffectInstance
import com.example.model.StatusEffectType
import com.example.model.WaveCompletionConfig
import com.example.model.WaveTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelldeckBattleSystemsTest {

    private fun sampleWave(
        idx: Int = 1,
        isBoss: Boolean = false,
        isElite: Boolean = false,
        spawnCount: Int = 3,
        waveTime: Float = 20f,
        delayTime: Float = 0.5f,
        baseHp: Int = 40,
        incHp: Int = 10,
        baseSpeed: Float = 1.5f,
        incSpeed: Float = 0.1f,
        baseDefense: Int = 2,
        enemyMoney: Int = 12
    ) = WaveTable(
        id = 10 + idx,
        waveIdx = idx,
        isBossWave = isBoss,
        isEliteWave = isElite,
        waveId = "test_wave_$idx",
        enemyName = if (isBoss) "Seraph of Ash" else if (isElite) "Winged Executioner" else "Zealot",
        baseHp = baseHp,
        incHpValue = incHp,
        baseSpeed = baseSpeed,
        incSpeedValue = incSpeed,
        baseExp = 15,
        spawnCount = spawnCount,
        waveTime = waveTime,
        delayTime = delayTime,
        baseDefense = baseDefense,
        enemyMoneyReward = enemyMoney,
        soulDropMultiplier = if (isBoss) 2.0f else if (isElite) 1.5f else 1.0f
    )

    // 1. Starting a wave
    @Test
    fun test01_startingWaveInitializesTimerAndSpawnsLeadEnemy() {
        val waves = listOf(sampleWave(idx = 1, spawnCount = 3, waveTime = 18f))
        val gsm = GameStateManager(waves = waves)

        gsm.startEncounter(
            initialBoardUnits = listOf(5 to CardInstance("u1", CardCatalog.demon)),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0
        )

        assertEquals(BattlePhaseState.WAVE_RUNNING, gsm.phase)
        assertEquals(1, gsm.waveManager.timer.currentWave)
        assertEquals(18f, gsm.waveManager.timer.remainingWaveTime, 0.01f)
        assertFalse(gsm.waveManager.timer.isPause)
        assertEquals(1, gsm.enemyManager.snapshotEnemies().size)
    }

    // 2. Timer countdown
    @Test
    fun test02_timerCountdownAdvancesElapsedAndReducesRemaining() {
        val timer = WaveTimerComponent()
        timer.init(WaveCompletionConfig(completeWhenTimerExpires = true))
        timer.startComponent(sampleWave(idx = 1, waveTime = 20f))

        val completedMid = timer.addToCurrentPassedTime(5.5f)
        assertFalse(completedMid)
        assertEquals(5.5f, timer.currentPassedTime, 0.01f)
        assertEquals(14.5f, timer.remainingWaveTime, 0.01f)

        val completedEnd = timer.addToCurrentPassedTime(14.5f)
        assertTrue(completedEnd)
        assertEquals(0f, timer.remainingWaveTime, 0.01f)
        assertTrue(timer.isPause)

        // Duplicate-safe: subsequent calls must not emit completion again
        assertFalse(timer.addToCurrentPassedTime(1f))
    }

    // 3. Timer pause
    @Test
    fun test03_timerPauseFreezesTimerAndCombatProgression() {
        val waves = listOf(sampleWave(idx = 1, waveTime = 20f, baseHp = 200))
        val gsm = GameStateManager(waves = waves)
        gsm.startEncounter(
            initialBoardUnits = listOf(5 to CardInstance("u1", CardCatalog.demon)),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0
        )

        gsm.step(dt = 1.0f, nowMs = 1000L, relics = emptyList())
        val progressBeforePause = gsm.enemyManager.snapshotEnemies().first().pathProgress
        val remainingBeforePause = gsm.waveManager.timer.remainingWaveTime

        gsm.pauseBattle()
        assertEquals(BattlePhaseState.WAVE_PAUSED, gsm.phase)
        assertTrue(gsm.waveManager.timer.isPause)

        gsm.step(dt = 5.0f, nowMs = 6000L, relics = emptyList())
        assertEquals(remainingBeforePause, gsm.waveManager.timer.remainingWaveTime, 0.001f)
        assertEquals(progressBeforePause, gsm.enemyManager.snapshotEnemies().first().pathProgress, 0.001f)
    }

    // 4. Timer resume
    @Test
    fun test04_timerResumeContinuesCountdown() {
        val timer = WaveTimerComponent()
        timer.init()
        timer.startComponent(sampleWave(idx = 1, waveTime = 20f))

        timer.pause()
        assertFalse(timer.addToCurrentPassedTime(3f))
        assertEquals(20f, timer.remainingWaveTime, 0.01f)

        timer.resume()
        assertFalse(timer.isPause)
        timer.addToCurrentPassedTime(4f)
        assertEquals(16f, timer.remainingWaveTime, 0.01f)
        assertEquals(4f, timer.currentPassedTime, 0.01f)
    }

    // 5. Enemy spawning
    @Test
    fun test05_enemySpawningRespectsWaveCountDelayAndScaling() {
        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        val wave2 = sampleWave(
            idx = 2,
            spawnCount = 4,
            delayTime = 0.5f,
            baseHp = 50,
            incHp = 15,
            baseSpeed = 1.2f,
            incSpeed = 0.2f
        )
        enemyManager.beginWaveSpawning(wave2, spawnAllImmediately = false)

        // Lead enemy spawned immediately (remaining 3)
        assertEquals(1, enemyManager.snapshotEnemies().size)
        val lead = enemyManager.snapshotEnemies().first()
        assertEquals(65, lead.maxHp) // 50 + 15 * (2 - 1)
        assertEquals(1.4f, lead.speedTilesPerSec, 0.01f) // 1.2 + 0.2 * (2 - 1)

        // Advance past 3 delays
        repeat(4) {
            enemyManager.updateSpawningAndMovement(dt = 0.5f, isPaused = false)
        }
        assertEquals(4, enemyManager.snapshotEnemies().size)
    }

    // 6. Enemy path movement
    @Test
    fun test06_enemyPathMovementUpdatesPathIdxProgressAndEscape() {
        // Loop mode: updates currentPathIdx & wraps around 12f perimeter
        val loopManager = EnemyManager(
            pathPoints = WaveCatalog.defaultBoardPathPoints,
            escapeBehavior = EnemyEscapeBehavior.LOOP_PERIMETER
        )
        loopManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 1, baseSpeed = 2.0f))
        loopManager.updateSpawningAndMovement(dt = 2.5f, isPaused = false)
        val moved = loopManager.snapshotEnemies().first()
        assertTrue(moved.pathProgress > 4.48f)
        assertEquals(1, moved.currentPathIdx) // moved from top outside border (0) to right outside border (1)

        // Breach-and-despawn mode: reaching path end triggers escape counter and removes enemy
        val breachManager = EnemyManager(
            pathPoints = WaveCatalog.defaultBoardPathPoints,
            escapeBehavior = EnemyEscapeBehavior.BREACH_AND_DESPAWN
        )
        breachManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 1, baseSpeed = 5.0f))
        breachManager.updateSpawningAndMovement(dt = 3.0f, isPaused = false)
        assertEquals(1, breachManager.consumeEscapedCount())
        assertTrue(breachManager.snapshotEnemies().isEmpty())
    }

    // 7. Enemy HP and defense
    @Test
    fun test07_enemyHpAndDefenseAppliesConfigurableFormula() {
        val enemyManager = EnemyManager(
            pathPoints = WaveCatalog.defaultBoardPathPoints,
            defenseFormula = { raw, def -> (raw - def).coerceAtLeast(1) }
        )
        enemyManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 1, baseHp = 50, baseDefense = 4))
        val target = enemyManager.snapshotEnemies().first()

        val outcome = enemyManager.applyDamage(target.id, rawDamage = 15, nowMs = 100L)!!
        assertEquals(11, outcome.actualDamage) // 15 - 4
        assertEquals(39, outcome.enemy.hp)

        // Minimum 1 damage floor even if defense >= rawDamage
        val chipOutcome = enemyManager.applyDamage(target.id, rawDamage = 2, nowMs = 200L)!!
        assertEquals(1, chipOutcome.actualDamage)
        assertEquals(38, chipOutcome.enemy.hp)
    }

    // 8. Unit target selection
    @Test
    fun test08_unitTargetSelectionPicksNearestInRangeAndIgnoresOutOfRange() {
        val unitManager = UnitManager()
        val boardManager = BoardManager()
        val demonSlot = boardManager.snapshotSlots()[5].copy( // center-top-left (row=1, col=1) -> (1.5, 1.5)
            card = CardInstance("d1", CardCatalog.demon, attackRangeTiles = 2.0f),
            effectiveAtk = 10,
            effectiveAttacksPerSec = 1.0f,
            effectiveRangeTiles = 2.0f
        )

        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        enemyManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 2), spawnAllImmediately = true)
        val enemies = enemyManager.snapshotEnemies()
        val farEnemy = enemies[0].copy(pathProgress = 9.0f) // bottom-right outside corner (~4.24, 4.24), dist ~3.87 > 2.0
        val nearEnemy = enemies[1].copy(pathProgress = 2.0f) // top outside border (-0.24, 1.76), dist ~1.76 <= 2.0
        enemyManager.updateEnemy(farEnemy)
        enemyManager.updateEnemy(nearEnemy)

        val picked = unitManager.findTargetInRange(
            slot = demonSlot,
            enemies = enemyManager.snapshotEnemies(),
            enemyPositionProvider = enemyManager::positionFor
        )
        assertEquals(nearEnemy.id, picked?.id)

        // When only out-of-range enemy exists, returns null
        val nonePicked = unitManager.findTargetInRange(
            slot = demonSlot,
            enemies = listOf(farEnemy),
            enemyPositionProvider = enemyManager::positionFor
        )
        assertNull(nonePicked)
    }

    // 9. Unit attack cooldown (and stun lock)
    @Test
    fun test09_unitAttackCooldownAccumulatesAndRespectsStun() {
        val boardManager = BoardManager()
        val unitManager = UnitManager()
        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        val soulManager = SoulCurrencyManager()
        val statusSystem = StatusEffectSystem()
        val combatManager = CombatManager(unitManager, enemyManager, statusSystem, soulManager)

        boardManager.setupBoard(
            initialUnits = listOf(0 to CardInstance("d1", CardCatalog.demon, attackRangeTiles = 5.0f)),
            reserveCards = emptyList()
        )
        boardManager.recalculate(emptyList())
        enemyManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 1, baseHp = 100, baseDefense = 0))

        // Demon speed is 1.0/s; after 0.5s charge is 0.5 -> no attack yet
        val halfTick = combatManager.tickCombat(
            dt = 0.5f,
            nowMs = 500L,
            phase = BattlePhaseState.WAVE_RUNNING,
            waveIdx = 1,
            waveElapsedSec = 0.5f,
            boardManager = boardManager,
            curseAmplifier = 1f,
            soulsMultiplierBonus = 1f,
            hasCovenantChalice = false,
            showDamageNumbers = true
        )
        assertTrue(halfTick.strikes.isEmpty())
        assertEquals(100, enemyManager.snapshotEnemies().first().hp)

        // Another 0.55s completes cooldown -> fires 1 strike
        val fullTick = combatManager.tickCombat(
            dt = 0.55f,
            nowMs = 1050L,
            phase = BattlePhaseState.WAVE_RUNNING,
            waveIdx = 1,
            waveElapsedSec = 1.05f,
            boardManager = boardManager,
            curseAmplifier = 1f,
            soulsMultiplierBonus = 1f,
            hasCovenantChalice = false,
            showDamageNumbers = true
        )
        assertEquals(1, fullTick.strikes.size)
        assertEquals(90, enemyManager.snapshotEnemies().first().hp)

        // Apply STUN to the unit -> unit must not attack while stunned
        val slots = boardManager.snapshotSlots().toMutableList()
        slots[0] = unitManager.addStatusToUnit(
            slots[0],
            StatusEffectInstance(StatusEffectType.STUN, remainingSec = 2f, magnitude = 1f)
        )
        boardManager.updateSlots(slots)
        val stunnedTick = combatManager.tickCombat(
            dt = 1.1f,
            nowMs = 2150L,
            phase = BattlePhaseState.WAVE_RUNNING,
            waveIdx = 1,
            waveElapsedSec = 2.15f,
            boardManager = boardManager,
            curseAmplifier = 1f,
            soulsMultiplierBonus = 1f,
            hasCovenantChalice = false,
            showDamageNumbers = true
        )
        assertTrue(stunnedTick.strikes.isEmpty())
    }

    // 10. Enemy death & status effects (Burn / Poison / Heal / Death Splash)
    @Test
    fun test10_enemyDeathRemovesEnemyAndTriggersDeathSplashAndStatuses() {
        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        val soulManager = SoulCurrencyManager()
        val statusSystem = StatusEffectSystem()

        enemyManager.beginWaveSpawning(
            sampleWave(idx = 1, spawnCount = 2, baseHp = 12, baseDefense = 0),
            spawnAllImmediately = true
        )
        val enemies = enemyManager.snapshotEnemies()
        val e1 = enemies[0].copy(pathProgress = 0.5f)
        val e2 = enemies[1].copy(pathProgress = 1.0f, hp = 30, maxHp = 30)
        enemyManager.updateEnemy(e1)
        enemyManager.updateEnemy(e2)

        enemyManager.applyStatusEffect(
            e1.id,
            StatusEffectInstance(StatusEffectType.BURN, remainingSec = 2f, magnitude = 15f)
        )
        enemyManager.applyStatusEffect(
            e1.id,
            StatusEffectInstance(StatusEffectType.DEATH_SPLASH, remainingSec = 2f, magnitude = 10f)
        )

        val res = statusSystem.tickEnemyStatuses(
            dt = 1.0f,
            nowMs = 1000L,
            enemyManager = enemyManager,
            soulManager = soulManager
        )
        assertTrue(res.dotDamageApplied >= 12)
        val dead = enemyManager.purgeDeadEnemies()
        assertEquals(1, dead.size)
        assertEquals(e1.id, dead.first().id)

        // Nearby e2 took 10 death splash damage -> 20 HP remaining
        val surviving = enemyManager.snapshotEnemies().single()
        assertEquals(20, surviving.hp)
    }

    // 11. Soul reward & separate Enemy Money
    @Test
    fun test11_soulRewardGrantedOnceAndEnemyMoneyKeptSeparate() {
        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        val soulManager = SoulCurrencyManager(initialSouls = 10, initialEnemyMoney = 0)
        enemyManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 1, baseHp = 10, baseDefense = 0, enemyMoney = 15))
        val target = enemyManager.snapshotEnemies().first()

        val killOutcome = enemyManager.applyDamage(target.id, rawDamage = 25, nowMs = 100L)!!
        assertTrue(killOutcome.killedNow)
        soulManager.addSouls(killOutcome.soulsGranted)
        soulManager.addEnemyMoney(killOutcome.enemyMoneyGranted)

        // Duplicate damage on same dead enemy returns null and grants 0 extra rewards
        val duplicateOutcome = enemyManager.applyDamage(target.id, rawDamage = 25, nowMs = 110L)
        assertNull(duplicateOutcome)

        assertEquals(18, soulManager.currentSouls) // 10 + 8 base soul
        assertEquals(15, soulManager.currentEnemyMoney) // kept strictly separate from Souls
        assertFalse(soulManager.spendSouls(100))
        assertEquals(18, soulManager.currentSouls)
    }

    // 12. Reward generation
    @Test
    fun test12_rewardGenerationProducesThreeChoicesFromBattleRewardTable() {
        val rewardManager = RewardManager()
        val table = BattleRewardTable(
            id = 1,
            cardRarity = CardRarity.COMMON,
            cardChoiceCount = 3,
            soul = 30,
            rerollCount = 1
        )
        val session = rewardManager.setup(ClearRewardType.WAVE_CLEAR, table)

        assertNotNull(session)
        assertEquals(3, session!!.choices.size)
        assertEquals(1, session.rerollsRemaining)
        assertFalse(session.selectionCompleted)
    }

    // 13. Reward selection
    @Test
    fun test13_rewardSelectionAddsCardSoulsAndClosesSession() {
        val waves = listOf(
            sampleWave(idx = 1, spawnCount = 1, baseHp = 10, baseDefense = 0, waveTime = 15f),
            sampleWave(idx = 2, spawnCount = 2, baseHp = 20, baseDefense = 0, waveTime = 15f)
        )
        val gsm = GameStateManager(waves = waves)
        gsm.startEncounter(
            initialBoardUnits = listOf(0 to CardInstance("d1", CardCatalog.demon, attackRangeTiles = 5f)),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0
        )

        // Defeat wave 1 enemy to trigger REWARD_SELECTION
        gsm.step(dt = 1.2f, nowMs = 1200L, relics = emptyList())
        assertEquals(BattlePhaseState.REWARD_SELECTION, gsm.phase)
        val session = gsm.rewardManager.activeSession()!!
        val chosenDef = session.choices.first()
        val soulsBefore = gsm.soulManager.currentSouls

        val selected = gsm.selectRewardCard(chosenDef.id, emptyList()) { def ->
            CardInstance("reward_${def.id}", def)
        }
        assertTrue(selected)
        assertEquals(BattlePhaseState.WAVE_RUNNING, gsm.phase)
        assertNull(gsm.rewardManager.activeSession())
        assertEquals(2, gsm.waveManager.timer.currentWave)
        assertTrue(gsm.soulManager.currentSouls >= soulsBefore + session.rewardTable.soul)
        assertEquals(2, gsm.boardManager.occupiedCount())
    }

    // 14. Reroll
    @Test
    fun test14_rerollUsesFreeRerollThenCostsSoulsAndRejectsInsufficient() {
        val rewardManager = RewardManager(prototypeRerollCostSouls = 20)
        val soulManager = SoulCurrencyManager(initialSouls = 25)
        rewardManager.setup(
            ClearRewardType.WAVE_CLEAR,
            BattleRewardTable(id = 1, cardRarity = CardRarity.COMMON, rerollCount = 1)
        )

        // First reroll consumes free reroll (0 Souls spent)
        val afterFree = rewardManager.reroll(soulManager)!!
        assertEquals(0, afterFree.rerollsRemaining)
        assertEquals(25, soulManager.currentSouls)

        // Second reroll spends 20 Souls (5 left)
        val afterPaid = rewardManager.reroll(soulManager)
        assertNotNull(afterPaid)
        assertEquals(5, soulManager.currentSouls)

        // Third reroll fails cleanly because 5 < 20
        val rejected = rewardManager.reroll(soulManager)
        assertNull(rejected)
        assertEquals(5, soulManager.currentSouls)
    }

    // 15. Skip
    @Test
    fun test15_skipRewardClosesSelectionAndAdvancesWave() {
        val waves = listOf(
            sampleWave(idx = 1, spawnCount = 1, baseHp = 10, baseDefense = 0),
            sampleWave(idx = 2, spawnCount = 1, baseHp = 20, baseDefense = 0)
        )
        val gsm = GameStateManager(waves = waves)
        gsm.startEncounter(
            initialBoardUnits = listOf(0 to CardInstance("d1", CardCatalog.demon, attackRangeTiles = 5f)),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 10
        )
        gsm.step(dt = 1.2f, nowMs = 1200L, relics = emptyList())
        assertEquals(BattlePhaseState.REWARD_SELECTION, gsm.phase)

        val beforeSouls = gsm.soulManager.currentSouls
        assertTrue(gsm.skipRewardSelection(emptyList()))
        assertEquals(beforeSouls + 15, gsm.soulManager.currentSouls)
        assertEquals(BattlePhaseState.WAVE_RUNNING, gsm.phase)
        assertEquals(2, gsm.waveManager.timer.currentWave)
    }

    // 16. Duplicate reward prevention
    @Test
    fun test16_duplicateRewardPreventionBlocksSecondClaimOrSetup() {
        val rewardManager = RewardManager()
        val soulManager = SoulCurrencyManager()
        val session = rewardManager.setup(
            ClearRewardType.WAVE_CLEAR,
            BattleRewardTable(id = 1, cardRarity = CardRarity.COMMON, soul = 40)
        )!!

        // Cannot setup a second session while active
        assertNull(
            rewardManager.setup(
                ClearRewardType.ELITE_CLEAR,
                BattleRewardTable(id = 2, cardRarity = CardRarity.RARE, soul = 99)
            )
        )

        val firstId = session.choices.first().id
        val secondId = session.choices.last().id
        var appliedCount = 0

        assertTrue(rewardManager.giveReward(firstId, soulManager) { appliedCount++ })
        assertFalse(rewardManager.giveReward(secondId, soulManager) { appliedCount++ })
        assertFalse(rewardManager.skip(soulManager))
        assertEquals(1, appliedCount)
        assertEquals(40, soulManager.currentSouls)
    }

    // 17. Wave transition waits for reward selection completion
    @Test
    fun test17_waveTransitionWaitsForRewardSelectionCompletion() {
        val waves = listOf(
            sampleWave(idx = 1, spawnCount = 1, baseHp = 10, baseDefense = 0),
            sampleWave(idx = 2, spawnCount = 2, baseHp = 25, baseDefense = 0)
        )
        val gsm = GameStateManager(waves = waves)
        gsm.startEncounter(
            initialBoardUnits = listOf(0 to CardInstance("d1", CardCatalog.demon, attackRangeTiles = 5f)),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0
        )
        gsm.step(dt = 1.2f, nowMs = 1200L, relics = emptyList())

        assertEquals(BattlePhaseState.REWARD_SELECTION, gsm.phase)
        assertEquals(1, gsm.waveManager.timer.currentWave)

        // Stepping battle while in REWARD_SELECTION does not advance wave or timer
        gsm.step(dt = 5.0f, nowMs = 6200L, relics = emptyList())
        assertEquals(1, gsm.waveManager.timer.currentWave)
        assertEquals(BattlePhaseState.REWARD_SELECTION, gsm.phase)
    }

    // 18. Boss wave
    @Test
    fun test18_bossWaveSpawnsBossAndCompletesToVictory() {
        val bossWave = sampleWave(
            idx = 1,
            isBoss = true,
            spawnCount = 1,
            baseHp = 15,
            baseDefense = 0,
            waveTime = 25f
        )
        val gsm = GameStateManager(waves = listOf(bossWave))
        gsm.startEncounter(
            initialBoardUnits = listOf(0 to CardInstance("k1", CardCatalog.abyssalKnight, attackRangeTiles = 5f)),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0
        )

        val spawnedBoss = gsm.enemyManager.snapshotEnemies().first()
        assertTrue(spawnedBoss.isBoss)
        assertEquals(EnemyArchetype.ASH_BOSS, spawnedBoss.archetype)

        // Knight has 20 ATK; after 1.1s (~1 attack/sec) boss dies and final wave reaches VICTORY
        gsm.step(dt = 1.2f, nowMs = 1200L, relics = emptyList())
        assertEquals(BattlePhaseState.VICTORY, gsm.phase)
        assertTrue(gsm.soulManager.currentSouls > 0)
    }

    // 19. Elite wave
    @Test
    fun test19_eliteWaveGrantsOneTimeEliteReward() {
        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        val eliteWave = sampleWave(idx = 1, isElite = true, spawnCount = 1, baseHp = 20, baseDefense = 0)
        enemyManager.beginWaveSpawning(eliteWave)
        val elite = enemyManager.snapshotEnemies().first()

        assertTrue(elite.grantsEliteReward)
        assertFalse(elite.hasGrantedEliteReward)

        val firstHit = enemyManager.applyDamage(elite.id, rawDamage = 10, nowMs = 100L)!!
        assertFalse(firstHit.eliteRewardGranted)

        val lethalHit = enemyManager.applyDamage(elite.id, rawDamage = 15, nowMs = 200L)!!
        assertTrue(lethalHit.killedNow)
        assertTrue(lethalHit.eliteRewardGranted)
        assertTrue(lethalHit.enemy.hasGrantedEliteReward)
    }

    // 20. Game over
    @Test
    fun test20_gameOverWhenAltarIntegrityReachesZeroStopsTimerAndCombat() {
        val waves = listOf(sampleWave(idx = 1, spawnCount = 1, baseHp = 500, baseSpeed = 6.0f))
        val gsm = GameStateManager(
            waves = waves,
            completionConfig = WaveCompletionConfig(escapeBehavior = EnemyEscapeBehavior.BREACH_AND_DESPAWN)
        )
        gsm.startEncounter(
            initialBoardUnits = emptyList(),
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0,
            altarHp = 1
        )

        // Speed 6 tiles/s * 2.5s = 15 tiles > 12 perimeter -> enemy escapes and drops altar to 0
        gsm.step(dt = 2.5f, nowMs = 2500L, relics = emptyList())

        assertEquals(0, gsm.altarIntegrity)
        assertEquals(BattlePhaseState.GAME_OVER, gsm.phase)
        assertTrue(gsm.waveManager.timer.isPause)

        // Further steps do nothing once GAME_OVER
        gsm.step(dt = 3.0f, nowMs = 5500L, relics = emptyList())
        assertEquals(BattlePhaseState.GAME_OVER, gsm.phase)
    }

    // Bonus check: Board 4x4 occupancy & 6-unit reserve bounds
    @Test
    fun bonus_boardManagerEnforces4x4BoundsAndReserveCapacity() {
        val boardManager = BoardManager()
        val reserve = (1..8).map { CardInstance("r$it", CardCatalog.skull) }
        boardManager.setupBoard(
            initialUnits = listOf(0 to CardInstance("u1", CardCatalog.demon)),
            reserveCards = reserve
        )
        assertEquals(1, boardManager.occupiedCount())
        assertEquals(6, boardManager.snapshotReserve().size) // capped at reserveMaxSize=6
        assertFalse(boardManager.deployFromReserve("r1", row = 0, col = 0)) // already occupied
        assertTrue(boardManager.deployFromReserve("r1", row = 1, col = 1))
        assertEquals(2, boardManager.occupiedCount())
    }

    @Test
    fun bonus_allDeckCardsStartOnGridAndEnemyWalksOutside4x4Border() {
        val enemyManager = EnemyManager(WaveCatalog.defaultBoardPathPoints)
        enemyManager.beginWaveSpawning(sampleWave(idx = 1, spawnCount = 1, baseSpeed = 2.0f))
        for (stepIdx in 0..20) {
            enemyManager.updateSpawningAndMovement(dt = 0.45f, isPaused = false)
            val pos = enemyManager.positionFor(enemyManager.snapshotEnemies().first())
            val strictlyInsideGrid = pos.row > 0f && pos.row < 4f && pos.col > 0f && pos.col < 4f
            assertFalse("Enemy walked inside 4x4 grid at step $stepIdx: $pos", strictlyInsideGrid)
        }

        val deck = listOf(
            CardInstance("c1", CardCatalog.flaterrer),
            CardInstance("c2", CardCatalog.demon),
            CardInstance("c3", CardCatalog.meat),
            CardInstance("c4", CardCatalog.hellbat)
        )
        val placementOrder = listOf(5, 6, 15, 9, 10, 0, 3, 12, 1, 2, 4, 7, 8, 11, 13, 14)
        val gsm = GameStateManager(waves = listOf(sampleWave(idx = 1)))
        gsm.startEncounter(
            initialBoardUnits = deck.mapIndexed { idx, card -> placementOrder[idx] to card },
            reserveUnits = emptyList(),
            relics = emptyList(),
            initialSouls = 0
        )
        assertEquals(deck.size, gsm.boardManager.occupiedCount())
        assertTrue(gsm.boardManager.snapshotReserve().isEmpty())
    }
}
