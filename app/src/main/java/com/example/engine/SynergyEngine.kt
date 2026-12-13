package com.example.engine

import com.example.data.CardCatalog
import com.example.model.BattleEnemy
import com.example.model.BoardSlot
import com.example.model.CardArchetype
import com.example.model.CardInstance
import com.example.model.CardKind
import com.example.model.EffectiveUnitStats
import com.example.model.EnemyArchetype
import com.example.model.MapNode
import com.example.model.MapNodeType
import com.example.model.Relic
import kotlin.math.abs
import kotlin.random.Random

object SynergyEngine {

    const val GRID_SIZE = 4
    const val PERIMETER_LENGTH = 17.92f

    /**
     * Maps continuous pathProgress (0f..17.92f) to (rowF, colF) along the
     * border walkway strictly OUTSIDE the 4x4 grid (-0.24f..4.24f).
     */
    fun enemyGridPosition(pathProgress: Float): Pair<Float, Float> {
        val wrapped = ((pathProgress % PERIMETER_LENGTH) + PERIMETER_LENGTH) % PERIMETER_LENGTH
        val minC = -0.24f
        val maxC = 4.24f
        val sideLen = PERIMETER_LENGTH / 4f
        return when {
            wrapped < sideLen -> {
                val frac = wrapped / sideLen
                minC to (minC + (maxC - minC) * frac)
            }
            wrapped < sideLen * 2f -> {
                val frac = (wrapped - sideLen) / sideLen
                (minC + (maxC - minC) * frac) to maxC
            }
            wrapped < sideLen * 3f -> {
                val frac = (wrapped - sideLen * 2f) / sideLen
                maxC to (maxC - (maxC - minC) * frac)
            }
            else -> {
                val frac = (wrapped - sideLen * 3f) / sideLen
                (maxC - (maxC - minC) * frac) to minC
            }
        }
    }

    fun isEnemyFacingLeft(pathProgress: Float): Boolean {
        val wrapped = ((pathProgress % PERIMETER_LENGTH) + PERIMETER_LENGTH) % PERIMETER_LENGTH
        val sideLen = PERIMETER_LENGTH / 4f
        return wrapped in (sideLen * 1.95f)..(sideLen * 3.5f)
    }

    fun spawnWaveEnemies(
        wave: Int,
        totalWaveHp: Int,
        isElite: Boolean,
        isBoss: Boolean,
        nextIdStart: Long
    ): Pair<List<BattleEnemy>, Long> {
        val count = when {
            isBoss && wave == 8 -> 4
            isElite -> 4
            else -> (3 + (wave - 1) / 2).coerceAtMost(5)
        }
        var nextId = nextIdStart
        val baseHpEach = (totalWaveHp / count).coerceAtLeast(10)
        var remainder = totalWaveHp - (baseHpEach * count)
        val enemies = (0 until count).map { idx ->
            val hp = baseHpEach + if (remainder > 0) {
                remainder -= 1
                1
            } else 0
            val archetype = when {
                isBoss && idx == 0 -> EnemyArchetype.ASH_BOSS
                isElite && idx == 0 -> EnemyArchetype.SERAPH_ACOLYTE
                idx % 2 == 0 -> EnemyArchetype.BONE_STALKER
                else -> EnemyArchetype.ZEALOT
            }
            val speed = when (archetype) {
                EnemyArchetype.ZEALOT -> 1.45f
                EnemyArchetype.BONE_STALKER -> 1.15f
                EnemyArchetype.SERAPH_ACOLYTE -> 1.25f
                EnemyArchetype.ASH_BOSS -> 0.95f
            }
            BattleEnemy(
                id = nextId++,
                archetype = archetype,
                hp = hp,
                maxHp = hp,
                pathProgress = (0.3f + idx * 1.4f) % PERIMETER_LENGTH,
                speedTilesPerSec = speed
            )
        }
        return enemies to nextId
    }

    fun createEmptyBoard(): List<BoardSlot> {
        val slots = mutableListOf<BoardSlot>()
        for (r in 0 until GRID_SIZE) {
            for (c in 0 until GRID_SIZE) {
                slots.add(BoardSlot(row = r, col = c))
            }
        }
        return slots
    }

    fun orthogonalNeighbors(index: Int): List<Int> {
        val row = index / GRID_SIZE
        val col = index % GRID_SIZE
        val result = mutableListOf<Int>()
        if (row > 0) result.add((row - 1) * GRID_SIZE + col)
        if (row < GRID_SIZE - 1) result.add((row + 1) * GRID_SIZE + col)
        if (col > 0) result.add(row * GRID_SIZE + (col - 1))
        if (col < GRID_SIZE - 1) result.add(row * GRID_SIZE + (col + 1))
        return result
    }

    /**
     * Resolves Devour triggers on placement/swap:
     * When a Demon or Glutton Imp is orthogonally adjacent to Meat, it devours the Meat!
     */
    data class DevourResolution(
        val updatedBoard: List<BoardSlot>,
        val soulsGained: Int,
        val devourEvents: List<Pair<Int, String>>
    )

    fun resolveDevours(
        board: List<BoardSlot>,
        relics: List<Relic>
    ): DevourResolution {
        val mutable = board.toMutableList()
        val hasCleaver = relics.any { it.id == "butcher_cleaver" }
        var soulsGained = 0
        val events = mutableListOf<Pair<Int, String>>()

        for (i in mutable.indices) {
            val eater = mutable[i].card ?: continue
            if (eater.definition.id != CardCatalog.demon.id &&
                eater.definition.id != CardCatalog.gluttonImp.id
            ) continue

            val neighbors = orthogonalNeighbors(i)
            for (nIdx in neighbors) {
                val neighborCard = mutable[nIdx].card ?: continue
                if (neighborCard.definition.id == CardCatalog.meat.id) {
                    val atkGain = when (eater.definition.id) {
                        CardCatalog.demon.id -> 8
                        CardCatalog.gluttonImp.id -> 5
                        else -> 4
                    } + if (hasCleaver) 4 else 0

                    val extraSouls = when (eater.definition.id) {
                        CardCatalog.gluttonImp.id -> 25
                        else -> 0
                    } + if (hasCleaver) 15 else 0

                    val upgradedEater = eater.copy(bonusAtk = eater.bonusAtk + atkGain)
                    mutable[i] = mutable[i].copy(card = upgradedEater)
                    mutable[nIdx] = mutable[nIdx].copy(
                        card = null,
                        effectiveAtk = 0,
                        effectiveAttacksPerSec = 0f,
                        attackCharge = 0f,
                        buffNotes = emptyList()
                    )
                    soulsGained += extraSouls
                    events.add(i to "+$atkGain ATK (Devour)")
                    if (extraSouls > 0) {
                        events.add(nIdx to "+$extraSouls Souls")
                    }
                    break
                }
            }
        }
        return DevourResolution(mutable, soulsGained, events)
    }

    /**
     * Recomputes all adjacency buffs, relic bonuses, and temporary Idol buffs across the 4x4 grid.
     */
    fun recalculateBoardStats(
        board: List<BoardSlot>,
        relics: List<Relic>,
        frenzySlotIndex: Int? = null,
        frenzyActive: Boolean = false,
        bloodBonusActive: Boolean = false
    ): List<BoardSlot> {
        val hasCharredFang = relics.any { it.id == "charred_fang" }

        // First pass: base ATK + relic bonuses so Flaterrer knows who has highest ATK
        val baseAtks = board.map { slot ->
            val card = slot.card ?: return@map 0
            if (card.definition.kind == CardKind.RESOURCE) return@map 0
            var atk = card.displayAtk
            if (hasCharredFang &&
                (card.definition.archetype == CardArchetype.BEAST ||
                    card.definition.archetype == CardArchetype.FIEND)
            ) {
                atk += 3
            }
            if (bloodBonusActive && card.definition.baseAtk > 0) {
                atk += 3
            }
            atk
        }

        // Determine Flaterrer targets: each Flaterrer buffs its highest-ATK adjacent unit
        val flaterrerBoostedIndices = mutableMapOf<Int, Int>() // targetIndex -> count
        for (i in board.indices) {
            val card = board[i].card ?: continue
            if (card.definition.id == CardCatalog.flaterrer.id) {
                val bestNeighbor = orthogonalNeighbors(i)
                    .filter { board[it].card != null && board[it].card?.definition?.kind == CardKind.UNIT }
                    .maxByOrNull { baseAtks[it] }
                if (bestNeighbor != null) {
                    flaterrerBoostedIndices[bestNeighbor] =
                        (flaterrerBoostedIndices[bestNeighbor] ?: 0) + 1
                }
            }
        }

        // Second pass: compute all adjacency buffs for every slot
        return board.mapIndexed { idx, slot ->
            val card = slot.card
            if (card == null) {
                slot.copy(
                    effectiveAtk = 0,
                    effectiveAttacksPerSec = 0f,
                    buffNotes = emptyList(),
                    attackCharge = 0f
                )
            } else {
                val stats = computeUnitStats(
                    index = idx,
                    card = card,
                    board = board,
                    baseAtk = baseAtks[idx],
                    flaterrerStacks = flaterrerBoostedIndices[idx] ?: 0,
                    frenzyBoost = frenzyActive && frenzySlotIndex == idx
                )
                slot.copy(
                    effectiveAtk = stats.atk,
                    effectiveAttacksPerSec = stats.attacksPerSec,
                    effectiveRangeTiles = stats.rangeTiles,
                    buffNotes = stats.buffNotes
                )
            }
        }
    }

    private fun computeUnitStats(
        index: Int,
        card: CardInstance,
        board: List<BoardSlot>,
        baseAtk: Int,
        flaterrerStacks: Int,
        frenzyBoost: Boolean
    ): EffectiveUnitStats {
        if (card.definition.kind == CardKind.RESOURCE) {
            return EffectiveUnitStats(atk = 0, attacksPerSec = 0f, buffNotes = emptyList())
        }

        var atk = baseAtk
        var spdBonusPct = card.bonusSpdPct + if (card.covenantBlessed) 15 else 0
        val notes = mutableListOf<String>()

        if (flaterrerStacks > 0) {
            val boost = 40 * flaterrerStacks
            spdBonusPct += boost
            notes.add("Flaterrer +$boost% SPD")
        }

        if (frenzyBoost) {
            spdBonusPct += 50
            notes.add("Frenzied Bite +50% SPD")
        }

        val neighbors = orthogonalNeighbors(index).mapNotNull { board[it].card }

        for (neighbor in neighbors) {
            when (neighbor.definition.id) {
                CardCatalog.hellhound.id -> {
                    if (card.definition.kind == CardKind.UNIT) {
                        atk += 5
                        notes.add("Hellhound +5 ATK")
                    }
                }
                CardCatalog.bloodAltar.id -> {
                    if (card.definition.kind == CardKind.UNIT) {
                        atk += 6
                        notes.add("Blood Altar +6 ATK")
                    }
                }
                CardCatalog.soulLantern.id -> {
                    if (card.definition.kind == CardKind.UNIT) {
                        spdBonusPct += 10
                        notes.add("Lantern +10% SPD")
                    }
                }
                CardCatalog.hellbat.id -> {
                    if (card.definition.id == CardCatalog.hellbat.id) {
                        spdBonusPct += 35
                        notes.add("Bat Swarm +35% SPD")
                    }
                }
                CardCatalog.boneArcher.id -> {
                    if (card.definition.archetype == CardArchetype.UNDEAD) {
                        spdBonusPct += 25
                        notes.add("Archer +25% SPD")
                    }
                }
            }
        }

        // Self-scaling adjacency effects
        when (card.definition.id) {
            CardCatalog.skull.id -> {
                val undeadOrStructure = neighbors.count {
                    it.definition.archetype == CardArchetype.UNDEAD ||
                        it.definition.kind == CardKind.STRUCTURE
                }
                if (undeadOrStructure > 0) {
                    val bonus = undeadOrStructure * 3
                    atk += bonus
                    notes.add("Bone Pact +$bonus ATK")
                }
            }
            CardCatalog.plagueCrowUnit.id -> {
                val beasts = neighbors.count { it.definition.archetype == CardArchetype.BEAST }
                if (beasts > 0) {
                    val bonus = beasts * 2
                    atk += bonus
                    notes.add("Flock +$bonus ATK")
                }
            }
            CardCatalog.abyssalKnight.id -> {
                val allies = neighbors.count {
                    it.definition.archetype == CardArchetype.FIEND ||
                        it.definition.archetype == CardArchetype.UNDEAD
                }
                if (allies > 0) {
                    val bonus = allies * 5
                    atk += bonus
                    notes.add("Vanguard +$bonus ATK")
                }
            }
            CardCatalog.boneArcher.id -> {
                val row = index / GRID_SIZE
                if (row >= 2) {
                    atk += 4
                    notes.add("Backline +4 ATK")
                }
            }
        }

        val finalSpd = if (card.definition.baseAttacksPerSec <= 0f) {
            0f
        } else {
            (card.definition.baseAttacksPerSec * (1f + spdBonusPct / 100f)).coerceIn(0.25f, 4.5f)
        }

        val rangeTiles = when (card.definition.id) {
            CardCatalog.boneArcher.id -> 4.5f
            CardCatalog.hellbat.id, CardCatalog.plagueCrowUnit.id -> 3.8f
            else -> card.attackRangeTiles
        }

        return EffectiveUnitStats(
            atk = atk,
            attacksPerSec = finalSpd,
            rangeTiles = rangeTiles,
            buffNotes = notes
        )
    }

    /**
     * Generates a 7-row branching roguelite map road matching the reference screenshot.
     * Row 0: Starting Battle (1 node, available)
     * Rows 1..5: Branching choices (Battle, Event, Elite, Treasure, Shop, Card Upgrade)
     * Row 6: Boss (1 node at top)
     */
    fun generateRunMap(seed: Long = System.currentTimeMillis()): List<MapNode> {
        val rng = Random(seed)
        val rows = listOf(
            listOf(MapNodeType.BATTLE),
            listOf(MapNodeType.BATTLE, MapNodeType.EVENT, MapNodeType.BATTLE),
            listOf(MapNodeType.UPGRADE, MapNodeType.BATTLE, MapNodeType.SHOP),
            listOf(MapNodeType.EVENT, MapNodeType.ELITE, MapNodeType.TREASURE),
            listOf(MapNodeType.BATTLE, MapNodeType.UPGRADE, MapNodeType.EVENT),
            listOf(MapNodeType.SHOP, MapNodeType.ELITE),
            listOf(MapNodeType.BOSS)
        )

        // Slightly randomize middle row types while guaranteeing good variety
        val rowNodes = mutableListOf<List<MapNode>>()
        for (r in rows.indices) {
            val cols = rows[r]
            val shuffledCols = if (r in listOf(1, 2, 3, 4)) cols.shuffled(rng) else cols
            val nodes = shuffledCols.mapIndexed { c, type ->
                MapNode(
                    id = "r${r}_c${c}",
                    row = r,
                    col = c,
                    type = type,
                    nextIds = emptyList(),
                    completed = false,
                    available = (r == 0)
                )
            }
            rowNodes.add(nodes)
        }

        // Wire forward connections cleanly so every node reaches the Boss without crossing awkwardly
        val connected = mutableListOf<MapNode>()
        for (r in rowNodes.indices) {
            val currentRow = rowNodes[r]
            val nextRow = rowNodes.getOrNull(r + 1)
            for (c in currentRow.indices) {
                val node = currentRow[c]
                val nextIds = if (nextRow == null) {
                    emptyList()
                } else if (currentRow.size == 1) {
                    nextRow.map { it.id }
                } else if (nextRow.size == 1) {
                    listOf(nextRow[0].id)
                } else {
                    nextRow.filterIndexed { nc, _ ->
                        val ratioCurr = c.toFloat() / (currentRow.size - 1).coerceAtLeast(1)
                        val ratioNext = nc.toFloat() / (nextRow.size - 1).coerceAtLeast(1)
                        abs(ratioCurr - ratioNext) <= 0.6f
                    }.map { it.id }.ifEmpty { listOf(nextRow[c.coerceAtMost(nextRow.lastIndex)].id) }
                }
                connected.add(node.copy(nextIds = nextIds))
            }
        }
        return connected
    }
}
