package app.climbing.copilot.ui

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

fun local(ms: Long): LocalDateTime = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime()
fun millis(time: LocalDateTime): Long = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun date(ms: Long, pattern: String = "EEE, MMM d"): String = local(ms).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
fun duration(ms: Long): String {
    val min = (ms.coerceAtLeast(0)/60000)
    return when { min == 0L -> "<1 min"; min < 60 -> "$min min"; else -> "${min/60}h ${min%60}m" }
}
fun timer(ms: Long): String {
    val seconds = ms.coerceAtLeast(0)/1000
    return "%02d:%02d:%02d".format(seconds/3600, seconds/60%60, seconds%60)
}
fun initials(name: String) = name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")

