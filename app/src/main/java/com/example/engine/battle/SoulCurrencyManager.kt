package com.example.engine.battle

class SoulCurrencyManager(
    initialSouls: Int = 0,
    initialEnemyMoney: Int = 0
) {
    var currentSouls: Int = initialSouls.coerceAtLeast(0)
        private set

    // Kept strictly separate from Souls until original-game relationship is verified
    var currentEnemyMoney: Int = initialEnemyMoney.coerceAtLeast(0)
        private set

    var totalSoulsEarned: Int = 0
        private set

    fun addSouls(amount: Int) {
        if (amount <= 0) return
        currentSouls += amount
        totalSoulsEarned += amount
    }

    fun addEnemyMoney(amount: Int) {
        if (amount <= 0) return
        currentEnemyMoney += amount
    }

    fun canAfford(cost: Int): Boolean {
        return cost >= 0 && currentSouls >= cost
    }

    fun spendSouls(cost: Int): Boolean {
        if (!canAfford(cost)) return false
        currentSouls = (currentSouls - cost).coerceAtLeast(0)
        return true
    }

    fun reset(souls: Int = 0, enemyMoney: Int = 0) {
        currentSouls = souls.coerceAtLeast(0)
        currentEnemyMoney = enemyMoney.coerceAtLeast(0)
        totalSoulsEarned = 0
    }
}
