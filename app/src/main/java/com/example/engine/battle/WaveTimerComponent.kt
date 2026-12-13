package com.example.engine.battle

import com.example.model.WaveCompletionConfig
import com.example.model.WaveTable

class WaveTimerComponent {

    var remainingWaveTime: Float = 0f
        private set

    var currentWave: Int = 0
        private set

    var currentPassedTime: Float = 0f
        private set

    var isPause: Boolean = true
        private set

    var totalWaveDuration: Float = 0f
        private set

    private var activeWaveTable: WaveTable? = null
    private var completionEmitted: Boolean = false
    private var config: WaveCompletionConfig = WaveCompletionConfig()

    fun init(completionConfig: WaveCompletionConfig = WaveCompletionConfig()) {
        this.config = completionConfig
        remainingWaveTime = 0f
        currentWave = 0
        currentPassedTime = 0f
        totalWaveDuration = 0f
        isPause = true
        activeWaveTable = null
        completionEmitted = false
    }

    fun startComponent(waveTable: WaveTable) {
        activeWaveTable = waveTable
        currentWave = waveTable.waveIdx
        totalWaveDuration = waveTable.waveTime.coerceAtLeast(1f)
        remainingWaveTime = totalWaveDuration
        currentPassedTime = 0f
        isPause = false
        completionEmitted = false
    }

    fun stopComponent() {
        isPause = true
        activeWaveTable = null
        remainingWaveTime = 0f
        completionEmitted = false
    }

    fun pause() {
        isPause = true
    }

    fun resume() {
        if (activeWaveTable != null && !completionEmitted) {
            isPause = false
        }
    }

    /**
     * Advances elapsed wave time when unpaused.
     * Returns true ONLY ONCE when remainingWaveTime reaches 0 (duplicate-safe).
     */
    fun addToCurrentPassedTime(amount: Float): Boolean {
        if (isPause || amount <= 0f || activeWaveTable == null || completionEmitted) {
            return false
        }
        currentPassedTime += amount
        remainingWaveTime = (totalWaveDuration - currentPassedTime).coerceAtLeast(0f)
        if (remainingWaveTime <= 0f && config.completeWhenTimerExpires) {
            completionEmitted = true
            isPause = true
            return true
        }
        return false
    }

    fun markCompletedExternally(): Boolean {
        if (completionEmitted) return false
        completionEmitted = true
        isPause = true
        return true
    }

    fun hasCompleted(): Boolean = completionEmitted
}
