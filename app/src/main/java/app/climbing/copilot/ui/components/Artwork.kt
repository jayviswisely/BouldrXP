package app.climbing.copilot.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import app.climbing.copilot.ui.theme.*
import kotlin.math.*

private fun pathOf(vararg points: Float): Path = Path().apply {
    moveTo(points[0],points[1])
    for (i in 2 until points.size step 2) lineTo(points[i],points[i+1])
}
@Composable fun Glyph(name: String, tint: Color = Lilac, size: Int = 24) {
    Canvas(Modifier.size(size.dp)) {
        val k=this.size.minDimension/24
        scale(k,k,Offset.Zero) {
            fun line(vararg p: Float) { drawPath(pathOf(*p),tint,style=Stroke(1.7f,cap=StrokeCap.Round,join=StrokeJoin.Round)) }
            fun circle(x:Float,y:Float,r:Float) { drawCircle(tint,r,Offset(x,y),style=Stroke(1.7f)) }
            when(name) {
                "home" -> { line(3f,11f,12f,4f,21f,11f); line(5f,10f,5f,20f,10f,20f,10f,14f,14f,14f,14f,20f,19f,20f,19f,10f) }
                "history" -> { line(4f,5f,4f,11f,9f,11f); drawArc(tint,195f,305f,false,Offset(4f,4f),Size(16f,16f),style=Stroke(1.7f)); line(12f,7f,12f,12f,16f,14f) }
                "progress" -> { line(4f,20f,20f,20f); line(6f,16f,6f,13f); line(12f,16f,12f,9f); line(18f,16f,18f,4f) }
                "profile" -> { circle(12f,8f,3.8f); drawArc(tint,180f,180f,false,Offset(4f,14f),Size(16f,13f),style=Stroke(1.7f)) }
                "plus" -> { line(5f,12f,19f,12f); line(12f,5f,12f,19f) }
                "back" -> line(15f,5f,8f,12f,15f,19f)
                "next" -> line(9f,6f,15f,12f,9f,18f)
                "flash" -> line(14f,2f,5f,14f,11f,14f,9f,22f,19f,9f,13f,9f,14f,2f)
                "explore" -> { circle(12f,12f,9f); line(16f,7f,14f,14f,8f,17f,10f,10f,16f,7f) }
                "endurance" -> { circle(12f,13f,7f); line(9f,3f,15f,3f); line(12f,6f,12f,4f); line(12f,9f,12f,13f,15f,15f) }
                "level" -> { line(4f,15f,12f,7f,20f,15f); line(5f,20f,12f,13f,19f,20f) }
                "lock" -> { line(5f,11f,19f,11f,19f,20f,5f,20f,5f,11f); drawArc(tint,180f,180f,false,Offset(8f,4f),Size(8f,14f),style=Stroke(1.7f)) }
                "check" -> line(3f,12f,9f,18f,21f,5f)
                "gym" -> { line(5f,21f,5f,6f,16f,3f,16f,21f); line(16f,10f,20f,10f,20f,21f); line(3f,21f,22f,21f); line(9f,9f,12f,8f); line(9f,13f,12f,12f) }
                else -> { line(2f,19f,10f,5f,15f,13f,18f,8f,23f,19f,2f,19f); line(7f,11f,10f,13f,12f,10f) }
            }
        }
    }
}

// A scalable, layered alpine print. Artwork occupies the right half to keep the type legible.
@Composable fun AlpinePanel(height: Int, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min=height.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xFF312041))) {
        Canvas(Modifier.matchParentSize()) {
            val w=size.width
            val h=size.height
            drawRect(Brush.linearGradient(listOf(Color(0xFF20182E),Color(0xFF55366D),Color(0xFF9F638A)),Offset.Zero,Offset(w,h*.5f)))
            val sun=Offset(w*.84f,h*.28f)
            drawCircle(Brush.radialGradient(listOf(Color(0x44F7C5C2),Color.Transparent),sun,w*.24f),w*.24f,sun)
            drawCircle(Color(0xFFF4C2BC),minOf(w*.055f,h*.14f),sun)
            for(i in 0..28) {
                val x=((i*179+17)%997)/997f*w
                val y=((i*97+9)%367)/367f*h*.47f
                drawCircle(Color(0x99F6DAF4),if(i%4==0) 1.8f else 1f,Offset(x,y))
            }
            fun face(color:Long,vararg coords:Float) {
                val p=Path()
                p.moveTo(coords[0]*w,coords[1]*h)
                for(i in 2 until coords.size step 2) p.lineTo(coords[i]*w,coords[i+1]*h)
                p.close(); drawPath(p,Color(color))
            }
            face(0xFF725282,0f,.68f,.13f,.55f,.25f,.64f,.38f,.44f,.45f,.5f,.57f,.34f,.65f,.53f,.8f,.42f,1f,.58f,1f,1f,0f,1f)
            face(0xFF84698F,.34f,.92f,.56f,.48f,.61f,.52f,.75f,.18f,.83f,.38f,.87f,.34f,1f,.58f,1f,1f,.34f,1f)
            face(0xFFDFB3CC,.54f,.57f,.75f,.18f,.713f,.35f,.725f,.34f,.667f,.48f,.675f,.43f,.61f,.58f)
            face(0xFF563E6D,.75f,.18f,.83f,.38f,.87f,.34f,.81f,.48f,.78f,.44f,.76f,.49f,.735f,.36f)
            face(0xFF4B365D,.15f,.88f,.37f,.69f,.45f,.73f,.61f,.6f,.68f,.66f,.85f,.44f,1f,.67f,1f,1f,.15f,1f)
            face(0xFF33273F,0f,.86f,.2f,.74f,.34f,.85f,.48f,.78f,.61f,.83f,.77f,.66f,.84f,.71f,1f,.54f,1f,1f,0f,1f)
            for(i in 0..24) {
                val x=.68f+i*.014f
                val base=.86f-(x-.68f)*.72f+sin(i*1.7f)*.035f
                val a=.035f+(i*7%13)*.004f
                face(0xFF2B2036,x-.009f,base,x,base-a,x+.009f,base)
            }
            face(0xFF211926,0f,.94f,.19f,.87f,.37f,.96f,.54f,.87f,.69f,.92f,.82f,.79f,1f,.72f,1f,1f,0f,1f)
            drawRect(Brush.horizontalGradient(0f to Color(0xBB241A31),.54f to Color(0x33241A31),1f to Color.Transparent))
        }
        content()
    }
}
@Composable fun LevelPanel(xp: Int) {
    val l=app.climbing.copilot.domain.level(xp)
    AlpinePanel(160) {
        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Eyebrow("Climber level",Color(0xFFF4DFFF))
            Title("Level ${l.number}",40)
            Copy("$xp lifetime XP",White,15,true)
            Spacer(Modifier.height(9.dp))
            Meter(l.within.toFloat()/l.required,Color(0xFFF3BDF0))
            Copy("${l.remaining} XP to level ${l.number+1}",White,13)
        }
    }
}
