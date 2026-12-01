package app.climbing.copilot

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.runner.AndroidJUnitRunner
import app.climbing.copilot.data.*

class TestCopilotApp : CopilotApp() {
    override val repository by lazy { JournalRepository(Room.inMemoryDatabaseBuilder(this, JournalDatabase::class.java).build()) }
}
class JournalTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader, className: String, context: Context): Application =
        super.newApplication(cl, TestCopilotApp::class.java.name, context)
}
