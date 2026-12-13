package com.example.engine.battle

import com.example.engine.SynergyEngine
import com.example.model.BoardConfig
import com.example.model.BoardSlot
import com.example.model.CardInstance
import com.example.model.Relic

class BoardManager(
    val config: BoardConfig = BoardConfig()
) {
    private val slots: MutableList<BoardSlot> = createInitialSlots()
    private val reserve: MutableList<CardInstance> = mutableListOf()

    private fun createInitialSlots(): MutableList<BoardSlot> {
        val list = mutableListOf<BoardSlot>()
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                list.add(BoardSlot(row = r, col = c))
            }
        }
        return list
    }

    fun snapshotSlots(): List<BoardSlot> = slots.toList()

    fun snapshotReserve(): List<CardInstance> = reserve.toList()

    fun occupiedCount(): Int = slots.count { it.card != null }

    fun indexOf(row: Int, col: Int): Int? {
        if (row !in 0 until config.rows || col !in 0 until config.cols) return null
        return row * config.cols + col
    }

    fun isTileOccupied(row: Int, col: Int): Boolean {
        val idx = indexOf(row, col) ?: return true
        return slots[idx].card != null
    }

    fun setupBoard(initialUnits: List<Pair<Int, CardInstance>>, reserveCards: List<CardInstance>) {
        slots.clear()
        slots.addAll(createInitialSlots())
        reserve.clear()

        for ((idx, card) in initialUnits) {
            if (idx in slots.indices && slots[idx].card == null && occupiedCount() < config.maxOccupiedCells) {
                slots[idx] = slots[idx].copy(card = card, attackCharge = 0f)
            }
        }
        reserve.addAll(reserveCards.take(config.reserveMaxSize))
    }

    fun addToReserve(card: CardInstance): Boolean {
        if (reserve.size >= config.reserveMaxSize) return false
        reserve.add(card)
        return true
    }

    /**
     * Deploys a unit from reserve to an unoccupied tile.
     * Returns false if tile is out of bounds, already occupied, or card not in reserve.
     */
    fun deployFromReserve(instanceId: String, row: Int, col: Int): Boolean {
        val idx = indexOf(row, col) ?: return false
        if (slots[idx].card != null) return false
        if (occupiedCount() >= config.maxOccupiedCells) return false
        val resIdx = reserve.indexOfFirst { it.instanceId == instanceId }
        if (resIdx < 0) return false

        val card = reserve.removeAt(resIdx)
        slots[idx] = slots[idx].copy(card = card, attackCharge = 0f)
        return true
    }

    fun deployCardDirect(card: CardInstance, row: Int, col: Int): Boolean {
        val idx = indexOf(row, col) ?: return false
        if (slots[idx].card != null) return false
        if (occupiedCount() >= config.maxOccupiedCells) return false
        slots[idx] = slots[idx].copy(card = card, attackCharge = 0f)
        return true
    }

    fun swapSlots(firstIndex: Int, secondIndex: Int): Boolean {
        if (firstIndex !in slots.indices || secondIndex !in slots.indices || firstIndex == secondIndex) {
            return false
        }
        val a = slots[firstIndex]
        val b = slots[secondIndex]
        slots[firstIndex] = a.copy(card = b.card, attackCharge = b.attackCharge, statusEffects = b.statusEffects)
        slots[secondIndex] = b.copy(card = a.card, attackCharge = a.attackCharge, statusEffects = a.statusEffects)
        return true
    }

    fun updateSlots(updated: List<BoardSlot>) {
        if (updated.size != slots.size) return
        for (i in slots.indices) {
            slots[i] = updated[i]
        }
    }

    fun recalculate(
        relics: List<Relic>,
        frenzySlotIndex: Int? = null,
        frenzyActive: Boolean = false,
        bloodBonusActive: Boolean = false
    ): SynergyEngine.DevourResolution {
        val devourRes = SynergyEngine.resolveDevours(slots, relics)
        val recalculated = SynergyEngine.recalculateBoardStats(
            board = devourRes.updatedBoard,
            relics = relics,
            frenzySlotIndex = frenzySlotIndex,
            frenzyActive = frenzyActive,
            bloodBonusActive = bloodBonusActive
        )
        updateSlots(recalculated)
        return devourRes.copy(updatedBoard = recalculated)
    }
}
