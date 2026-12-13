package com.example.engine.battle

import com.example.data.CardCatalog
import com.example.model.BattleRewardTable
import com.example.model.CardDefinition
import com.example.model.ClearRewardType
import com.example.model.RewardSelectCardInfo
import com.example.model.RewardSessionState
import kotlin.random.Random

class RewardManager(
    private val cardPool: List<CardDefinition> = CardCatalog.allCards,
    private val prototypeRerollCostSouls: Int = 20
) {
    private var currentSession: RewardSessionState? = null
    private var seedCounter = 1L

    fun activeSession(): RewardSessionState? = currentSession

    /**
     * ClearRewardButton.Setup(rewardType, data, rerollCountOverride)
     */
    fun setup(
        rewardType: ClearRewardType,
        data: BattleRewardTable,
        rerollCountOverride: Int? = null,
        cardInfo: RewardSelectCardInfo = RewardSelectCardInfo(tier = data.id, subBossIdx = 0, level = 1)
    ): RewardSessionState? {
        // Prevent duplicate reward sessions while one is active
        if (currentSession != null) return null

        val choices = generateChoices(count = data.cardChoiceCount)
        val rerolls = rerollCountOverride ?: data.rerollCount
        val session = RewardSessionState(
            rewardType = rewardType,
            rewardTable = data,
            cardInfo = cardInfo,
            choices = choices,
            rerollsRemaining = rerolls.coerceAtLeast(0),
            rerollCostSouls = prototypeRerollCostSouls,
            amount = 1,
            selectionCompleted = false
        )
        currentSession = session
        return session
    }

    /**
     * ClearRewardButton.StackAmount(extra)
     */
    fun stackAmount(extra: Int) {
        val s = currentSession ?: return
        currentSession = s.copy(amount = (s.amount + extra).coerceAtLeast(1))
    }

    fun generateChoices(count: Int = 3): List<CardDefinition> {
        val rng = Random(System.nanoTime() + seedCounter++)
        return cardPool.shuffled(rng).take(count.coerceAtLeast(1))
    }

    /**
     * ClearRewardButton.GiveReward() - selects a card once and marks selection completed.
     * Prevents multiple selections from a single reward session.
     */
    fun giveReward(
        cardId: String,
        soulManager: SoulCurrencyManager,
        onApplyCard: (CardDefinition) -> Unit
    ): Boolean {
        val session = currentSession ?: return false
        if (session.selectionCompleted) return false
        val chosen = session.choices.firstOrNull { it.id == cardId } ?: return false

        repeat(session.amount) {
            onApplyCard(chosen)
        }
        soulManager.addSouls(session.rewardTable.soul)
        currentSession = session.copy(selectionCompleted = true)
        return true
    }

    /**
     * Rerolls the 3 choices using either free session rerolls or Souls (default prototype price: 20 Souls).
     */
    fun reroll(soulManager: SoulCurrencyManager): RewardSessionState? {
        val session = currentSession ?: return null
        if (session.selectionCompleted) return null

        val updated = when {
            session.rerollsRemaining > 0 -> {
                session.copy(
                    choices = generateChoices(session.rewardTable.cardChoiceCount),
                    rerollsRemaining = session.rerollsRemaining - 1
                )
            }
            soulManager.spendSouls(session.rerollCostSouls) -> {
                session.copy(
                    choices = generateChoices(session.rewardTable.cardChoiceCount)
                )
            }
            else -> return null
        }
        currentSession = updated
        return updated
    }

    /**
     * Skips card selection (still grants wave completion base Soul bonus if configured).
     */
    fun skip(soulManager: SoulCurrencyManager, skipBonusSouls: Int = 15): Boolean {
        val session = currentSession ?: return false
        if (session.selectionCompleted) return false
        soulManager.addSouls(skipBonusSouls)
        currentSession = session.copy(selectionCompleted = true)
        return true
    }

    /**
     * ClearRewardButton.FinishSelection()
     */
    fun finishSelection() {
        currentSession = null
    }
}
