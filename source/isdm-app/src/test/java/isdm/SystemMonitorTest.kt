package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import isdm.app.monitor.SystemMonitor

class SystemMonitorTest {
    @Test
    fun formatsBytes() {
        assertEquals("0 B", SystemMonitor.formatBytes(0), "zero")
        assertEquals("512 B", SystemMonitor.formatBytes(512), "bytes")
        assertEquals("1.0 KB", SystemMonitor.formatBytes(1024), "one KB")
        assertEquals("8.0 GB", SystemMonitor.formatBytes(8L * 1024 * 1024 * 1024), "gigabytes")
        assertEquals("–", SystemMonitor.formatBytes(-1), "negative")
    }

    @Test
    fun cpuPercentIsShareOfTotalCapacity() {
        // Half a core-second per wall second on 4 cores = 12.5%.
        assertEquals(12.5, SystemMonitor.cpuPercent(0, 0, 500, 1000, 4), 0.001, "quarter load")
        assertTrue(SystemMonitor.cpuPercent(0, 0, 100, 0, 4).isNaN(), "no elapsed wall time")
        assertTrue(SystemMonitor.cpuPercent(0, 0, 100, 1000, 0).isNaN(), "no CPUs")
        assertTrue(SystemMonitor.cpuPercent(200, 0, 100, 1000, 4).isNaN(), "clock went backwards")
    }

    @Test
    fun formatsCpuTime() {
        assertEquals("0:00:05", SystemMonitor.formatCpuTime(5_000), "seconds")
        assertEquals("2:04:09", SystemMonitor.formatCpuTime((2 * 3600 + 4 * 60 + 9) * 1000L), "hours")
    }

    @Test
    fun processNameIsTheBareFileName() {
        assertEquals("?", SystemMonitor.processName(null), "unknown")
        assertEquals("java", SystemMonitor.processName("/usr/bin/java"), "posix path")
        assertEquals("notepad", SystemMonitor.processName("C:\\Windows\\notepad.exe"), "windows path")
    }
}
