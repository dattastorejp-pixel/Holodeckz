package com.example.engine.battle

import com.example.model.WaveCompletionConfig
import com.example.model.WaveTable

class WaveManager(
    private val waves: List<WaveTable>,
    val timer: WaveTimerComponent = WaveTimerComponent(),
    val config: WaveCompletionConfig = WaveCompletionConfig()
) {
    var currentWaveArrayIdx: Int = 0
        private set

    val totalWaves: Int get() = waves.size

    fun currentWaveTable(): WaveTable? = waves.getOrNull(currentWaveArrayIdx)

    fun hasMoreWaves(): Boolean = currentWaveArrayIdx + 1 < waves.size

    fun initEncounter() {
        currentWaveArrayIdx = 0
        timer.init(config)
    }

    fun startCurrentWave(enemyManager: EnemyManager, hpReductionFlat: Int = 0, spawnAllImmediately: Boolean = false): WaveTable? {
        val wave = currentWaveTable() ?: return null
        timer.startComponent(wave)
        enemyManager.beginWaveSpawning(
            waveTable = wave,
            hpReductionFlat = hpReductionFlat,
            spawnAllImmediately = spawnAllImmediately
        )
        return wave
    }

    fun advanceToNextWave(): Boolean {
        if (!hasMoreWaves()) return false
        currentWaveArrayIdx += 1
        return true
    }

    /**
     * Checks whether the current wave has completed via timer expiry or enemy defeat.
     * Prevents duplicate wave completion events via WaveTimerComponent.
     */
    fun checkWaveCompletion(
        dt: Float,
        enemyManager: EnemyManager
    ): Boolean {
        if (timer.hasCompleted()) return false

        val timerExpired = timer.addToCurrentPassedTime(dt)
        if (timerExpired) {
            return true
        }

        if (config.completeWhenAllEnemiesDefeated && !enemyManager.hasPendingOrLivingEnemies()) {
            return timer.markCompletedExternally()
        }
        return false
    }
}
