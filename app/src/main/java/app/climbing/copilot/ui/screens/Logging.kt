package app.climbing.copilot.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import app.climbing.copilot.ui.*
import app.climbing.copilot.ui.components.*
import app.climbing.copilot.ui.theme.*
import kotlinx.coroutines.delay
import java.time.*

@Composable fun Log(j: Journal,vm: JournalViewModel,summary: (Long)->Unit,edit: (Long,Long)->Unit,home: ()->Unit) {
    val visit=j.active
    if(visit==null) {
        var gym by rememberSaveable { mutableStateOf(j.gym(j.profile?.preferredGym)) }
        var notes by rememberSaveable { mutableStateOf("") }
        Page {
            Title("New session")
            AlpinePanel(122) {
                Column(Modifier.align(Alignment.CenterStart).padding(18.dp)) { Eyebrow("Bouldering");Title(date(System.currentTimeMillis(),"EEE, MMM d"),32) }
            }
            Section("Where are you climbing?")
            GymField(gym,{gym=it},j.gyms)
            Field(notes,{notes=it},"Session notes · optional",false)
            Primary("Start logging",{vm.act({ start(gym,notes) })},gym.isNotBlank())
        }
    } else key(visit.session.id) {
        val id=visit.session.id
        var cancel by rememberSaveable { mutableStateOf(false) }
        val s=stats(visit.climbs)
        Page {
            Eyebrow("Session in progress",Mint); Title(j.gym(visit.session.gymId),32)
            CardBox {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Copy("Elapsed time"); LiveTimer(visit.session.start) }
                    Column(horizontalAlignment=Alignment.End) { Copy("${s.sends} / ${s.problems} sent",Mint,16,true);Copy("${s.flashes} flashes · ${s.attempts} tries",size=14);Copy("${gradeLabel(s.best)} best",size=14) }
                }
            }
            Section("Add a climb")
            ClimbForm(vm,id,null,quickLog=true) {}
            Section("Climb log · ${s.problems}")
            if(visit.climbs.isEmpty()) Copy("Your logged climbs will appear here.")
            visit.climbs.asReversed().forEach { c -> ClimbTile(c,vm,{edit(id,c.id)}) }
            Primary("Finish session",{vm.act({finish(id)}) { summary(id) }},s.problems>0)
            Secondary("Cancel session",{cancel=true})
        }
        if(cancel) Confirm("Cancel this session?","The active session and its climbs will be removed.","Discard session",{cancel=false}) {
            cancel=false;vm.act({remove(id)}) { home() }
        }
    }
}
@Composable private fun LiveTimer(start: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(start) { while(true) { now=System.currentTimeMillis();delay(1000) } }
    Title(timer(now-start),32)
}
@Composable fun ClimbForm(vm: JournalViewModel,sid: Long,old: Climb?,quickLog: Boolean=false,done: ()->Unit) {
    var confirmation by remember { mutableStateOf("") }
    var saves by remember { mutableIntStateOf(0) }
    LaunchedEffect(saves) { if(saves>0) { delay(1200); confirmation="" } }
    var grade by rememberSaveable(sid,old?.id) { mutableIntStateOf(old?.grade ?: 0) }
    var tries by rememberSaveable(sid,old?.id) { mutableIntStateOf(old?.attempts ?: 1) }
    var sent by rememberSaveable(sid,old?.id) { mutableStateOf(old?.sent ?: true) }
    var prior by rememberSaveable(sid,old?.id) { mutableStateOf(old?.prior ?: Prior.UNKNOWN) }
    var notes by rememberSaveable(sid,old?.id) { mutableStateOf(old?.notes.orEmpty()) }
    Copy("V grade",White,15,true)
    LazyRow(state=rememberLazyListState(initialFirstVisibleItemIndex=if(old==null) 0 else (grade-1).coerceAtLeast(0)),
        horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        items(grades.toList()) { g -> Choice(gradeLabel(g),g==grade,{grade=g}) }
    }
    CardBox {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Copy("Attempts",White,16,true) }
            OutlinedButton(onClick={tries--},enabled=tries>1,contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp)) { Text("−") }
            Title(tries.toString(),25)
            OutlinedButton(onClick={if(tries<Int.MAX_VALUE) tries++},contentPadding=PaddingValues(0.dp),modifier=Modifier.size(48.dp)) { Text("+") }
        }
        HorizontalDivider(color=Line)
        Copy("Outcome",White,15,true)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { Choice("Sent",sent,{sent=true});Choice("Not sent",!sent,{sent=false}) }
        Copy("Tried before this session?",White,15,true)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            listOf(Prior.NEW to "No", Prior.PREVIOUS to "Yes", Prior.UNKNOWN to "Unknown").forEach { (p,t) ->
                Choice(t, prior==p, { prior=p })
            }
        }
        if(sent && tries==1 && prior==Prior.NEW) Copy("Confirmed flash",Mint,14,true)
    }
    Field(notes,{notes=it},"Climb notes · optional")
    Primary(confirmation.ifEmpty { if(old==null) "Add climb" else "Save climb" },{
        vm.act({saveClimb(sid,old?.id,grade,tries,sent,prior,notes)}) {
            if(quickLog) { confirmation="${gradeLabel(grade)} added"; saves++ }
            if(old==null) { tries=1;sent=true;prior=Prior.UNKNOWN;notes="" }
            done()
        }
    })
}
@Composable fun ClimbTile(c: Climb,vm: JournalViewModel,edit: ()->Unit) {
    var remove by rememberSaveable(c.id) { mutableStateOf(false) }
    CardBox {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
            Title(gradeLabel(c.grade),28)
            Column(Modifier.weight(1f)) {
                Copy(if(c.flash) "Flash" else if(c.sent) "Sent" else "Not sent",if(c.sent) Mint else Gold,16,true)
                Copy("${c.attempts} ${if(c.attempts==1) "attempt" else "attempts"} · ${when(c.prior){Prior.NEW->"New problem";Prior.PREVIOUS->"Previously tried";Prior.UNKNOWN->"Prior tries unknown"}}",size=13)
            }
            TextButton(onClick=edit) { Text("Edit") }
        }
        if(c.notes.isNotBlank()) Copy(c.notes)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            TextButton(onClick={vm.act({increment(c.id)})}) { Text("+ Attempt") }
            if(!c.sent) TextButton(onClick={vm.act({send(c.id)})}) { Text("Mark sent") }
            TextButton(onClick={remove=true}) { Copy("Delete",Coral,14) }
        }
    }
    if(remove) Confirm("Delete this climb?","Its attempts, sends, and rewards will be recalculated.","Delete climb",{remove=false}) { remove=false;vm.act({deleteClimb(c.id)}) }
}

@Composable fun DateButton(label: String,day: LocalDate,onChange: (LocalDate)->Unit) {
    val context=LocalContext.current
    OutlinedButton(onClick={DatePickerDialog(context,{_,y,m,d -> onChange(LocalDate.of(y,m+1,d))},day.year,day.monthValue-1,day.dayOfMonth).apply {
        datePicker.maxDate=System.currentTimeMillis();show()
    }}) { Text(label) }
}
@Composable private fun Moment(label: String,time: Long,change: (Long)->Unit) {
    val instant=local(time)
    val context=LocalContext.current
    Copy(label,White,16,true)
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        DateButton(date(time,"MMM d, yyyy"),instant.toLocalDate()) { change(millis(LocalDateTime.of(it,instant.toLocalTime()))) }
        OutlinedButton(onClick={TimePickerDialog(context,{_,h,m -> change(millis(instant.withHour(h).withMinute(m).withSecond(0).withNano(0))) },instant.hour,instant.minute,true).show()}) { Text(date(time,"HH:mm")) }
    }
}
@Composable fun SessionForm(j: Journal,vm: JournalViewModel,visit: Visit?,back: ()->Unit,done: (Long)->Unit) {
    val old=visit?.session
    var start by rememberSaveable { mutableLongStateOf(old?.start ?: (System.currentTimeMillis()/60000*60000-3600000)) }
    var end by rememberSaveable { mutableLongStateOf(old?.end ?: System.currentTimeMillis()/60000*60000) }
    var gym by rememberSaveable { mutableStateOf(j.gym(old?.gymId ?: j.profile?.preferredGym)) }
    var notes by rememberSaveable { mutableStateOf(old?.notes.orEmpty()) }
    Page {
        Back(back);Title(if(old==null) "Log a past session" else "Edit session")
        GymField(gym,{gym=it},j.gyms)
        CardBox { Moment("Started",start,{start=it});Moment("Finished",end,{end=it}) }
        Field(notes,{notes=it},"Session notes · optional",false)
        if(end<=start) Copy("Choose an end time after the start.",Coral)
        Primary(if(old==null) "Create session & add climbs" else "Save changes",{
            vm.act({saveHistory(old?.id,gym,start,end,notes)},done)
        },gym.isNotBlank() && end>start)
    }
}

