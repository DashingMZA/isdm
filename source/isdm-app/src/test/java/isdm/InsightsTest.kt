package isdm

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import isdm.app.insights.Insights
import isdm.core.downloaders.DownloadType
import isdm.manager.DbRecord
import isdm.manager.DownloadCategory
import isdm.manager.RecordStatus
import java.util.Calendar

class InsightsTest {
    private fun dayStart(daysAgo: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun rec(
        name: String,
        bytes: Long,
        date: Long = dayStart(0) + 1000,
        status: RecordStatus = RecordStatus.FINISHED,
        categoryId: String? = null,
        speed: Float = 0f,
    ) = DbRecord(
        id = name.hashCode().toLong(), size = bytes, downloaded = bytes, progress = 100,
        date = date, fileName = name, eta = 0, speed = speed, selected = false,
        status = status, downloadType = DownloadType.Http, categoryId = categoryId,
    )

    @Test
    fun totalsCountFilesBytesAndStates() {
        val rs = listOf(
            rec("a.iso", 1000), rec("b.mp4", 2000),
            rec("c.zip", 500, status = RecordStatus.DOWNLOADING, speed = 10f),
        )
        val t = Insights.totals(rs)
        assertEquals(3, t.files, "files")
        assertEquals(3500, t.bytes, "bytes")
        assertEquals(2, t.finished, "finished")
        assertEquals(1, t.active, "active")
    }

    @Test
    fun bytesPerDayBucketsByStartDate() {
        val rs = listOf(rec("today.iso", 100, date = dayStart(0) + 5000), rec("old.iso", 300, date = dayStart(2) + 5000))
        val days = Insights.bytesPerDay(rs, 3, dayStart(0) + 60_000)
        assertEquals(3, days.size, "buckets")
        assertEquals(300L, days[0].bytes, "two days ago")
        assertEquals(0L, days[1].bytes, "yesterday")
        assertEquals(100L, days[2].bytes, "today")
    }

    @Test
    fun byCategoryGroupsWithNoneFallback() {
        val cats = listOf(DownloadCategory(id = "CAT_VIDEOS", name = "Videos", extensions = emptySet(), folder = ""))
        val rs = listOf(rec("a.mp4", 100, categoryId = "CAT_VIDEOS"), rec("b.bin", 50))
        val shares = Insights.byCategory(rs, cats)
        assertEquals(2, shares.size, "groups")
        assertEquals("Videos", shares[0].name, "named first by bytes")
        assertEquals("None", shares[1].name, "unknown id reads as None")
    }

    @Test
    fun biggestTakesTopNByBytes() {
        val rs = listOf(rec("s.iso", 10), rec("m.iso", 50), rec("l.iso", 30))
        val top = Insights.biggest(rs, 2)
        assertEquals(listOf("m.iso", "l.iso"), top.map { it.name }, "order")
    }

    @Test
    fun liveSpeedSumsDownloadingOnly() {
        val rs = listOf(
            rec("a.iso", 10, status = RecordStatus.DOWNLOADING, speed = 5f),
            rec("b.iso", 10, status = RecordStatus.DOWNLOADING, speed = 7f),
            rec("c.iso", 10, speed = 99f),
        )
        assertEquals(12f, Insights.liveSpeed(rs), "sum of active")
        assertTrue(Insights.liveSpeed(emptyList()) == 0f, "idle")
    }
}
