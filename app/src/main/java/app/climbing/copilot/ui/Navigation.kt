package app.climbing.copilot.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import app.climbing.copilot.ui.components.*
import app.climbing.copilot.ui.screens.*
import app.climbing.copilot.ui.theme.*

private val tabs=listOf("home","history","log","progress","profile")
@Composable fun CopilotNavigation(vm: JournalViewModel) {
    val state by vm.journal.collectAsStateWithLifecycle()
    val journal=state
    val snackbar=remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.notices.collect { snackbar.showSnackbar(it) } }
    if(journal == null) {
        Box(Modifier.fillMaxSize().background(Ink),contentAlignment=Alignment.Center) { CircularProgressIndicator(color=Lilac) }
        return
    }
    if(journal.profile == null) {
        Scaffold(containerColor=Ink,snackbarHost={ SnackbarHost(snackbar) }) { padding ->
            Box(Modifier.padding(padding)) { ProfileForm(journal,vm,true) {} }
        }
        return
    }
    val nav=rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route=entry?.destination?.route.orEmpty()
    fun tab(name: String) {
        while (nav.currentDestination?.route != null && nav.currentDestination?.route !in tabs) {
            if (!nav.popBackStack()) break
        }
        if (nav.currentDestination?.route == name) return
        nav.navigate(name) {
        popUpTo("home") { saveState=true }
        launchSingleTop=true; restoreState=true
    } }
    fun open(path: String) { nav.navigate(path) { launchSingleTop=true } }
    val back: () -> Unit = { if(!nav.popBackStack()) tab("home") }
    Scaffold(containerColor=Ink,snackbarHost={ SnackbarHost(snackbar) },bottomBar={
        val selected=when(route.substringBefore('/')) {
            "detail","past","metadata" -> "history"
            "summary","problem" -> "log"
            "badges","gyms","account" -> "profile"
            else -> route
        }
        Column(Modifier.background(Panel).navigationBarsPadding()) {
            HorizontalDivider(color=Line)
            Row(Modifier.fillMaxWidth().heightIn(min=63.dp),verticalAlignment=Alignment.CenterVertically) {
                tabs.forEach { t ->
                    val active=t==selected
                    Column(Modifier.weight(1f).selectable(active,role=Role.Tab,onClick={ tab(t) }).padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(width=46.dp,height=31.dp).clip(RoundedCornerShape(12.dp))
                            .background(if(t=="log") Violet else if(active) Raised else Panel),contentAlignment=Alignment.Center) {
                            Glyph(if(t=="log") "plus" else t,if(t=="log") White else if(active) Lilac else Soft,21)
                        }
                        Copy(t.replaceFirstChar { it.uppercase() },if(active) Lilac else Soft,12,active)
                    }
                }
            }
        }
    }) { padding ->
        NavHost(nav,"home",Modifier.fillMaxSize().padding(padding)) {
            composable("home") { Home(journal,{ tab("log") },{ open("badges") },{ open("detail/$it") },{ tab("history") }) }
            composable("log") { Log(journal,vm,{ open("summary/$it") },{ s,c -> open("problem/$s/$c") },{ tab("home") }) }
            composable("history") { History(journal,{ open("past") },{ open("detail/$it") }) }
            composable("progress") { Progress(journal) }
            composable("profile") { Profile(journal,vm,::open) }
            composable("account") { ProfileForm(journal,vm,false,back) }
            composable("gyms") { Gyms(journal,vm,back) }
            composable("badges") { Achievements(journal,back) }
            composable("past") { SessionForm(journal,vm,null,back) { id -> nav.navigate("detail/$id") { popUpTo("past") { inclusive=true } } } }
            composable("metadata/{id}",listOf(navArgument("id"){type=NavType.LongType})) { e ->
                val visit=journal.visits.find { it.session.id==e.arguments?.getLong("id") }
                if(visit!=null) SessionForm(journal,vm,visit,back) { back() }
            }
            composable("detail/{id}",listOf(navArgument("id"){type=NavType.LongType})) { e ->
                val id=e.arguments!!.getLong("id")
                journal.visits.find { it.session.id==id }?.let {
                    Detail(it,journal,vm,back,{ open("metadata/$id") },{ c -> open("problem/$id/$c") },{ tab("history") })
                }
            }
            composable("summary/{id}",listOf(navArgument("id"){type=NavType.LongType})) { e ->
                val id=e.arguments!!.getLong("id")
                journal.visits.find { it.session.id==id }?.let { Summary(it,journal,{ tab("home") },{ open("detail/$id") }) }
            }
            composable("problem/{session}/{climb}",listOf(navArgument("session"){type=NavType.LongType},navArgument("climb"){type=NavType.LongType})) { e ->
                val sid=e.arguments!!.getLong("session")
                val cid=e.arguments!!.getLong("climb")
                val visit=journal.visits.find { it.session.id==sid }
                if(visit!=null) Page {
                    Back(back); Title(if(cid==0L) "Add a climb" else "Edit climb")
                    ClimbForm(vm,sid,visit.climbs.find { it.id==cid },done=back)
                }
            }
        }
    }
}
