package app.climbing.copilot.domain

import app.climbing.copilot.data.Visit
import java.time.*
import kotlin.math.ceil

data class Bucket(val first: LocalDate, val last: LocalDate, val sessions: Int, val sends: Int, val best: Int?)
fun dayOf(ms: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

fun trendBuckets(visits: List<Visit>, first: LocalDate, last: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Bucket> {
    require(!last.isBefore(first))
    val span = last.toEpochDay() - first.toEpochDay() + 1
    val width = ceil(span / 7.0).toLong().coerceAtLeast(1)
    val groups = visits.filter { it.session.end != null }.groupBy { dayOf(it.session.start, zone) }
    var cursor = first
    var high: Int? = null
    val result = mutableListOf<Bucket>()
    while (cursor <= last) {
        val end = minOf(cursor.plusDays(width-1), last)
        val entries = groups.filterKeys { it in cursor..end }.values.flatten()
        val s = stats(entries.flatMap { it.climbs })
        high = listOfNotNull(high,s.best).maxOrNull()
        result += Bucket(cursor,end,entries.size,s.sends,high)
        cursor = end.plusDays(1)
    }
    return result
}
