package isdm.app.insights

import isdm.manager.DbRecord
import isdm.manager.DownloadCategory
import isdm.manager.RecordStatus
import java.util.Calendar

/**
 * Download Insights: lifetime totals, per-day volume, category shares, biggest
 * files and live speed, aggregated from download records. All functions are pure
 * over [DbRecord] lists, so the dashboard stays thin and everything is unit-tested.
 *
 * Bytes credited to a download are its finished size, else what it downloaded so
 * far; its day is its start date. Speed history is not persisted anywhere, so the
 * live graph samples [liveSpeed] instead (see InsightsWindow).
 */
data class Totals(val files: Long, val bytes: Long, val finished: Long, val active: Int)

data class DayBytes(val dayStartMillis: Long, val bytes: Long)

data class CategoryShare(
    val categoryId: String?,
    val name: String,
    val bytes: Long,
    val count: Int,
)

data class BigFile(val name: String, val bytes: Long, val date: Long)

/** Downloads that stopped on an error, and what they had fetched by then. */
data class Failures(val count: Int, val bytes: Long, val batchFiles: Int)

object Insights {
    fun creditedBytes(e: DbRecord): Long =
        if (e.status == RecordStatus.FINISHED && e.size > 0) e.size else e.downloaded.coerceAtLeast(0)

    fun totals(records: List<DbRecord>): Totals = Totals(
        files = records.size.toLong(),
        bytes = records.sumOf { creditedBytes(it) },
        finished = records.count { it.status == RecordStatus.FINISHED }.toLong(),
        active = records.count { it.status == RecordStatus.DOWNLOADING },
    )

    /** Bytes per day for the last [days] days (oldest first), by each download's start date. */
    fun bytesPerDay(records: List<DbRecord>, days: Int, nowMs: Long = System.currentTimeMillis()): List<DayBytes> {
        require(days > 0)
        val dayMs = 24L * 60 * 60 * 1000
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val today = cal.timeInMillis
        val buckets = LongArray(days)
        for (e in records) {
            if (e.date <= 0) continue
            val idx = (Math.floorDiv(e.date - today, dayMs) + days - 1).toInt()
            if (idx in 0 until days) buckets[idx] += creditedBytes(e)
        }
        return buckets.mapIndexed { i, b -> DayBytes(today - (days - 1 - i) * dayMs, b) }
    }

    /** Bytes and counts per category (null id reads as None, like the sidebar filter). */
    fun byCategory(records: List<DbRecord>, categories: List<DownloadCategory>): List<CategoryShare> {
        val names = categories.associate { it.id to it.name }
        return records.groupBy { it.categoryId }
            .map { (id, list) ->
                CategoryShare(id, names[id] ?: "None", list.sumOf { creditedBytes(it) }, list.size)
            }
            .sortedByDescending { it.bytes }
    }

    fun biggest(records: List<DbRecord>, n: Int = 8): List<BigFile> =
        records.map { BigFile(it.fileName, creditedBytes(it), it.date) }
            .sortedByDescending { it.bytes }
            .take(n.coerceAtLeast(0))

    /** Records stopped by an error (batches included), plus failed files inside batches. */
    fun failures(records: List<DbRecord>): Failures = Failures(
        count = records.count { it.status == RecordStatus.ERROR },
        bytes = records.filter { it.status == RecordStatus.ERROR }.sumOf { it.downloaded.coerceAtLeast(0) },
        batchFiles = records.sumOf { it.failedFiles },
    )

    /**
     * The whole history as CSV (one row per record, RFC 4180 quoting). [separator] stays `,` for
     * the exported file; the tests pass another one to keep the expected text readable.
     */
    fun toCsv(records: List<DbRecord>, separator: Char = ','): String {
        fun cell(s: String): String =
            if (s.any { it == separator || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        val sb = StringBuilder()
        sb.append(listOf("date", "name", "size", "downloaded", "progress", "status", "type", "category")
            .joinToString(separator.toString(), postfix = "\n"))
        for (e in records) {
            sb.append(listOf(
                java.time.Instant.ofEpochMilli(e.date.coerceAtLeast(0)).toString(),
                cell(e.fileName),
                e.size.toString(),
                creditedBytes(e).toString(),
                e.progress.toString(),
                e.status.name.lowercase(),
                e.downloadType.name.lowercase(),
                cell(e.categoryId ?: ""),
            ).joinToString(separator.toString(), postfix = "\n"))
        }
        return sb.toString()
    }

    /** Sum of live speeds over downloading records; 0 when nothing runs. */
    fun liveSpeed(records: List<DbRecord>): Float =
        records.filter { it.status == RecordStatus.DOWNLOADING }.sumOf { it.speed.toDouble() }.toFloat()
}
