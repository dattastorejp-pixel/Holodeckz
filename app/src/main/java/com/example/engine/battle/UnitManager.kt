package com.example.engine.battle

import com.example.model.BattleEnemy
import com.example.model.BoardSlot
import com.example.model.CardInstance
import com.example.model.CardKind
import com.example.model.PathPoint
import com.example.model.StatusEffectInstance
import com.example.model.StatusEffectType
import kotlin.math.hypot

class UnitManager {

    /**
     * Finds the closest living enemy within the unit's attackRangeTiles.
     */
    fun findTargetInRange(
        slot: BoardSlot,
        enemies: List<BattleEnemy>,
        enemyPositionProvider: (BattleEnemy) -> PathPoint
    ): BattleEnemy? {
        val card = slot.card ?: return null
        if (card.definition.kind == CardKind.RESOURCE || slot.effectiveAtk <= 0) return null
        val unitRow = slot.row + 0.5f
        val unitCol = slot.col + 0.5f
        val range = slot.effectiveRangeTiles.coerceAtLeast(1f)

        return enemies
            .asSequence()
            .filter { it.hp > 0 }
            .map { enemy ->
                val pos = enemyPositionProvider(enemy)
                val dist = hypot(pos.row - unitRow, pos.col - unitCol)
                enemy to dist
            }
            .filter { (_, dist) -> dist <= range }
            .minByOrNull { (_, dist) -> dist }
            ?.first
    }

    fun isUnitStunned(slot: BoardSlot): Boolean {
        return slot.statusEffects.any { it.type == StatusEffectType.STUN && it.remainingSec > 0f }
    }

    fun applyDamageToUnit(slot: BoardSlot, damage: Int): BoardSlot {
        val card = slot.card ?: return slot
        val newHp = (card.unitHp - damage.coerceAtLeast(0)).coerceAtLeast(0)
        return if (newHp == 0) {
            slot.copy(
                card = null,
                effectiveAtk = 0,
                effectiveAttacksPerSec = 0f,
                attackCharge = 0f,
                statusEffects = emptyList()
            )
        } else {
            slot.copy(card = card.copy(unitHp = newHp))
        }
    }

    fun healUnit(slot: BoardSlot, healAmount: Int): BoardSlot {
        val card = slot.card ?: return slot
        val newHp = (card.unitHp + healAmount.coerceAtLeast(0)).coerceAtMost(card.unitMaxHp)
        return slot.copy(card = card.copy(unitHp = newHp))
    }

    fun upgradeUnit(card: CardInstance, atkDelta: Int = 5, spdPctDelta: Int = 15): CardInstance {
        return card.copy(
            bonusAtk = card.bonusAtk + atkDelta,
            bonusSpdPct = card.bonusSpdPct + spdPctDelta,
            unitMaxHp = card.unitMaxHp + 15,
            unitHp = card.unitHp + 15,
            level = card.level + 1
        )
    }

    fun fuseDuplicateUnits(primary: CardInstance, sacrifice: CardInstance): CardInstance? {
        if (primary.definition.id != sacrifice.definition.id) return null
        return primary.copy(
            bonusAtk = primary.bonusAtk + sacrifice.definition.baseAtk.coerceAtLeast(4),
            bonusSpdPct = primary.bonusSpdPct + 25,
            unitMaxHp = primary.unitMaxHp + 25,
            unitHp = primary.unitHp + 25,
            level = primary.level + 1
        )
    }

    fun addStatusToUnit(slot: BoardSlot, effect: StatusEffectInstance): BoardSlot {
        val filtered = slot.statusEffects.filterNot { it.type == effect.type }
        return slot.copy(statusEffects = filtered + effect)
    }
}
