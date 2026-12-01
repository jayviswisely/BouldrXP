package app.climbing.copilot

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.viewModels
import androidx.room.Room
import app.climbing.copilot.data.*
import app.climbing.copilot.ui.*
import app.climbing.copilot.ui.theme.CopilotTheme

open class CopilotApp : Application() {
    open val repository by lazy { JournalRepository(Room.databaseBuilder(this, JournalDatabase::class.java, "climbing-journal.db").build()) }
}
class MainActivity : ComponentActivity() {
    private val model: JournalViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { CopilotTheme { CopilotNavigation(model) } }
    }
}
