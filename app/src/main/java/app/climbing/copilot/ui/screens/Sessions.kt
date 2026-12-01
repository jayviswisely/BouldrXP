package app.climbing.copilot.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import app.climbing.copilot.ui.*
import app.climbing.copilot.ui.components.*
import app.climbing.copilot.ui.theme.*
import java.time.LocalDate

@Composable fun History(j: Journal,create: ()->Unit,detail: (Long)->Unit) {
    var gym by rememberSaveable { mutableStateOf<Long?>(null) }
    var range by rememberSaveable { mutableStateOf("All time") }
    val today=LocalDate.now()
    var from by rememberSaveable { mutableLongStateOf(today.minusDays(30).toEpochDay()) }
    var to by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val visits=j.finished.filter {
        val day=local(it.session.start).toLocalDate()
        (gym==null || gym==it.session.gymId) && when(range) {
            "7 days" -> !day.isBefore(today.minusDays(6))
            "30 days" -> !day.isBefore(today.minusDays(29))
            "Custom" -> day.toEpochDay() in from..to
            else -> true
        }
    }
    Page {
        Title("Session history"); Secondary("Log a past session",create)
        Scroller { listOf("All time","7 days","30 days","Custom").forEach { Choice(it,range==it,{range=it}) } }
        if(range=="Custom") {
            Copy("Date range · inclusive")
            Scroller {
                val a=LocalDate.ofEpochDay(from);val b=LocalDate.ofEpochDay(to)
                DateButton("From $a",a) { from=it.toEpochDay();if(to<from) to=from }
                DateButton("To $b",b) { to=it.toEpochDay();if(from>to) from=to }
            }
        }
        GymFilter(j,gym,{gym=it})
        if(visits.isEmpty()) Empty(if(j.finished.isEmpty()) "Your first session goes here" else "No matching sessions",
            if(j.finished.isEmpty()) "Start a session at the wall or log a past visit." else "Try a different gym or date range.")
        visits.groupBy { date(it.session.start,"MMMM yyyy") }.forEach { (month,list) ->
            Section(month)
            list.forEach { SessionTile(it,j,{detail(it.session.id)}) }
        }
    }
}
@Composable fun GymFilter(j: Journal,id: Long?,select: (Long?)->Unit) {
    Scroller { Choice("All gyms",id==null,{select(null)});j.gyms.forEach { Choice(it.name,id==it.id,{select(it.id)}) } }
}
@Composable fun SessionMetrics(v: Visit) {
    val s=stats(v.climbs)
    StatGrid(listOf("Problems" to s.problems.toString(),"Sends" to s.sends.toString(),"Flashes" to s.flashes.toString(),
        "Attempts" to s.attempts.toString(),"Best send" to gradeLabel(s.best),"Send rate" to "${s.rate}%"))
    Copy("Duration  ·  ${duration((v.session.end ?: v.session.start)-v.session.start)}")
}
@Composable fun Summary(v: Visit,j: Journal,home: ()->Unit,detail: ()->Unit) {
    val r=j.book.rewards[v.session.id] ?: return
    val animation=remember(v.session.id) { Animatable(0f) }
    LaunchedEffect(v.session.id) { animation.animateTo(1f,tween(900,easing=FastOutSlowInEasing)) }
    Page {
        Eyebrow("Session complete",Mint);Title("Session summary")
        AlpinePanel(146) {
            Column(Modifier.align(Alignment.CenterStart).padding(18.dp)) {
                Eyebrow("XP earned");Title("+${(animation.value*r.xp).toInt()} XP",46)
                Copy(if(r.after.number>r.before.number) "Level up!  ·  Level ${r.after.number}" else "Level ${r.after.number}",White,16,true)
            }
        }
        Copy("${j.gym(v.session.gymId)}  ·  ${date(v.session.start)}",White,17,true)
        SessionMetrics(v)
        if(r.personalBest) CardBox { Eyebrow("Personal best",Gold);Title("New high of ${gradeLabel(stats(v.climbs).best)}",27) }
        if(r.unlocked.isNotEmpty()) {Section("New achievements");r.unlocked.forEach { key -> BadgeTile(badges.first { it.key==key },j) }}
        GradeBreakdown(v.climbs)
        Primary("View completed session",detail);Secondary("Return home",home)
    }
}
@Composable fun Detail(v: Visit,j: Journal,vm: JournalViewModel,back: ()->Unit,metadata: ()->Unit,edit: (Long)->Unit,deleted: ()->Unit) {
    var remove by rememberSaveable { mutableStateOf(false) }
    Page {
        Back(back);Eyebrow(if(v.session.demo) "Demo session" else "Completed session");Title(j.gym(v.session.gymId))
        Copy("${date(v.session.start,"EEE, MMM d, yyyy · HH:mm")}  ·  +${j.book.rewards[v.session.id]?.xp ?: 0} XP",Lilac,15,true)
        SessionMetrics(v)
        if(v.session.notes.isNotBlank()) CardBox { Copy(v.session.notes) }
        Secondary("Edit session details",metadata)
        Section("Climb log · ${v.climbs.size}");Primary("Add a climb",{edit(0)})
        if(v.climbs.isEmpty()) Copy("Add the first problem to earn session XP.")
        v.climbs.forEach { ClimbTile(it,vm,{edit(it.id)}) }
        TextButton(onClick={remove=true}) { Copy("Delete session",Coral,16,true) }
    }
    if(remove) Confirm("Delete this session?","This removes the session and all its climbs. Progress and achievements will update.","Delete session",{remove=false}) {
        remove=false;vm.act({remove(v.session.id)}) { deleted() }
    }
}
@Composable fun GradeBreakdown(climbs: List<Climb>) {
    Section("Grade breakdown")
    CardBox {
        climbs.groupBy { it.grade }.toSortedMap().forEach { (g,list) ->
            val s=stats(list)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Copy(gradeLabel(g),White,17,true) };Copy("${s.sends} / ${s.problems} sent",Mint)
            }
            Meter(s.rate/100f,Mint)
        }
        if(climbs.isEmpty()) Copy("Add a climb to see grades.")
    }
}
