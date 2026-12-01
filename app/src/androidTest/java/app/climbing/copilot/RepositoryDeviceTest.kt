package app.climbing.copilot

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.climbing.copilot.data.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RepositoryDeviceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val filename="test-${UUID.randomUUID()}.db"
    private lateinit var db: JournalDatabase
    private lateinit var repo: JournalRepository
    private fun open() {
        db=Room.databaseBuilder(context,JournalDatabase::class.java,filename).build()
        repo=JournalRepository(db)
    }
    @Before fun setup() = open()
    @After fun close() { db.close();context.deleteDatabase(filename) }
    @Test fun activeClimbsSurviveARealDatabaseCloseAndReopen() = runBlocking {
        repo.saveProfile("Alex",2,"Northwall")
        val sid=repo.start("Northwall","")
        repeat(2) { repo.saveClimb(sid,null,2,1,true,Prior.NEW,"Same grade, separate climb") }
        db.close();open()
        val snapshot=repo.snapshot()
        assertEquals("Alex",snapshot.profile?.name);assertEquals(sid,snapshot.active?.session?.id)
        assertEquals(2,snapshot.active?.climbs?.size);assertEquals(0,snapshot.book.xp)
        repo.finish(sid);repo.finish(sid)
        assertEquals(80,repo.snapshot().book.xp)
    }
    @Test fun concurrentStartsReturnOneActiveSession() = runBlocking {
        val ids=coroutineScope { (1..8).map { async(Dispatchers.Default) { repo.start("Wall","") } }.awaitAll() }
        assertEquals(1,ids.distinct().size);assertEquals(1,repo.snapshot().visits.size)
    }
    @Test fun editsDeletesAndArchivesKeepDataConsistent() = runBlocking {
        val a=repo.saveHistory(null,"A",1000,2000,"");val b=repo.saveHistory(null,"B",3000,4000,"")
        repo.saveClimb(a,null,5,1,true,Prior.NEW,"");repo.saveClimb(b,null,3,2,true,Prior.PREVIOUS,"")
        assertEquals(95,repo.snapshot().book.xp)
        val c=repo.snapshot().visits.single { it.session.id==a }.climbs.single()
        repo.saveClimb(a,c.id,1,3,true,Prior.PREVIOUS,"")
        assertEquals(120,repo.snapshot().book.xp)
        assertFalse(db.dao().unlocks().any { it.key=="v5" })
        repo.remove(a)
        val saved=repo.snapshot();assertEquals(60,saved.book.xp);assertEquals(1,db.dao().climbs().size)
        val gym=saved.finished.single().session.gymId
        repo.saveProfile("Kim",null,"B");repo.archiveGym(gym,true)
        assertNull(repo.snapshot().profile?.preferredGym);assertEquals("B",repo.snapshot().gym(gym))
        repo.remove(b);assertTrue(db.dao().unlocks().isEmpty())
    }
    @Test fun invalidWritesDoNotLeavePartialRecords() = runBlocking {
        assertTrue(runCatching { repo.saveHistory(null,"Bad gym",100,50,"") }.isFailure)
        assertTrue(repo.snapshot().gyms.isEmpty())
        val id=repo.start("Valid","")
        assertTrue(runCatching { repo.saveClimb(id,null,18,1,true,Prior.NEW,"") }.isFailure)
        assertTrue(runCatching { repo.saveClimb(id,null,1,0,true,Prior.NEW,"") }.isFailure)
        assertTrue(runCatching { repo.finish(id) }.isFailure)
        assertTrue(repo.snapshot().active!!.climbs.isEmpty())
    }
    @Test fun demoIsOptInLabeledAndRepeatSafe() = runBlocking {
        assertTrue(repo.snapshot().visits.isEmpty());repo.loadDemo()
        val first=repo.snapshot();assertEquals(9,first.finished.size);assertTrue(first.finished.all { it.session.demo })
        assertTrue(runCatching { repo.loadDemo() }.isFailure);assertEquals(first.book,repo.snapshot().book)
        repo.clear();assertTrue(repo.snapshot().gyms.isEmpty());assertTrue(db.dao().unlocks().isEmpty())
    }
}
