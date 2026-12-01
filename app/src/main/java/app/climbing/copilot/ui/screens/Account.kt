package app.climbing.copilot.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.climbing.copilot.R
import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import app.climbing.copilot.ui.*
import app.climbing.copilot.ui.components.*
import app.climbing.copilot.ui.theme.*

@Composable fun Back(action: ()->Unit) {
    TextButton(onClick=action, contentPadding=PaddingValues(horizontal=0.dp)) { Glyph("back",Lilac,18); Copy("Back",Lilac,15,true) }
}
@Composable fun GymField(value: String, onChange: (String)->Unit, gyms: List<Gym>, label: String = "Gym name") {
    Field(value,onChange,label)
    val options = gyms.filter { !it.archived }
    if(options.isNotEmpty()) Scroller { options.forEach { Choice(it.name,value==it.name,{ onChange(it.name) }) } }
}
@Composable fun ProfileForm(j: Journal, vm: JournalViewModel, onboarding: Boolean, done: ()->Unit) {
    var name by rememberSaveable { mutableStateOf(j.profile?.name.orEmpty()) }
    var gym by rememberSaveable { mutableStateOf(j.gym(j.profile?.preferredGym)) }
    var grade by rememberSaveable { mutableStateOf(j.profile?.initialGrade) }
    Page {
        if(onboarding) {
            AlpinePanel(178) {
                Column(Modifier.align(Alignment.CenterStart).padding(20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Glyph("summit",Lilac,32); Title(stringResource(R.string.app_name),42)
                }
            }
            Title("Make it yours",31); Copy("Track your climbs, earn XP, and see your progress.")
        } else { Back(done); Title("Edit profile") }
        Field(name,{ name=it },"Display name")
        Copy("Current grade · optional",White,15,true)
        Scroller {
            Choice("Unset",grade==null,{ grade=null })
            grades.forEach { g -> Choice(gradeLabel(g),grade==g,{ grade=g }) }
        }
        GymField(gym,{ gym=it },j.gyms,"Preferred gym · optional")
        Primary(if(onboarding) "Get started" else "Save profile",{ vm.act({ saveProfile(name,grade,gym) }) { done() } })
        if(onboarding) Secondary("Skip for now",{ vm.act({ saveProfile("",null,"") }) })
    }
}
@Composable fun MenuRow(label: String, value: String="", icon: String, onClick: ()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick=onClick).heightIn(min=52.dp).padding(horizontal=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Glyph(icon,Lilac,23); Box(Modifier.weight(1f)) { Copy(label,White,17,true) }
        if(value.isNotBlank()) Copy(value,Soft,14)
        Glyph("next",Soft,17)
    }
}
@Composable fun Profile(j: Journal,vm: JournalViewModel,open: (String)->Unit) {
    val p=requireNotNull(j.profile)
    var dialog by rememberSaveable { mutableStateOf("") }
    Page {
        Title("Profile")
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
            Avatar(p.name); Column { Title(p.name,28); Copy(j.gym(p.preferredGym).ifBlank { "Local climber profile" }) }
        }
        LevelPanel(j.book.xp)
        StatGrid(listOf("Personal best" to gradeLabel(j.book.milestones.best),"Sessions" to j.finished.size.toString()),2)
        CardBox {
            MenuRow("Edit profile",icon="profile") { open("account") }
            MenuRow("Achievements","${j.book.unlocks.size} / ${badges.size}","summit") { open("badges") }
            MenuRow("Manage gyms",j.gyms.count { !it.archived }.toString(),"gym") { open("gyms") }
        }
        Section("Journal settings")
        CardBox {
            MenuRow("Load demo sessions",icon="history") { dialog="demo" }
            MenuRow("Application info",icon="explore") { dialog="about" }
            TextButton(onClick={dialog="clear"}) { Copy("Clear all local data",Coral,15,true) }
        }
    }
    when(dialog) {
        "clear" -> Confirm("Clear all data?","Your profile, gyms, climbs, sessions, and achievements will be erased from this device.","Erase everything",{dialog=""}) { dialog=""; vm.act({ clear() }) }
        "demo" -> AlertDialog(onDismissRequest={dialog=""},title={Title("Load demo sessions?",28)},text={Copy("Add nine labeled sessions across three gyms to explore progress and rewards. Existing entries are kept.")},
            confirmButton={TextButton(onClick={ dialog="";vm.act({loadDemo()}) { vm.notice("Nine demo sessions added.") } }){Text("Load demo")}},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel")}})
        "about" -> AlertDialog(onDismissRequest={dialog=""},title={Title(stringResource(R.string.app_name),28)},text={Copy("Version 1.0\nAn offline bouldering journal. Sessions and profile data stay on this device. Levels reflect accumulated XP. V grades are recorded as set by each gym.")},confirmButton={TextButton(onClick={dialog=""}){Text("Close")}})
    }
}
@Composable fun Gyms(j: Journal,vm: JournalViewModel,back: ()->Unit) {
    var edit by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    Page {
        Back(back); Title("Manage gyms")
        Primary("Add gym",{edit=0;name=""})
        if(j.gyms.isEmpty()) Empty("No gyms yet","Add your gym here or enter its name when starting a session.")
        j.gyms.forEach { g ->
            CardBox {
                Copy(g.name,White,18,true)
                Copy("${j.finished.count { it.session.gymId==g.id }} completed sessions" + if(g.archived) "  ·  Archived" else "")
                Row {
                    TextButton(onClick={edit=g.id;name=g.name}) { Text("Rename") }
                    TextButton(onClick={vm.act({archiveGym(g.id,!g.archived)})}) { Text(if(g.archived) "Restore" else "Archive") }
                }
            }
        }
    }
    if(edit!=null) AlertDialog(onDismissRequest={edit=null},title={Title(if(edit==0L) "Add gym" else "Rename gym",28)},text={Field(name,{name=it},"Gym name")},
        confirmButton={TextButton(onClick={vm.act({saveGym(edit?.takeIf { it!=0L },name)}) { edit=null }},enabled=name.isNotBlank()){Text("Save")}},
        dismissButton={TextButton(onClick={edit=null}){Text("Cancel")}})
}
@Composable fun BadgeTile(b: Badge,j: Journal) {
    val stamp=j.book.unlocks[b.key]
    val accent=if(stamp==null) Soft else when(b.family) { "flash","level" -> Gold; "explore","summit" -> Mint; else -> Lilac }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
        Box(Modifier.size(45.dp).clip(RoundedCornerShape(15.dp)).background(accent.copy(alpha=.13f)),contentAlignment=Alignment.Center) { Glyph(b.family,accent,28) }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Copy(b.name,if(stamp==null) Soft else White,17,true);Copy(b.description,size=14)
            if(stamp!=null) Copy("Unlocked ${date(stamp,"MMM d, yyyy")}",accent,12,true)
            else { val count=b.count(j.book.milestones).coerceIn(0,b.target); Meter(count.toFloat()/b.target); Copy("$count / ${b.target}",Soft,12) }
        }
        if(stamp==null) Glyph("lock",Soft,16)
    }
}
@Composable fun Achievements(j: Journal,back: ()->Unit) {
    var filter by rememberSaveable { mutableStateOf("All") }
    Page {
        Back(back); Title("Achievements"); Copy("${j.book.unlocks.size} of ${badges.size} unlocked")
        Scroller { listOf("All","Unlocked","Locked").forEach { Choice(it,filter==it,{filter=it}) } }
        val visible=badges.filter { filter=="All" || (it.key in j.book.unlocks)==(filter=="Unlocked") }
        if(visible.isEmpty()) Empty("No badges here yet","Log a session to start your collection.")
        visible.forEach { BadgeTile(it,j) }
    }
}
