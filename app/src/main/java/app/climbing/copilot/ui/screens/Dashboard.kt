package app.climbing.copilot.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import app.climbing.copilot.ui.*
import app.climbing.copilot.ui.components.*
import app.climbing.copilot.ui.theme.*
import java.time.*
import java.time.format.TextStyle
import java.util.Locale

@Composable fun Home(j: Journal,log: ()->Unit,achievements: ()->Unit,detail: (Long)->Unit,history: ()->Unit) {
    val p=requireNotNull(j.profile)
    val now=LocalDateTime.now()
    val greeting=when(now.hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
    Page {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow(date(System.currentTimeMillis(),"EEEE, MMMM d"))
                Title("$greeting, ${p.name}",32)
            };Avatar(p.name)
        }
        LevelPanel(j.book.xp)
        Primary(if(j.active==null) "Start session" else "Resume session",log)
        Section("Performance")
        val m=j.book.milestones
        StatGrid(listOf("Best send" to gradeLabel(m.best),"Sends" to m.sends.toString(),"Sessions" to j.finished.size.toString(),"Flashes" to m.flashes.toString()),4)
        Section("This week")
        CardBox {
            val today=now.toLocalDate()
            val monday=today.minusDays(today.dayOfWeek.value-1L)
            val perDay=j.finished.groupBy { dayOf(it.session.start) }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                repeat(7) { n ->
                    val d=monday.plusDays(n.toLong());val count=perDay[d]?.size ?: 0
                    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Copy(d.dayOfWeek.getDisplayName(TextStyle.SHORT,Locale.getDefault()).take(2),if(d==today) Lilac else Soft,12,true)
                        Box(Modifier.size(31.dp).clip(CircleShape).background(if(count>0) Violet else Raised)
                            .then(if(d==today) Modifier.border(1.dp,Lilac,CircleShape) else Modifier),contentAlignment=Alignment.Center) {
                            Copy(if(count>0) count.toString() else "·",if(count>0) White else Soft,16,true)
                        }
                    }
                }
            }
            val total=(0..6).sumOf { perDay[monday.plusDays(it.toLong())]?.size ?: 0 }
            Copy("$total ${if(total==1) "session" else "sessions"} this week",size=14)
        }
        Section("Recent sessions","View all",history)
        if(j.finished.isEmpty()) Empty("Your journal is ready","Start your first session to record climbs and see your progress.")
        else j.finished.take(3).forEach { SessionTile(it,j,{detail(it.session.id)}) }
        Section("Achievements","View all",achievements)
        val recent=j.book.unlocks.entries.sortedByDescending { it.value }.take(2)
        if(recent.isEmpty()) BadgeTile(badges.first(),j)
        else recent.forEach { e -> BadgeTile(badges.first { it.key==e.key },j) }
    }
}
