package com.example.model

enum class BattlePhaseState {
    PREPARING,
    WAVE_RUNNING,
    WAVE_PAUSED,
    REWARD_SELECTION,
    GAME_OVER,
    VICTORY
}

enum class StatusEffectType {
    BURN,
    POISON,
    STUN,
    SLOW,
    HEAL,
    DEATH_SPLASH
}

data class StatusEffectInstance(
    val type: StatusEffectType,
    val remainingSec: Float,
    val magnitude: Float,
    val sourceId: String = ""
)

data class WaveTable(
    val id: Int,
    val waveIdx: Int,
    val isBossWave: Boolean,
    val isEliteWave: Boolean,
    val waveId: String,
    val enemyName: String,
    val baseHp: Int,
    val incHpValue: Int,
    val baseSpeed: Float,
    val incSpeedValue: Float,
    val baseExp: Int,
    val spawnCount: Int,
    val waveTime: Float,
    val delayTime: Float,
    val baseDefense: Int = 0,
    val enemyMoneyReward: Int = 10,
    val soulDropMultiplier: Float = 1.0f,
    val isSandbagBoss: Boolean = false
)

enum class EnemyEscapeBehavior {
    LOOP_PERIMETER,
    BREACH_AND_DESPAWN
}

data class WaveCompletionConfig(
    val completeWhenAllEnemiesDefeated: Boolean = true,
    val completeWhenTimerExpires: Boolean = true,
    val escapeBehavior: EnemyEscapeBehavior = EnemyEscapeBehavior.LOOP_PERIMETER,
    val freezeDisplayTimeOnWaveEndSec: Float? = null
)

data class BoardConfig(
    val rows: Int = 4,
    val cols: Int = 4,
    val reserveMaxSize: Int = 6
) {
    val maxOccupiedCells: Int get() = rows * cols
}

data class RewardSelectCardInfo(
    val tier: Int,
    val subBossIdx: Int,
    val level: Int
)

data class BattleRewardTable(
    val id: Int,
    val cardRarity: CardRarity,
    val cardChoiceCount: Int = 3,
    val soul: Int = 25,
    val itemRewardCount: Int = 0,
    val relicRarity: CardRarity = CardRarity.COMMON,
    val relicChoiceCount: Int = 0,
    val cardRemovalCount: Int = 0,
    val rerollCount: Int = 1,
    val upgradeCount: Int = 0
)

enum class ClearRewardType {
    WAVE_CLEAR,
    ELITE_CLEAR,
    BOSS_CLEAR
}

data class RewardSessionState(
    val rewardType: ClearRewardType,
    val rewardTable: BattleRewardTable,
    val cardInfo: RewardSelectCardInfo,
    val choices: List<CardDefinition>,
    val rerollsRemaining: Int,
    val rerollCostSouls: Int = 20,
    val amount: Int = 1,
    val selectionCompleted: Boolean = false
)

data class CombatLogEntry(
    val id: Long,
    val waveIdx: Int,
    val waveElapsedSec: Float,
    val message: String
)

data class PathPoint(
    val row: Float,
    val col: Float
)
