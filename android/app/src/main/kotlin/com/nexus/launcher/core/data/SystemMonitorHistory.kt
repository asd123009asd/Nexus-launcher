package com.nexus.launcher.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bounded in-memory historical RAM sampler.
 * Avoids disk writes and stores at most [maxSamples] recent points.
 */
class SystemMonitorHistory(private val maxSamples: Int = 24) {
    private val buffer = ArrayDeque<MemorySample>(maxSamples)
    private val _samples = MutableStateFlow<List<MemorySample>>(emptyList())
    val samples: StateFlow<List<MemorySample>> = _samples.asStateFlow()

    @Synchronized
    fun record(status: DeviceStatus, timestampMillis: Long = System.currentTimeMillis()) {
        val total = status.totalRamMb ?: return
        val avail = status.availableRamMb ?: return
        if (total <= 0L) return
        val used = (total - avail).coerceIn(0L, total)
        val pct = (used.toFloat() / total.toFloat() * 100f).coerceIn(0f, 100f)

        if (buffer.size >= maxSamples) buffer.removeFirst()
        buffer.addLast(
            MemorySample(
                timestampMillis = timestampMillis,
                usedPercent = pct,
                usedMb = used,
                totalMb = total
            )
        )
        _samples.value = buffer.toList()
    }

    @Synchronized
    fun clear() {
        buffer.clear()
        _samples.value = emptyList()
    }
}
