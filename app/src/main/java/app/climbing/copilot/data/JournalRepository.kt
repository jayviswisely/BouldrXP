package app.climbing.copilot.data

import androidx.room.withTransaction
import app.climbing.copilot.domain.*
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

data class Journal(val profile: UserProfile?, val gyms: List<Gym>, val visits: List<Visit>, val book: RecordBook) {
    val active = visits.firstOrNull { it.session.end == null }
    val finished = visits.filter { it.session.end != null }
    fun gym(id: Long?) = gyms.firstOrNull { it.id == id }?.name.orEmpty()
}
class JournalRepository(private val db: JournalDatabase, private val now: () -> Long = System::currentTimeMillis) {
    private val dao = db.dao()
    private suspend fun visits(): List<Visit> {
        val climbs = dao.climbs().groupBy { it.sessionId }
        return dao.sessions().map { Visit(it, climbs[it.id].orEmpty()) }
    }
    suspend fun snapshot(): Journal = db.withTransaction {
        val visits = visits()
        Journal(dao.profile(), dao.gyms(), visits, evaluate(visits))
    }
    val changes = db.invalidationTracker.createFlow("profile","gyms","sessions","climbs","unlocks").map { snapshot() }

    private suspend fun resolveGym(input: String, allowArchived: Long? = null): Long {
        val name = input.trim()
        require(name.isNotEmpty() && name.length <= 80) { "Enter a gym name of 1 to 80 characters." }
        val existing = dao.gyms().firstOrNull { it.name.equals(name, true) }
        if (existing != null) {
            require(!existing.archived || existing.id == allowArchived) { "Restore this gym in Manage gyms first." }
            return existing.id
        }
        return dao.add(Gym(name = name, created = now()))
    }
    suspend fun saveProfile(name: String, grade: Int?, gym: String) = db.withTransaction {
        require(grade == null || grade in grades) { "Select a valid grade." }
        require(name.trim().length <= 48) { "Use a display name of up to 48 characters." }
        val old = dao.profile()
        val gymId = gym.trim().takeIf { it.isNotEmpty() }?.let { resolveGym(it) }
        dao.profile(UserProfile(name = name.trim().ifEmpty { "Climber" }, initialGrade = grade, preferredGym = gymId, created = old?.created ?: now()))
    }
    suspend fun saveGym(id: Long?, input: String) = db.withTransaction {
        val name = input.trim()
        require(name.length in 1..80) { "Enter a gym name of 1 to 80 characters." }
        val all = dao.gyms()
        require(all.none { it.id != id && it.name.equals(name,true) }) { "A gym with that name already exists." }
        if (id == null) resolveGym(name) else dao.update(all.first { it.id == id }.copy(name = name))
        Unit
    }
    suspend fun archiveGym(id: Long, archive: Boolean) = db.withTransaction {
        val gym = dao.gyms().first { it.id == id }
        dao.update(gym.copy(archived = archive))
        dao.profile()?.takeIf { archive && it.preferredGym == id }?.let { dao.profile(it.copy(preferredGym = null)) }
    }
    suspend fun start(gym: String, notes: String): Long = db.withTransaction {
        dao.active()?.id ?: dao.add(ClimbingSession(gymId = resolveGym(gym), start = now(), notes = notes.trim()))
    }
    private fun checkTimes(start: Long, end: Long) {
        require(start >= 0 && end > start) { "The end must be after the start." }
        require(end <= now()) { "Completed sessions must end in the past." }
    }
    suspend fun saveHistory(id: Long?, gym: String, start: Long, end: Long, notes: String): Long = db.withTransaction {
        checkTimes(start, end)
        val old = id?.let { requireNotNull(dao.session(it)) { "Session no longer exists." } }
        require(old == null || old.end != null) { "Finish the active session first." }
        val gymId = resolveGym(gym, old?.gymId)
        val result = if (old == null) dao.add(ClimbingSession(gymId = gymId, start = start, end = end, notes = notes.trim()))
            else { dao.update(old.copy(gymId = gymId, start = start, end = end, notes = notes.trim())); old.id }
        refreshUnlocks()
        result
    }
    private suspend fun refreshUnlocks() {
        val unlocked = evaluate(visits()).unlocks
        if (unlocked != dao.unlocks().associate { it.key to it.timestamp }) {
            dao.clearUnlocks()
            dao.addUnlocks(unlocked.map { AchievementUnlock(it.key, it.value) })
        }
    }
    suspend fun saveClimb(sessionId: Long, id: Long?, grade: Int, attempts: Int, sent: Boolean, prior: Prior, notes: String) = db.withTransaction {
        require(grade in grades && attempts > 0) { "Choose a supported grade and at least one attempt." }
        val visit = requireNotNull(dao.session(sessionId)) { "Session no longer exists." }
        val old = id?.let { requireNotNull(dao.climb(it)) { "Climb no longer exists." } }
        require(old == null || old.sessionId == sessionId) { "Climb belongs to a different session." }
        val climb = Climb(id ?: 0, sessionId, grade, attempts, sent, prior, notes.trim(), old?.created ?: now())
        if (old == null) dao.add(climb) else dao.update(climb)
        if (visit.end != null) refreshUnlocks()
    }
    suspend fun increment(id: Long) = db.withTransaction {
        val old = requireNotNull(dao.climb(id))
        require(old.attempts < Int.MAX_VALUE) { "Attempt limit reached." }
        dao.update(old.copy(attempts = old.attempts + 1))
        if (dao.session(old.sessionId)?.end != null) refreshUnlocks()
    }
    suspend fun send(id: Long) = db.withTransaction {
        val old = requireNotNull(dao.climb(id))
        dao.update(old.copy(sent = true))
        if (dao.session(old.sessionId)?.end != null) refreshUnlocks()
    }
    suspend fun deleteClimb(id: Long) = db.withTransaction { dao.deleteClimb(id); refreshUnlocks() }
    suspend fun finish(id: Long) = db.withTransaction {
        val old = requireNotNull(dao.session(id)) { "Session no longer exists." }
        if (old.end == null) {
            require(dao.climbs().any { it.sessionId == id }) { "Add a climb before finishing your session." }
            dao.update(old.copy(end = maxOf(old.start + 1, now())))
            refreshUnlocks()
        }
    }
    suspend fun remove(id: Long) = db.withTransaction { dao.deleteSession(id); refreshUnlocks() }
    suspend fun clear() = db.withTransaction { dao.clearUnlocks(); dao.clearSessions(); dao.clearProfile(); dao.clearGyms() }

    suspend fun loadDemo() = db.withTransaction {
        require(dao.sessions().none { it.demo }) { "Demo sessions are already in your journal." }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val venues = listOf("Northwall Studio", "Boulder Works", "The Arch").map { name ->
            dao.gyms().firstOrNull { it.name.equals(name, true) }?.id ?: resolveGym(name)
        }
        listOf(38, 29, 22, 17, 12, 8, 5, 3, 1).forEachIndexed { index, days ->
            val start = today.minusDays(days.toLong()).atTime(17 + index % 3, 15).atZone(zone).toInstant().toEpochMilli()
            val session = dao.add(ClimbingSession(gymId = venues[index % venues.size], start = start,
                end = start + (50L + index * 8) * 60000, notes = listOf("Footwork on the slab.", "Overhang practice.", "A few favorite circuits.")[index % 3], demo = true))
            repeat(5 + index % 3) { n ->
                val grade = (n + index / 3) % (3 + index / 3 + 1)
                val sent = n % 4 != 3
                val tries = if (n % 3 == 0 && sent) 1 else 2 + (n + index) % 5
                dao.add(Climb(sessionId = session, grade = grade, attempts = tries, sent = sent,
                    prior = if (n % 3 == 1) Prior.PREVIOUS else Prior.NEW, notes = if (n == 2) "Matched the finish." else "", created = start + (n + 1) * 300000))
            }
        }
        refreshUnlocks()
    }
}
