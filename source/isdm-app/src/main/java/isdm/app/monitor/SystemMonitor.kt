package isdm.app.monitor

import java.lang.management.ManagementFactory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import com.sun.management.OperatingSystemMXBean as SunOsBean

/**
 * System statistics for the System Monitor window, from JDK APIs only
 * ([ProcessHandle] and the HotSpot [OperatingSystemMXBean]), so it works
 * unchanged on Windows, macOS and Linux with no new dependencies.
 *
 * Per-process memory is deliberately absent: no JDK API reports it. The
 * Processes tab shows CPU instead; the Memory tab covers system totals.
 */

/** One row of the Processes tab. [cpuPercent] is NaN until a second sample exists. */
data class ProcessEntry(
    val pid: Long,
    val name: String,
    val command: String?,
    val user: String?,
    val cpuMillis: Long,
    val startedMillis: Long?,
    val cpuPercent: Double = Double.NaN,
)

data class MemorySnapshot(
    val totalBytes: Long,
    val freeBytes: Long,
    val swapTotalBytes: Long,
    val swapFreeBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0)
    val usedFraction: Double get() = if (totalBytes > 0) usedBytes.toDouble() / totalBytes else Double.NaN
}

data class CpuSnapshot(val systemLoad: Double, val cpuCount: Int)

object SystemMonitor {
    fun processes(): List<ProcessEntry> = runCatching {
        ProcessHandle.allProcesses().map { h ->
            val info = h.info()
            val cmd = info.command().orElse(null)
            ProcessEntry(
                pid = h.pid(),
                name = processName(cmd),
                command = cmd,
                user = info.user().orElse(null),
                cpuMillis = info.totalCpuDuration().map { it.toMillis() }.orElse(0),
                startedMillis = info.startInstant().map { it.toEpochMilli() }.orElse(null),
            )
        }.toList()
    }.getOrDefault(emptyList())

    fun memory(): MemorySnapshot? = runCatching {
        val os = ManagementFactory.getOperatingSystemMXBean() as? SunOsBean ?: return null
        MemorySnapshot(
            os.totalPhysicalMemorySize, os.freePhysicalMemorySize,
            os.totalSwapSpaceSize, os.freeSwapSpaceSize,
        )
    }.getOrNull()

    fun cpu(): CpuSnapshot {
        val load = runCatching {
            (ManagementFactory.getOperatingSystemMXBean() as? SunOsBean)?.systemCpuLoad ?: -1.0
        }.getOrDefault(-1.0)
        return CpuSnapshot(
            if (load < 0) Double.NaN else load.coerceIn(0.0, 1.0),
            Runtime.getRuntime().availableProcessors(),
        )
    }

    /** File name of [command]'s path, without a Windows extension; "?" when unknown. */
    fun processName(command: String?): String {
        if (command.isNullOrBlank()) return "?"
        val base = command.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("(?i)\\.exe$"), "")
        return base.ifBlank { "?" }
    }

    /** CPU use between two samples as percent of total capacity; NaN when unmeasurable. */
    fun cpuPercent(prevCpuMs: Long, prevUpMs: Long, curCpuMs: Long, curUpMs: Long, cpus: Int): Double {
        val cpuDelta = curCpuMs - prevCpuMs
        val upDelta = curUpMs - prevUpMs
        if (upDelta <= 0 || cpus <= 0 || cpuDelta < 0) return Double.NaN
        return (cpuDelta.toDouble() / upDelta / cpus * 100).coerceIn(0.0, 100.0)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "–"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return if (unit == 0) "$bytes B" else String.format(Locale.ROOT, "%.1f %s", value, units[unit])
    }

    fun formatCpuTime(millis: Long): String {
        val s = (millis / 1000).coerceAtLeast(0)
        return "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    }

    fun formatInstant(millis: Long?): String {
        if (millis == null) return "–"
        return runCatching {
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
        }.getOrDefault("–")
    }

    fun formatPercent(value: Double): String =
        if (value.isNaN()) "–" else String.format(Locale.ROOT, "%.1f%%", value)
}

/** Samples processes with per-process CPU %, keeping the previous sample for the delta. */
class ProcessSampler {
    private var prev = emptyMap<Long, Long>()
    private var prevUpMs: Long = -1

    fun sample(): List<ProcessEntry> {
        val now = System.currentTimeMillis()
        val rows = SystemMonitor.processes()
        val cpus = Runtime.getRuntime().availableProcessors()
        val out = rows.map { e ->
            val p = prev[e.pid]
            e.copy(
                cpuPercent = if (p == null || prevUpMs < 0) Double.NaN
                else SystemMonitor.cpuPercent(p, prevUpMs, e.cpuMillis, now, cpus),
            )
        }
        prev = rows.associate { it.pid to it.cpuMillis }
        prevUpMs = now
        return out
    }
}
