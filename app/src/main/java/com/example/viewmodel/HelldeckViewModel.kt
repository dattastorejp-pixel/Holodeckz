package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CardCatalog
import com.example.data.HelldeckPreferencesRepository
import com.example.data.WaveCatalog
import com.example.engine.SynergyEngine
import com.example.engine.battle.GameStateManager
import com.example.model.BattlePhaseState
import com.example.model.BattleState
import com.example.model.CardDefinition
import com.example.model.CardInstance
import com.example.model.CardKind
import com.example.model.CursorIdol
import com.example.model.FloatingNumber
import com.example.model.HelldeckUiState
import com.example.model.LootReward
import com.example.model.MapNode
import com.example.model.MapNodeType
import com.example.model.RunPhase
import com.example.model.ShopOffer
import com.example.model.StatusEffectInstance
import com.example.model.StatusEffectType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class HelldeckViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = HelldeckPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(HelldeckUiState())
    val uiState: StateFlow<HelldeckUiState> = _uiState.asStateFlow()

    private var combatLoopJob: Job? = null
    private var gameStateManager: GameStateManager? = null
    private var nextInstanceCounter = 1
    private var nextFloatId = 1L

    init {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    private fun createInstance(def: CardDefinition): CardInstance {
        val id = "card_${nextInstanceCounter++}_${def.id}"
        viewModelScope.launch { prefsRepo.markCardDiscovered(def.id) }
        return CardInstance(instanceId = id, definition = def)
    }

    // --- Navigation Actions ---

    fun openCursorSelect() {
        stopCombatLoop()
        _uiState.update {
            it.copy(
                phase = RunPhase.CURSOR_SELECT,
                statusBanner = null
            )
        }
    }

    fun openCollection() {
        stopCombatLoop()
        _uiState.update { it.copy(phase = RunPhase.COLLECTION) }
    }

    private var previousPhaseBeforeSettings: RunPhase = RunPhase.TITLE

    fun openSettings() {
        val current = _uiState.value.phase
        if (current != RunPhase.SETTINGS) {
            previousPhaseBeforeSettings = current
        }
        _uiState.update { it.copy(phase = RunPhase.SETTINGS) }
    }

    fun returnFromSettings() {
        val target = previousPhaseBeforeSettings
        _uiState.update { it.copy(phase = target) }
        if (target == RunPhase.BATTLE) {
            startCombatLoop()
        }
    }

    fun returnToTitle() {
        stopCombatLoop()
        _uiState.update {
            it.copy(
                phase = RunPhase.TITLE,
                battle = null,
                statusBanner = null
            )
        }
    }

    fun selectIdol(idol: CursorIdol) {
        _uiState.update { it.copy(selectedIdol = idol) }
    }

    fun confirmIdolAndStartRun() {
        nextInstanceCounter = 1
        val starters = listOf(
            createInstance(CardCatalog.flaterrer),
            createInstance(CardCatalog.demon),
            createInstance(CardCatalog.meat)
        )
        val initialMap = SynergyEngine.generateRunMap()
        _uiState.update {
            it.copy(
                phase = RunPhase.STARTER_REVEAL,
                souls = 0,
                rerolls = 0,
                altarIntegrity = 3,
                maxAltarIntegrity = 3,
                deck = starters,
                relics = emptyList(),
                mapNodes = initialMap,
                currentEvent = null,
                eventOutcomeText = null,
                shopOffers = emptyList(),
                battle = null,
                statusBanner = null
            )
        }
    }

    fun startOpeningBattleFromReveal() {
        val firstNode = _uiState.value.mapNodes.firstOrNull { it.row == 0 } ?: return
        enterBattleNode(firstNode)
    }

    // --- Map & Node Routing ---

    fun selectMapNode(node: MapNode) {
        if (!node.available || node.completed) return
        when (node.type) {
            MapNodeType.BATTLE, MapNodeType.ELITE, MapNodeType.BOSS -> enterBattleNode(node)
            MapNodeType.EVENT -> enterEventNode(node)
            MapNodeType.SHOP -> enterShopNode(node)
            MapNodeType.UPGRADE -> enterUpgradeNode(node)
            MapNodeType.TREASURE -> enterTreasureNode(node)
        }
    }

    private fun markNodeCompleted(nodeId: String) {
        val nodes = _uiState.value.mapNodes
        val completedNode = nodes.firstOrNull { it.id == nodeId } ?: return
        val nextIds = completedNode.nextIds.toSet()

        val updated = nodes.map { n ->
            when {
                n.id == nodeId -> n.copy(completed = true, available = false)
                n.row == completedNode.row -> n.copy(available = false)
                n.id in nextIds -> n.copy(available = true)
                else -> n
            }
        }
        _uiState.update { it.copy(mapNodes = updated) }
    }

    private fun enterEventNode(node: MapNode) {
        val event = CardCatalog.allEvents.random()
        markNodeCompleted(node.id)
        _uiState.update {
            it.copy(
                phase = RunPhase.EVENT,
                currentEvent = event,
                eventOutcomeText = null
            )
        }
    }

    fun chooseEventOption(choiceId: String) {
        val state = _uiState.value
        val outcome = when (choiceId) {
            "offer_integrity" -> {
                val relic = (CardCatalog.allRelics - state.relics.toSet()).randomOrNull()
                    ?: CardCatalog.allRelics.random()
                val newHp = (state.altarIntegrity - 1).coerceAtLeast(1)
                _uiState.update {
                    it.copy(
                        altarIntegrity = newHp,
                        souls = it.souls + 120,
                        relics = (it.relics + relic).distinctBy { r -> r.id }
                    )
                }
                "Blood pools in the iron bowl. Gained +120 Souls and relic: ${relic.name}."
            }
            "offer_souls" -> {
                if (state.souls < 45) {
                    "You lack 45 Souls. The bowl remains silent."
                } else {
                    val upgraded = state.deck.toMutableList()
                    val targetIdx = upgraded.indexOfFirst { it.definition.kind == CardKind.UNIT }
                    if (targetIdx >= 0) {
                        val c = upgraded[targetIdx]
                        upgraded[targetIdx] = c.copy(bonusAtk = c.bonusAtk + 5)
                    }
                    _uiState.update { it.copy(souls = it.souls - 45, deck = upgraded) }
                    "Ash clings to your deck. A unit gained +5 ATK."
                }
            }
            "walk_past" -> {
                _uiState.update { it.copy(rerolls = it.rerolls + 1) }
                "You snatch a carved bone die from the dark. Gained +1 Reroll."
            }
            "take_meat" -> {
                val extra = listOf(createInstance(CardCatalog.meat), createInstance(CardCatalog.meat))
                _uiState.update { it.copy(deck = it.deck + extra) }
                "The butcher tosses two heavy cuts of Meat into your pack."
            }
            "hire_demon" -> {
                if (state.souls < 55) {
                    "Not enough Souls (need 55)."
                } else {
                    _uiState.update {
                        it.copy(
                            souls = it.souls - 55,
                            deck = it.deck + createInstance(CardCatalog.demon)
                        )
                    }
                    "A snarling Demon steps from the smoke and joins your Deck."
                }
            }
            "steal_cleaver" -> {
                val healed = (state.altarIntegrity + 1).coerceAtMost(state.maxAltarIntegrity)
                _uiState.update { it.copy(altarIntegrity = healed) }
                "Embers mend the cracked altar (+1 Integrity)."
            }
            "free_knight" -> {
                if (state.souls < 70) {
                    "You need 70 Souls to break the seal."
                } else {
                    _uiState.update {
                        it.copy(
                            souls = it.souls - 70,
                            deck = it.deck + createInstance(CardCatalog.abyssalKnight)
                        )
                    }
                    "Abyssal Knight pledges its blade to your Covenant!"
                }
            }
            "free_bats" -> {
                _uiState.update {
                    it.copy(
                        souls = it.souls + 20,
                        deck = it.deck + createInstance(CardCatalog.hellbat)
                    )
                }
                "A screeching Hellbat nests in your hand (+20 Souls)."
            }
            "pray" -> {
                _uiState.update { it.copy(rerolls = it.rerolls + 2) }
                "Gained +2 Rerolls from the etched gallows."
            }
            "bless_card" -> {
                val idx = state.deck.indexOfFirst { it.definition.kind == CardKind.UNIT }
                if (idx >= 0) {
                    val updated = state.deck.toMutableList()
                    val target = updated[idx]
                    updated[idx] = target.copy(covenantBlessed = true, bonusSpdPct = target.bonusSpdPct + 15)
                    _uiState.update { it.copy(deck = updated) }
                    "${target.definition.name} is Covenant Blessed (+4 ATK, +15% SPD)!"
                } else {
                    "No units available to bless."
                }
            }
            else -> {
                _uiState.update { it.copy(souls = it.souls + 75) }
                "Gathered +75 Souls from the dripping inkwell."
            }
        }
        _uiState.update { it.copy(eventOutcomeText = outcome) }
    }

    fun leaveEventToMap() {
        _uiState.update { it.copy(phase = RunPhase.MAP, currentEvent = null, eventOutcomeText = null) }
    }

    private fun enterTreasureNode(node: MapNode) {
        markNodeCompleted(node.id)
        val availableRelic = (CardCatalog.allRelics - _uiState.value.relics.toSet()).randomOrNull()
        val bonusCard = CardCatalog.allCards.filter { it.rarity != CardCatalog.flaterrer.rarity }.random()
        _uiState.update {
            it.copy(
                souls = it.souls + 85,
                rerolls = it.rerolls + 1,
                relics = if (availableRelic != null) it.relics + availableRelic else it.relics,
                deck = it.deck + createInstance(bonusCard),
                phase = RunPhase.MAP,
                statusBanner = "Chest opened: +85 Souls, +1 Reroll, ${bonusCard.name}" +
                    (availableRelic?.let { r -> ", Relic: ${r.name}" } ?: "")
            )
        }
    }

    private fun enterShopNode(node: MapNode) {
        markNodeCompleted(node.id)
        val pickedCards = CardCatalog.allCards.shuffled().take(3)
        val offers = pickedCards.mapIndexed { idx, card ->
            ShopOffer(id = "shop_card_$idx", card = card, price = card.shopCost)
        } + listOf(
            ShopOffer(id = "shop_reroll", isRerollPack = true, price = 35),
            ShopOffer(id = "shop_heal", isHealRitual = true, price = 50)
        )
        _uiState.update {
            it.copy(
                phase = RunPhase.SHOP,
                shopOffers = offers,
                statusBanner = null
            )
        }
    }

    fun buyShopOffer(offerId: String) {
        val state = _uiState.value
        val offer = state.shopOffers.firstOrNull { it.id == offerId && !it.sold } ?: return
        if (state.souls < offer.price) {
            _uiState.update { it.copy(statusBanner = "Insufficient Souls!") }
            return
        }

        val updatedOffers = state.shopOffers.map { if (it.id == offerId) it.copy(sold = true) else it }
        when {
            offer.card != null -> {
                _uiState.update {
                    it.copy(
                        souls = it.souls - offer.price,
                        deck = it.deck + createInstance(offer.card),
                        shopOffers = updatedOffers,
                        statusBanner = "Purchased ${offer.card.name}!"
                    )
                }
            }
            offer.isRerollPack -> {
                _uiState.update {
                    it.copy(
                        souls = it.souls - offer.price,
                        rerolls = it.rerolls + 2,
                        shopOffers = updatedOffers,
                        statusBanner = "Purchased +2 Rerolls!"
                    )
                }
            }
            offer.isHealRitual -> {
                _uiState.update {
                    it.copy(
                        souls = it.souls - offer.price,
                        altarIntegrity = (it.altarIntegrity + 1).coerceAtMost(it.maxAltarIntegrity),
                        shopOffers = updatedOffers,
                        statusBanner = "Altar Integrity restored (+1)!"
                    )
                }
            }
        }
    }

    fun leaveShopToMap() {
        _uiState.update { it.copy(phase = RunPhase.MAP, statusBanner = null) }
    }

    private fun enterUpgradeNode(node: MapNode) {
        markNodeCompleted(node.id)
        _uiState.update { it.copy(phase = RunPhase.UPGRADE, statusBanner = null) }
    }

    fun upgradeCardInDeck(instanceId: String) {
        val updated = _uiState.value.deck.map { card ->
            if (card.instanceId == instanceId) {
                if (card.definition.kind == CardKind.RESOURCE) {
                    card.copy(covenantBlessed = true)
                } else {
                    card.copy(bonusAtk = card.bonusAtk + 5, bonusSpdPct = card.bonusSpdPct + 20)
                }
            } else card
        }
        _uiState.update {
            it.copy(
                deck = updated,
                phase = RunPhase.MAP,
                statusBanner = "Card forged at the crimson anvil!"
            )
        }
    }

    fun skipUpgradeToMap() {
        _uiState.update { it.copy(phase = RunPhase.MAP) }
    }

    // --- Battle Initialization & Loop ---

    private fun enterBattleNode(node: MapNode) {
        stopCombatLoop()
        val state = _uiState.value
        val isElite = node.type == MapNodeType.ELITE
        val isBoss = node.type == MapNodeType.BOSS
        val rowScale = node.row + 1
        val waves = WaveCatalog.buildEncounterWaves(
            isEliteEncounter = isElite,
            isBossEncounter = isBoss,
            difficultyScale = rowScale.coerceAtMost(3)
        )

        val gsm = GameStateManager(waves = waves)
        gameStateManager = gsm

        val hasDice = state.relics.any { it.id == "bone_dice" }
        // Place every card in deck onto the 4x4 grid automatically (center-out order, up to 16 cells)
        val placementOrder = listOf(5, 6, 15, 9, 10, 0, 3, 12, 1, 2, 4, 7, 8, 11, 13, 14)
        val initialUnits = state.deck
            .take(placementOrder.size)
            .mapIndexed { idx, card -> placementOrder[idx] to card }

        gsm.startEncounter(
            initialBoardUnits = initialUnits,
            reserveUnits = emptyList(),
            relics = state.relics,
            initialSouls = state.souls,
            initialEnemyMoney = state.enemyMoney,
            altarHp = state.altarIntegrity
        )

        val wave = gsm.waveManager.currentWaveTable()
        val enemies = gsm.enemyManager.snapshotEnemies()
        val enemyTitle = when {
            isBoss -> "Seraph of Ash"
            isElite -> "Winged Executioner"
            else -> wave?.enemyName ?: "Fallen Choir"
        }

        val battle = BattleState(
            nodeId = node.id,
            battlePhase = gsm.phase,
            isElite = isElite,
            isBoss = isBoss,
            enemyTitle = enemyTitle,
            currentWave = gsm.waveManager.timer.currentWave,
            totalWaves = gsm.waveManager.totalWaves,
            waveHp = enemies.sumOf { it.hp },
            waveMaxHp = enemies.sumOf { it.maxHp }.coerceAtLeast(1),
            waveTimerSec = gsm.waveManager.timer.remainingWaveTime,
            waveMaxTimerSec = gsm.waveManager.timer.totalWaveDuration.coerceAtLeast(1f),
            waveElapsedSec = gsm.waveManager.timer.currentPassedTime,
            board = gsm.boardManager.snapshotSlots(),
            hand = emptyList(),
            selectedHandInstanceId = null,
            enemies = enemies,
            combatLog = gsm.snapshotLog(),
            speedMultiplier = state.settings.defaultSpeed,
            cursorCooldownRemaining = 0f
        )

        _uiState.update {
            it.copy(
                phase = RunPhase.BATTLE,
                rerolls = it.rerolls + if (hasDice) 1 else 0,
                battle = battle,
                statusBanner = null
            )
        }
        startCombatLoop()
    }

    private fun startCombatLoop() {
        combatLoopJob?.cancel()
        combatLoopJob = viewModelScope.launch {
            val tickMs = 50L
            while (true) {
                delay(tickMs)
                tickCombat(tickMs / 1000f)
            }
        }
    }

    private fun stopCombatLoop() {
        combatLoopJob?.cancel()
        combatLoopJob = null
    }

    private fun tickCombat(rawDt: Float) {
        val state = _uiState.value
        if (state.phase != RunPhase.BATTLE) return
        val battle = state.battle ?: return
        val gsm = gameStateManager ?: return

        if (battle.isPaused ||
            battle.covenantOffer != null ||
            battle.rewardSession != null ||
            battle.lootReward != null ||
            battle.inspectCard != null
        ) {
            return
        }

        val dt = rawDt * battle.speedMultiplier
        val nowMs = System.currentTimeMillis()

        val cooldown = (battle.cursorCooldownRemaining - dt).coerceAtLeast(0f)
        val frenzyTimer = (battle.frenzyTimerSec - dt).coerceAtLeast(0f)
        val curseTimer = (battle.curseTimerSec - dt).coerceAtLeast(0f)
        val plagueTimer = (battle.plagueTimerSec - dt).coerceAtLeast(0f)
        val bloodTimer = (battle.bloodAtkBonusTimerSec - dt).coerceAtLeast(0f)

        gsm.step(
            dt = dt,
            nowMs = nowMs,
            relics = state.relics,
            curseAmplifier = if (curseTimer > 0f) 1.3f else 1f,
            globalSlowMultiplier = if (plagueTimer > 0f) 0.6f else 1f,
            frenzySlotIndex = battle.frenzySlotIndex,
            frenzyActive = frenzyTimer > 0f,
            bloodBonusActive = bloodTimer > 0f,
            showDamageNumbers = state.settings.showDamageNumbers
        )

        syncStateFromGameManager(
            gsm = gsm,
            battle = battle,
            cooldown = cooldown,
            frenzyTimer = frenzyTimer,
            curseTimer = curseTimer,
            plagueTimer = plagueTimer,
            bloodTimer = bloodTimer
        )
    }

    private fun syncStateFromGameManager(
        gsm: GameStateManager,
        battle: BattleState,
        cooldown: Float = battle.cursorCooldownRemaining,
        frenzyTimer: Float = battle.frenzyTimerSec,
        curseTimer: Float = battle.curseTimerSec,
        plagueTimer: Float = battle.plagueTimerSec,
        bloodTimer: Float = battle.bloodAtkBonusTimerSec
    ) {
        val state = _uiState.value
        val livingEnemies = gsm.enemyManager.snapshotEnemies()
        val waveTable = gsm.waveManager.currentWaveTable()
        val rewardSession = gsm.rewardManager.activeSession()

        var nextRunPhase = state.phase
        var lootReward = battle.lootReward

        if (gsm.phase == BattlePhaseState.VICTORY) {
            viewModelScope.launch {
                prefsRepo.recordRunProgress(gsm.waveManager.timer.currentWave, victory = battle.isBoss)
            }
            if (battle.isBoss) {
                nextRunPhase = RunPhase.VICTORY
                stopCombatLoop()
            } else if (lootReward == null) {
                val lootSouls = if (battle.isElite) 185 else 130 + gsm.waveManager.totalWaves * 5
                val lootRerolls = if (battle.isElite) 2 else 1
                val bonusRelic = if (battle.isElite) {
                    (CardCatalog.allRelics - state.relics.toSet()).randomOrNull()
                } else null
                lootReward = LootReward(
                    souls = lootSouls,
                    rerolls = lootRerolls,
                    bonusRelic = bonusRelic
                )
            }
        } else if (gsm.phase == BattlePhaseState.GAME_OVER) {
            nextRunPhase = RunPhase.DEFEAT
            stopCombatLoop()
            viewModelScope.launch {
                prefsRepo.recordRunProgress(gsm.waveManager.timer.currentWave, victory = false)
            }
        }

        // Check mid-wave Covenant Draft trigger if not already in wave reward selection
        var covenantOffer = battle.covenantOffer
        if (lootReward == null &&
            rewardSession == null &&
            covenantOffer == null &&
            gsm.phase == BattlePhaseState.WAVE_RUNNING &&
            gsm.covenantCharge >= battle.covenantMax
        ) {
            gsm.consumeCovenantCharge(battle.covenantMax)
            covenantOffer = rollCovenantChoices()
        }

        // Eldritch Cultist passive: +1 Reroll every 5 kills
        val prevKills = battle.killsCount
        val newKills = gsm.killsCount
        val cultistReroll = if (
            state.selectedIdol == CursorIdol.ELDRITCH_CULTIST &&
            newKills > prevKills &&
            newKills % 5 == 0
        ) 1 else 0

        val waveEnemyTitle = when {
            battle.isBoss -> "Seraph of Ash"
            battle.isElite -> "Winged Executioner"
            else -> waveTable?.enemyName ?: battle.enemyTitle
        }

        val currentWaveMax = livingEnemies.sumOf { it.maxHp }.coerceAtLeast(waveTable?.baseHp ?: battle.waveMaxHp)

        _uiState.update { prev ->
            prev.copy(
                phase = nextRunPhase,
                souls = gsm.soulManager.currentSouls,
                enemyMoney = gsm.soulManager.currentEnemyMoney,
                rerolls = prev.rerolls + cultistReroll,
                altarIntegrity = gsm.altarIntegrity,
                battle = if (nextRunPhase == RunPhase.VICTORY || nextRunPhase == RunPhase.DEFEAT) {
                    null
                } else {
                    battle.copy(
                        battlePhase = gsm.phase,
                        enemyTitle = waveEnemyTitle,
                        currentWave = gsm.waveManager.timer.currentWave,
                        totalWaves = gsm.waveManager.totalWaves,
                        waveHp = livingEnemies.sumOf { it.hp },
                        waveMaxHp = currentWaveMax,
                        waveTimerSec = gsm.waveManager.timer.remainingWaveTime,
                        waveMaxTimerSec = gsm.waveManager.timer.totalWaveDuration.coerceAtLeast(1f),
                        waveElapsedSec = gsm.waveManager.timer.currentPassedTime,
                        board = gsm.boardManager.snapshotSlots(),
                        hand = gsm.boardManager.snapshotReserve(),
                        enemies = livingEnemies,
                        strikes = gsm.snapshotStrikes(),
                        floatingNumbers = gsm.snapshotFloats(),
                        covenantCharge = gsm.covenantCharge % battle.covenantMax,
                        cursorCooldownRemaining = cooldown,
                        frenzyTimerSec = frenzyTimer,
                        frenzySlotIndex = if (frenzyTimer > 0f) battle.frenzySlotIndex else null,
                        curseTimerSec = curseTimer,
                        plagueTimerSec = plagueTimer,
                        bloodAtkBonusTimerSec = bloodTimer,
                        covenantOffer = covenantOffer,
                        rewardSession = rewardSession,
                        lootReward = lootReward,
                        combatLog = gsm.snapshotLog(),
                        killsCount = newKills
                    )
                }
            )
        }
    }

    private fun rollCovenantChoices(): List<CardDefinition> {
        return CardCatalog.allCards.shuffled(Random(System.nanoTime())).take(3)
    }

    // --- Interactive Battle Controls ---

    fun selectHandCard(instanceId: String) {
        // Deck cards are always auto-present on the 4x4 grid; direct deck-to-grid placement is disabled.
    }

    fun onBoardTileTapped(slotIndex: Int) {
        val state = _uiState.value
        val battle = state.battle ?: return
        val gsm = gameStateManager ?: return
        if (battle.covenantOffer != null || battle.rewardSession != null || battle.lootReward != null) return

        val tappedSlot = battle.board.getOrNull(slotIndex) ?: return

        // Reposition / swap cards already present on the 4x4 grid
        val prevBoardIdx = battle.selectedBoardIndex
        if (prevBoardIdx != null) {
            if (prevBoardIdx == slotIndex) {
                _uiState.update { it.copy(battle = battle.copy(selectedBoardIndex = null)) }
                return
            }
            if (!gsm.boardManager.swapSlots(prevBoardIdx, slotIndex)) return
            val devourRes = gsm.boardManager.recalculate(
                relics = state.relics,
                frenzySlotIndex = battle.frenzySlotIndex,
                frenzyActive = battle.frenzyTimerSec > 0f,
                bloodBonusActive = battle.bloodAtkBonusTimerSec > 0f
            )
            gsm.soulManager.addSouls(devourRes.soulsGained)
            devourRes.devourEvents.forEach { (_, label) -> gsm.appendLog("Synergy triggered: $label") }

            _uiState.update {
                it.copy(
                    souls = gsm.soulManager.currentSouls,
                    battle = battle.copy(
                        board = gsm.boardManager.snapshotSlots(),
                        selectedBoardIndex = null,
                        selectedHandInstanceId = null,
                        combatLog = gsm.snapshotLog()
                    )
                )
            }
            return
        }

        // Select a card currently on the 4x4 grid
        if (tappedSlot.card != null) {
            _uiState.update {
                it.copy(
                    battle = battle.copy(
                        selectedBoardIndex = slotIndex,
                        selectedHandInstanceId = null
                    )
                )
            }
        }
    }

    fun triggerCursorAbility() {
        val state = _uiState.value
        val battle = state.battle ?: return
        val gsm = gameStateManager ?: return
        if (battle.cursorCooldownRemaining > 0f || gsm.phase != BattlePhaseState.WAVE_RUNNING) return

        val nowMs = System.currentTimeMillis()
        val idol = state.selectedIdol
        var frenzyTimer = battle.frenzyTimerSec
        var frenzySlot = battle.frenzySlotIndex
        var curseTimer = battle.curseTimerSec
        var plagueTimer = battle.plagueTimerSec
        var bloodTimer = battle.bloodAtkBonusTimerSec

        val enemies = gsm.enemyManager.snapshotEnemies()

        when (idol) {
            CursorIdol.FRENZIED_MAW -> {
                enemies.firstOrNull()?.let { target ->
                    val outcome = gsm.enemyManager.applyDamage(target.id, 28, nowMs)
                    if (outcome != null && outcome.killedNow) {
                        gsm.soulManager.addSouls(outcome.soulsGranted)
                        gsm.soulManager.addEnemyMoney(outcome.enemyMoneyGranted)
                    }
                }
                val targetSlot = battle.selectedBoardIndex
                    ?: battle.board.indexOfFirst { it.card?.definition?.kind == CardKind.UNIT }.takeIf { it >= 0 }
                if (targetSlot != null) {
                    frenzySlot = targetSlot
                    frenzyTimer = 5f
                }
                gsm.appendLog("Idol cast: Frenzied Bite!")
            }
            CursorIdol.THORNY_OWL -> {
                enemies.firstOrNull()?.let { target ->
                    val outcome = gsm.enemyManager.applyDamage(target.id, 18, nowMs)
                    if (outcome != null && outcome.killedNow) {
                        gsm.soulManager.addSouls(outcome.soulsGranted)
                        gsm.soulManager.addEnemyMoney(outcome.enemyMoneyGranted)
                    }
                }
                curseTimer = 6f
                gsm.appendLog("Idol cast: Gaze of Thorns (+30% DMG taken)!")
            }
            CursorIdol.BLOOD_HARE -> {
                gsm.soulManager.addSouls(12)
                bloodTimer = 5f
                gsm.appendLog("Idol cast: Blood Harvest (+12 Souls, +3 ATK)!")
            }
            CursorIdol.ELDRITCH_CULTIST -> {
                val totalVolley = battle.board.sumOf { it.effectiveAtk }.coerceAtLeast(10)
                if (enemies.isNotEmpty()) {
                    val split = (totalVolley / enemies.size).coerceAtLeast(1)
                    enemies.forEach { target ->
                        val outcome = gsm.enemyManager.applyDamage(target.id, split, nowMs)
                        if (outcome != null && outcome.killedNow) {
                            gsm.soulManager.addSouls(outcome.soulsGranted)
                            gsm.soulManager.addEnemyMoney(outcome.enemyMoneyGranted)
                        }
                    }
                }
                gsm.appendLog("Idol cast: Eldritch Pact volley ($totalVolley DMG)!")
            }
            CursorIdol.PLAGUE_CROW -> {
                plagueTimer = 5f
                enemies.forEach { target ->
                    gsm.enemyManager.applyStatusEffect(
                        target.id,
                        StatusEffectInstance(StatusEffectType.SLOW, remainingSec = 5f, magnitude = 0.4f, sourceId = "idol")
                    )
                    gsm.enemyManager.applyStatusEffect(
                        target.id,
                        StatusEffectInstance(StatusEffectType.POISON, remainingSec = 5f, magnitude = 10f, sourceId = "idol")
                    )
                }
                gsm.appendLog("Idol cast: Pestilent Orb (Slow + Poison)!")
            }
        }
        gsm.enemyManager.purgeDeadEnemies()

        syncStateFromGameManager(
            gsm = gsm,
            battle = battle.copy(frenzySlotIndex = frenzySlot),
            cooldown = idol.cooldownSec,
            frenzyTimer = frenzyTimer,
            curseTimer = curseTimer,
            plagueTimer = plagueTimer,
            bloodTimer = bloodTimer
        )
    }

    fun togglePause() {
        val battle = _uiState.value.battle ?: return
        val gsm = gameStateManager ?: return
        val nextPaused = !battle.isPaused
        if (nextPaused) gsm.pauseBattle() else gsm.resumeBattle()
        _uiState.update {
            it.copy(
                battle = battle.copy(
                    isPaused = nextPaused,
                    battlePhase = gsm.phase,
                    combatLog = gsm.snapshotLog()
                )
            )
        }
    }

    fun cycleSpeed() {
        val battle = _uiState.value.battle ?: return
        val next = when (battle.speedMultiplier) {
            1 -> 2
            2 -> 3
            else -> 1
        }
        _uiState.update { it.copy(battle = battle.copy(speedMultiplier = next)) }
    }

    fun toggleDeckSheet(show: Boolean) {
        val battle = _uiState.value.battle ?: return
        _uiState.update { it.copy(battle = battle.copy(showDeckSheet = show)) }
    }

    fun inspectCard(card: CardInstance?) {
        val battle = _uiState.value.battle ?: return
        _uiState.update { it.copy(battle = battle.copy(inspectCard = card)) }
    }

    // --- Wave-End Reward Selection Actions (ClearRewardButton flow) ---

    fun selectWaveRewardCard(def: CardDefinition) {
        val state = _uiState.value
        val battle = state.battle ?: return
        val gsm = gameStateManager ?: return
        var createdInstance: CardInstance? = null
        val ok = gsm.selectRewardCard(def.id, state.relics) { chosen ->
            val inst = createInstance(chosen)
            createdInstance = inst
            inst
        }
        if (!ok) return

        val updatedDeck = createdInstance?.let { state.deck + it } ?: state.deck
        _uiState.update { it.copy(deck = updatedDeck) }
        syncStateFromGameManager(gsm, battle)
    }

    fun rerollWaveReward() {
        val battle = _uiState.value.battle ?: return
        val gsm = gameStateManager ?: return
        val updatedSession = gsm.rerollRewardChoices() ?: return
        _uiState.update {
            it.copy(
                souls = gsm.soulManager.currentSouls,
                battle = battle.copy(
                    rewardSession = updatedSession,
                    combatLog = gsm.snapshotLog()
                )
            )
        }
    }

    fun skipWaveReward() {
        val state = _uiState.value
        val battle = state.battle ?: return
        val gsm = gameStateManager ?: return
        if (!gsm.skipRewardSelection(state.relics)) return
        syncStateFromGameManager(gsm, battle)
    }

    // --- Mid-Wave Covenant Draft Actions ---

    fun chooseCovenantCard(def: CardDefinition) {
        val state = _uiState.value
        val battle = state.battle ?: return
        val gsm = gameStateManager ?: return
        val newInstance = createInstance(def).copy(covenantBlessed = true)

        val emptySlot = gsm.boardManager.snapshotSlots().firstOrNull { it.card == null }
        if (emptySlot != null) {
            gsm.boardManager.deployCardDirect(newInstance, emptySlot.row, emptySlot.col)
            val devourRes = gsm.boardManager.recalculate(state.relics)
            gsm.soulManager.addSouls(devourRes.soulsGained)
        } else {
            gsm.boardManager.addToReserve(newInstance)
        }
        gsm.appendLog("Covenant bestowed upon ${def.name}!")

        _uiState.update {
            it.copy(
                souls = gsm.soulManager.currentSouls,
                deck = it.deck + newInstance,
                battle = battle.copy(
                    board = gsm.boardManager.snapshotSlots(),
                    hand = gsm.boardManager.snapshotReserve(),
                    covenantOffer = null,
                    combatLog = gsm.snapshotLog()
                )
            )
        }
    }

    fun rerollCovenantOffer() {
        val state = _uiState.value
        val battle = state.battle ?: return
        if (state.rerolls <= 0) return
        _uiState.update {
            it.copy(
                rerolls = it.rerolls - 1,
                battle = battle.copy(covenantOffer = rollCovenantChoices())
            )
        }
    }

    fun skipCovenantOffer() {
        val battle = _uiState.value.battle ?: return
        val gsm = gameStateManager
        gsm?.soulManager?.addSouls(15)
        _uiState.update {
            it.copy(
                souls = gsm?.soulManager?.currentSouls ?: (it.souls + 15),
                battle = battle.copy(covenantOffer = null)
            )
        }
    }

    // --- Loot Modal Actions ---

    fun claimLootSouls() {
        val battle = _uiState.value.battle ?: return
        val loot = battle.lootReward ?: return
        if (loot.soulsClaimed) return
        _uiState.update {
            it.copy(
                souls = it.souls + loot.souls,
                battle = battle.copy(lootReward = loot.copy(soulsClaimed = true))
            )
        }
    }

    fun claimLootRerolls() {
        val battle = _uiState.value.battle ?: return
        val loot = battle.lootReward ?: return
        if (loot.rerollsClaimed) return
        _uiState.update {
            it.copy(
                rerolls = it.rerolls + loot.rerolls,
                battle = battle.copy(lootReward = loot.copy(rerollsClaimed = true))
            )
        }
    }

    fun claimLootRelic() {
        val battle = _uiState.value.battle ?: return
        val loot = battle.lootReward ?: return
        val relic = loot.bonusRelic ?: return
        if (loot.relicClaimed) return
        _uiState.update {
            it.copy(
                relics = (it.relics + relic).distinctBy { r -> r.id },
                battle = battle.copy(lootReward = loot.copy(relicClaimed = true))
            )
        }
    }

    fun finishBattleToMap() {
        val battle = _uiState.value.battle ?: return
        val loot = battle.lootReward
        // Auto-claim any unclaimed loot so player never loses rewards accidentally
        var bonusSouls = 0
        var bonusRerolls = 0
        var bonusRelic = _uiState.value.relics
        if (loot != null) {
            if (!loot.soulsClaimed) bonusSouls += loot.souls
            if (!loot.rerollsClaimed) bonusRerolls += loot.rerolls
            if (!loot.relicClaimed && loot.bonusRelic != null) {
                bonusRelic = (bonusRelic + loot.bonusRelic).distinctBy { it.id }
            }
        }
        stopCombatLoop()
        markNodeCompleted(battle.nodeId)
        _uiState.update {
            it.copy(
                phase = RunPhase.MAP,
                souls = it.souls + bonusSouls,
                rerolls = it.rerolls + bonusRerolls,
                relics = bonusRelic,
                battle = null
            )
        }
    }

    // --- Settings Actions ---

    fun setSoundHaptics(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundHaptics(enabled) }
    }

    fun setDefaultSpeed(speed: Int) {
        viewModelScope.launch { prefsRepo.setDefaultSpeed(speed) }
    }

    fun setShowDamageNumbers(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowDamageNumbers(show) }
    }

    fun resetProgress() {
        viewModelScope.launch { prefsRepo.resetCollectionAndStats() }
    }

    override fun onCleared() {
        super.onCleared()
        stopCombatLoop()
    }
}
