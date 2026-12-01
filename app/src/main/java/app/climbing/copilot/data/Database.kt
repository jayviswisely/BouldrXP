package app.climbing.copilot.data

import androidx.room.*

@Dao
interface JournalDao {
    @Query("SELECT * FROM profile WHERE id=1") suspend fun profile(): UserProfile?
    @Query("SELECT * FROM gyms ORDER BY name COLLATE NOCASE") suspend fun gyms(): List<Gym>
    @Query("SELECT * FROM sessions ORDER BY start DESC, id DESC") suspend fun sessions(): List<ClimbingSession>
    @Query("SELECT * FROM climbs ORDER BY created, id") suspend fun climbs(): List<Climb>
    @Query("SELECT * FROM unlocks") suspend fun unlocks(): List<AchievementUnlock>
    @Query("SELECT * FROM sessions WHERE id=:id") suspend fun session(id: Long): ClimbingSession?
    @Query("SELECT * FROM climbs WHERE id=:id") suspend fun climb(id: Long): Climb?
    @Query("SELECT * FROM sessions WHERE end IS NULL LIMIT 1") suspend fun active(): ClimbingSession?
    @Upsert suspend fun profile(value: UserProfile)
    @Insert suspend fun add(value: Gym): Long
    @Update suspend fun update(value: Gym)
    @Insert suspend fun add(value: ClimbingSession): Long
    @Update suspend fun update(value: ClimbingSession)
    @Insert suspend fun add(value: Climb): Long
    @Update suspend fun update(value: Climb)
    @Insert suspend fun addUnlocks(values: List<AchievementUnlock>)
    @Query("DELETE FROM unlocks") suspend fun clearUnlocks()
    @Query("DELETE FROM climbs WHERE id=:id") suspend fun deleteClimb(id: Long)
    @Query("DELETE FROM sessions WHERE id=:id") suspend fun deleteSession(id: Long)
    @Query("DELETE FROM sessions") suspend fun clearSessions()
    @Query("DELETE FROM profile") suspend fun clearProfile()
    @Query("DELETE FROM gyms") suspend fun clearGyms()
}

@Database(entities = [UserProfile::class, Gym::class, ClimbingSession::class, Climb::class, AchievementUnlock::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class JournalDatabase : RoomDatabase() { abstract fun dao(): JournalDao }
