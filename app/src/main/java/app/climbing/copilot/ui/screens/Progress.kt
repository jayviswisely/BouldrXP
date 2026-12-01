package app.climbing.copilot.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import app.climbing.copilot.ui.components.*
import app.climbing.copilot.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable fun Progress(j: Journal) {
    var days by rememberSaveable { mutableIntStateOf(30) }
    var gym by rememberSaveable { mutableStateOf<Long?>(null) }
    val today=LocalDate.now()
    val visits=j.finished.filter { (gym==null || it.session.gymId==gym) &&
        (days==0 || dayOf(it.session.start) >= today.minusDays(days-1L)) }
    val all=visits.flatMap { it.climbs }
    val s=stats(all)
    Page {
        Title("Progress")
        Scroller { listOf(7 to "7 days",30 to "30 days",0 to "All time").forEach { (v,l) -> Choice(l,days==v,{days=v}) } }
        GymFilter(j,gym,{gym=it})
        CardBox {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(17.dp)) {
                Box(Modifier.size(83.dp),contentAlignment=Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                        drawCircle(Line,radius=size.minDimension/2-4.dp.toPx(),style=Stroke(6.dp.toPx()))
                        drawArc(Mint,-90f,360f*s.rate/100,false,Offset(4.dp.toPx(),4.dp.toPx()),Size(size.width-8.dp.toPx(),size.height-8.dp.toPx()),style=Stroke(6.dp.toPx(),cap=StrokeCap.Round))
                    }
                    Title("${s.rate}%",27,Mint)
                }
                Column { Eyebrow("Send rate",Mint);Title("${s.sends} of ${s.problems} sent",26);Copy("%.1f tries per send".format(s.average),size=14) }
            }
        }
        StatGrid(listOf("Best send" to gradeLabel(s.best),"Sessions" to visits.size.toString(),"Flashes" to s.flashes.toString(),"Attempts" to s.attempts.toString()),2)
        if(visits.isEmpty()) Empty("No sessions in this view","Your charts fill in as you log sessions. You can also change the date or gym filter.")
        else {
            val first=if(days==0) visits.minOf { dayOf(it.session.start) } else today.minusDays(days-1L)
            val buckets=remember(visits,first,today) { trendBuckets(visits,first,today) }
            Section("Activity trends")
            TrendChart("Sends over time",buckets,buckets.map { it.sends },Mint)
            TrendChart("Session frequency",buckets,buckets.map { it.sessions },Lilac)
            TrendChart("Highest grade progression",buckets,buckets.map { it.best?.plus(1) },Gold,true)
            Section("Grade distribution")
            if(all.isEmpty()) Copy("No problems logged in these sessions.")
            else {
                val group=all.groupBy { it.grade }.toSortedMap()
                val largest=group.values.maxOf { it.size }
                CardBox {
                    Copy("Problems logged per grade")
                    group.forEach { (g,problems) ->
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.width(35.dp)) { Copy(gradeLabel(g),White,15,true) }
                            Box(Modifier.weight(1f)) { Meter(problems.size.toFloat()/largest) }
                            Copy(problems.size.toString(),White,15,true)
                        }
                    }
                }
                Section("Send rate by grade");CardBox {
                    group.forEach { (g,list) ->
                        val gs=stats(list)
                        Copy("${gradeLabel(g)}   ·   ${gs.sends}/${gs.problems} sent   ·   ${gs.rate}%",White,15,true)
                        Meter(gs.rate/100f,Mint)
                    }
                }
            }
        }
    }
}

@Composable private fun TrendChart(title: String,buckets: List<Bucket>,values: List<Int?>,color: Color,grade: Boolean=false) {
    val fmt=DateTimeFormatter.ofPattern("MMM d")
    fun label(v: Int?): String = if(grade) gradeLabel(v?.minus(1)) else (v ?: 0).toString()
    val max=(values.filterNotNull().maxOrNull() ?: 0).coerceAtLeast(1)
    val description=buckets.indices.joinToString(". ") { "${buckets[it].first.format(fmt)} through ${buckets[it].last.format(fmt)}: ${label(values[it])}" }
    CardBox {
        Copy(title,White,18,true)
        if(values.all { it==null }) Copy("Record a send to see your highest grade.")
        else {
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                Column(Modifier.height(90.dp).width(29.dp),verticalArrangement=Arrangement.SpaceBetween) { Copy(label(max),Soft,12);Copy(label(0),Soft,12) }
                Canvas(Modifier.weight(1f).height(90.dp).semantics { contentDescription=description }) {
                    val inset=5.dp.toPx()
                    val h=size.height-2*inset
                    repeat(3) { line -> val y=inset+line*h/2;drawLine(Line,Offset(0f,y),Offset(size.width,y),1.dp.toPx()) }
                    val pts=values.mapIndexedNotNull { i,v -> v?.let {
                        Offset(if(values.size==1) size.width/2 else inset+(size.width-2*inset)*i/(values.size-1),inset+h-h*it/max)
                    }}
                    if(pts.isNotEmpty()) {
                        val path=Path().apply { moveTo(pts.first().x,pts.first().y);pts.drop(1).forEach { lineTo(it.x,it.y) } }
                        val area=Path().apply { addPath(path);lineTo(pts.last().x,size.height);lineTo(pts.first().x,size.height);close() }
                        drawPath(area,Brush.verticalGradient(listOf(color.copy(alpha=.24f),Color.Transparent)))
                        drawPath(path,color,style=Stroke(2.dp.toPx(),join=StrokeJoin.Round))
                        pts.forEach { drawCircle(color,3.dp.toPx(),it) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start=36.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                Copy(buckets.first().first.format(fmt),size=12);Copy(buckets.last().last.format(fmt),size=12)
            }
        }
    }
}
