package app.climbing.copilot.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.climbing.copilot.data.*
import app.climbing.copilot.domain.*
import app.climbing.copilot.ui.*
import app.climbing.copilot.ui.theme.*

@Composable fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(top = 18.dp,bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}
@Composable fun Title(text: String, size: Int = 36, color: Color = White) {
    Text(text, fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = size.sp, lineHeight = (size+2).sp, color = color)
}
@Composable fun Copy(text: String, color: Color = Soft, size: Int = 15, bold: Boolean = false) {
    Text(text, color = color, fontFamily = BodyFont, fontWeight = if(bold) FontWeight.SemiBold else FontWeight.Normal,
        fontSize = size.sp, lineHeight = (size+4).sp)
}
@Composable fun Eyebrow(text: String, color: Color = Lilac) {
    Text(text.uppercase(), color = color, fontSize = 11.sp, letterSpacing = 1.6.sp, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold)
}
@Composable fun Section(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Title(text,25) }
        if (action != null) TextButton(onClick = onAction) { Copy(action,Lilac,14,true) }
    }
}
@Composable fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel)
        .border(1.dp,Line,RoundedCornerShape(17.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
}
@Composable fun Primary(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled,
        shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White)) {
        Text(label, fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}
@Composable fun Secondary(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Line)) { Copy(label,Lilac,16,true) }
}
@Composable fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected,onClick = onClick,label = { Copy(label,if(selected) White else Soft,14,true) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF493561)), shape = RoundedCornerShape(11.dp))
}
@Composable fun Scroller(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}
@Composable fun Field(value: String, onChange: (String)->Unit, label: String, single: Boolean = true) {
    OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),label = { Copy(label,Soft,14) }, singleLine = single,
        minLines = if(single) 1 else 2, shape = RoundedCornerShape(12.dp))
}
@Composable fun Confirm(title: String, body: String, action: String, dismiss: ()->Unit, confirm: ()->Unit) {
    AlertDialog(onDismissRequest = dismiss,title = { Title(title,28) },text = { Copy(body) },
        confirmButton = { TextButton(onClick = confirm) { Copy(action,Coral,16,true) } },
        dismissButton = { TextButton(onClick = dismiss) { Copy("Keep",Lilac,16,true) } })
}
@Composable fun Empty(title: String, message: String) { CardBox { Copy(title,White,17,true); Copy(message) } }
@Composable fun StatGrid(items: List<Pair<String,String>>, columns: Int = 3) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items.chunked(columns).forEach { chunk ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                chunk.forEach { (label,value) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(Panel).border(1.dp,Line,RoundedCornerShape(13.dp)).padding(horizontal=10.dp,vertical=11.dp)) {
                        Title(value,26, if(label == "Sends") Mint else White); Copy(label,Soft,13)
                    }
                }
                repeat(columns-chunk.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
@Composable fun Meter(fraction: Float, color: Color = Lilac) {
    val progress by animateFloatAsState(fraction.coerceIn(0f,1f), tween(650), label="Progress")
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0xFF484054)).progressSemantics(progress)) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(Violet,color))))
    }
}
@Composable fun Avatar(name: String) {
    Box(Modifier.size(44.dp).background(Color(0xFF3A2B4D), CircleShape).border(1.dp,Color(0xFF745398),CircleShape), contentAlignment=Alignment.Center) {
        Copy(initials(name),Lilac,16,true)
    }
}
@Composable fun SessionTile(visit: Visit, journal: Journal, onOpen: ()->Unit) {
    val s=stats(visit.climbs)
    val v=visit.session
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).clickable(onClick=onOpen).padding(13.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(43.dp).background(Raised,RoundedCornerShape(9.dp)).padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Copy(date(v.start,"MMM").uppercase(),Lilac,11,true); Title(date(v.start,"d"),24)
        }
        Column(Modifier.weight(1f)) {
            Text(journal.gym(v.gymId),color=White,fontFamily=BodyFont,fontWeight=FontWeight.SemiBold,fontSize=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            Copy("${s.sends} sends  ·  ${gradeLabel(s.best)} best",size=14)
            Copy("${duration((v.end ?: v.start)-v.start)}  ·  +${journal.book.rewards[v.id]?.xp ?: 0} XP" + if(v.demo) "  ·  Demo" else "",size=13)
        }
        Glyph("next",Lilac,20)
    }
}
