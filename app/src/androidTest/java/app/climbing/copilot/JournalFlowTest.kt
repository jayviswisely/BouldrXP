package app.climbing.copilot

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.climbing.copilot.data.JournalRepository
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JournalFlowTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val repo: JournalRepository get()=(ui.activity.application as TestCopilotApp).repository
    @Before fun reset() { runBlocking { repo.clear() } }
    private fun node(label: String): SemanticsNodeInteraction {
        ui.waitUntil(10000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        return ui.onAllNodesWithText(label).onFirst()
    }
    private fun tap(label: String) { node(label).performScrollTo().performClick() }
    private fun tab(label: String) { node(label).performClick() }
    private fun input(label: String,text: String) { node(label).performScrollTo().performTextInput(text) }
    @Test fun onboardLogResumeFinishReviewAndDelete() {
        input("Display name","Alex");input("Preferred gym · optional","Northwall");tap("Get started")
        tap("Start session");tap("Start logging")
        node("Session in progress".uppercase()).assertExists()
        tap("V2");tap("No");tap("Add climb")
        ui.waitUntil(10000) { runBlocking { repo.snapshot().active?.climbs?.size==1 } }
        tab("Home");tap("Resume session")
        ui.activityRule.scenario.recreate()
        node("Add a climb").assertExists()
        tap("V2");tap("Not sent");tap("Yes");tap("Add climb")
        node("Climb log · 2").assertExists()
        tap("Finish session")
        node("Session summary").assertExists()
        assertEquals(65,runBlocking { repo.snapshot().book.xp })
        tap("View completed session");tap("Mark sent")
        ui.waitUntil(10000) { runBlocking { repo.snapshot().book.milestones.sends==2 } }
        assertEquals(75,runBlocking { repo.snapshot().book.xp })
        tab("Progress");node("Grade distribution").assertExists()
        tab("History");node("Northwall")
        ui.onAllNodesWithText("Northwall").onLast().performScrollTo().performClick()
        tap("Delete session");node("Delete this session?").assertExists()
        ui.onNode(hasText("Delete session") and hasAnyAncestor(isDialog())).performClick()
        node("Your first session goes here").assertExists()
        assertEquals(0,runBlocking { repo.snapshot().book.xp })
    }
    @Test fun historicalEntryCanBeEditedAndFiltered() {
        tap("Skip for now");tab("History");tap("Log a past session")
        input("Gym name","The Arch");tap("Create session & add climbs");tap("Add a climb")
        tap("V3");tap("Yes");tap("Add climb")
        ui.waitUntil(10000) { runBlocking { repo.snapshot().book.xp==60 } }
        tap("Edit session details");input("Session notes · optional","Slab practice");tap("Save changes")
        node("Slab practice").assertExists();tab("History");tap("7 days");tap("All gyms")
        node("The Arch").assertExists();tab("Profile");tap("Achievements")
        tap("Unlocked");node("First Send").assertExists()
    }
}
