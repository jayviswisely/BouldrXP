package app.climbing.copilot.data

import androidx.room.*

@Entity(tableName = "gyms", indices = [Index(value = ["name"], unique = true)])
data class Gym(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val created: Long,
    val archived: Boolean = false
)

@Entity(tableName = "profile", foreignKeys = [ForeignKey(entity = Gym::class, parentColumns = ["id"], childColumns = ["preferredGym"], onDelete = ForeignKey.SET_NULL)], indices = [Index("preferredGym")])
data class UserProfile(
    @PrimaryKey val id: Int = 1, val name: String, val initialGrade: Int?,
    val preferredGym: Long?, val created: Long
)

@Entity(tableName = "sessions", foreignKeys = [ForeignKey(entity = Gym::class, parentColumns = ["id"], childColumns = ["gymId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("gymId"), Index("start")])
data class ClimbingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gymId: Long, val start: Long,
    // A null end time is the single source of truth for active status.
    val end: Long? = null, val notes: String = "", val demo: Boolean = false
)

enum class Prior { NEW, PREVIOUS, UNKNOWN }

class Converters {
    @TypeConverter fun prior(value: String): Prior = Prior.valueOf(value)
    @TypeConverter fun encode(value: Prior): String = value.name
}

@Entity(tableName = "climbs", foreignKeys = [ForeignKey(entity = ClimbingSession::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)], indices = [Index("sessionId")])
data class Climb(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, val sessionId: Long,
    val grade: Int, val attempts: Int, val sent: Boolean, val prior: Prior,
    val notes: String = "", val created: Long
)

@Entity(tableName = "unlocks")
data class AchievementUnlock(@PrimaryKey val key: String, val timestamp: Long)

data class Visit(val session: ClimbingSession, val climbs: List<Climb>)
