package app.climbing.copilot.domain

import app.climbing.copilot.data.*

val grades = -1..17
fun gradeLabel(grade: Int?): String = when (grade) { null -> "—"; -1 -> "VB"; else -> "V$grade" }
val Climb.flash: Boolean get() = sent && attempts == 1 && prior == Prior.NEW

data class Stats(val problems: Int, val sends: Int, val flashes: Int, val attempts: Long, val best: Int?, val sendAttempts: Long) {
    val rate: Int get() = if (problems == 0) 0 else (100L * sends / problems).toInt()
    val average: Double get() = if (sends == 0) 0.0 else sendAttempts.toDouble() / sends
}
fun stats(climbs: List<Climb>): Stats {
    val sends = climbs.filter { it.sent }
    return Stats(climbs.size, sends.size, sends.count { it.flash }, climbs.sumOf { it.attempts.toLong() },
        sends.maxOfOrNull { it.grade }, sends.sumOf { it.attempts.toLong() })
}

data class Level(val number: Int, val within: Int, val required: Int) {
    val remaining get() = required - within
}
fun level(xp: Int): Level {
    var number = 1
    var remaining = xp.coerceAtLeast(0)
    var required = 100
    while (remaining >= required) {
        remaining -= required
        number++
        required += 50
    }
    return Level(number, remaining, required)
}

data class Milestones(val sessions: Int = 0, val sends: Int = 0, val flashes: Int = 0, val best: Int? = null,
    val gyms: Int = 0, val minutes: Int = 0, val project: Int = 0, val level: Int = 1)
data class Badge(val key: String, val name: String, val description: String, val family: String, val target: Int, val count: (Milestones) -> Int)
val badges = listOf(
    Badge("session1","First Session","Complete a session with a logged climb.","endurance",1) { it.sessions },
    Badge("send1","First Send","Send your first problem.","summit",1) { it.sends },
    Badge("flash1","First Flash","Send a new problem on your first try.","flash",1) { it.flashes },
    Badge("session5","Getting Started","Complete five sessions.","endurance",5) { it.sessions },
    Badge("session10","Consistent Climber","Complete ten sessions.","endurance",10) { it.sessions },
    Badge("session25","Gym Regular","Complete twenty-five sessions.","endurance",25) { it.sessions },
    Badge("send50","Fifty Sends","Send fifty problems.","summit",50) { it.sends },
    Badge("send100","Century","Send one hundred problems.","summit",100) { it.sends }
) + (1..5).map { g -> Badge("v$g","V$g Achieved","Send V$g or higher.","grade",g) { (it.best ?: 0).coerceAtLeast(0) } } + listOf(
    Badge("flash10","Flasher","Flash ten problems.","flash",10) { it.flashes },
    Badge("gym3","Explorer","Climb at three different gyms.","explore",3) { it.gyms },
    Badge("time120","Marathon Session","Climb for two hours in one session.","endurance",120) { it.minutes },
    Badge("tries10","Project Crusher","Send a problem with ten or more attempts in one session.","summit",10) { it.project }
) + listOf(5,10,20).map { n -> Badge("level$n","Level $n","Reach participation level $n.","level",n) { it.level } }

data class Reward(val xp: Int, val personalBest: Boolean, val before: Level, val after: Level, val unlocked: List<String>)
data class RecordBook(val xp: Int, val milestones: Milestones, val rewards: Map<Long, Reward>, val unlocks: Map<String, Long>)

// Replay in completion order so backdated entries, edits and deletions have identical semantics.
fun evaluate(visits: List<Visit>): RecordBook {
    var xp = 0
    var totals = Milestones()
    val gyms = mutableSetOf<Long>()
    val rewards = linkedMapOf<Long, Reward>()
    val unlocks = linkedMapOf<String, Long>()
    for ((session, climbs) in visits.filter { it.session.end != null }.sortedWith(compareBy({ it.session.end }, { it.session.id }))) {
        val s = stats(climbs)
        val before = level(xp)
        val previous = totals.best
        val pb = s.best != null && (previous == null || s.best > previous)
        val earned = if (climbs.isEmpty()) 0 else 20 + 10 * s.sends + 5 * s.flashes + if (pb) 30 else 0
        xp += earned
        val after = level(xp)
        val end = requireNotNull(session.end)
        if (climbs.isNotEmpty()) {
            gyms += session.gymId
            totals = Milestones(totals.sessions + 1, totals.sends + s.sends, totals.flashes + s.flashes,
                if (pb) s.best else previous, gyms.size, maxOf(totals.minutes, ((end-session.start)/60000).toInt()),
                maxOf(totals.project, climbs.filter { it.sent }.maxOfOrNull { it.attempts } ?: 0), after.number)
        }
        val new = badges.filter { it.key !in unlocks && it.count(totals) >= it.target }
        new.forEach { unlocks[it.key] = end }
        rewards[session.id] = Reward(earned, pb, before, after, new.map { it.key })
    }
    return RecordBook(xp, totals, rewards, unlocks)
}
