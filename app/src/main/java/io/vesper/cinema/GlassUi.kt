package io.vesper.cinema
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
@Composable fun Pill(t:String,active:Boolean,onClick:()->Unit){
 val a=MaterialTheme.colorScheme.primary
 Box(Modifier.clip(CircleShape).background(if(active)a.copy(alpha=.19f)else Color(0xFF10131A)).border(1.dp,a.copy(alpha=if(active).48f else .10f),CircleShape).clickable(onClick=onClick).padding(horizontal=15.dp,vertical=10.dp)){Text(t,color=if(active)a else Color(0xFFC0C6D1),fontSize=12.sp)}
}
@Composable fun GlassNavigation(tab:Int,titles:List<String>,onSelect:(Int)->Unit){
 val a=MaterialTheme.colorScheme.primary;val shape=CircleShape
 Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=13.dp,vertical=8.dp).height(70.dp).clip(shape).background(Brush.verticalGradient(listOf(Color(0xF0262C38),Color(0xF20C1017)))).border(1.dp,a.copy(alpha=.22f),shape)){
 Row(Modifier.fillMaxSize().padding(horizontal=7.dp),verticalAlignment=Alignment.CenterVertically){
 titles.forEachIndexed{i,t->Column(Modifier.weight(1f).height(58.dp).clip(shape).background(if(tab==i)a.copy(alpha=.12f)else Color.Transparent).clickable(role=Role.Tab){onSelect(i)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
 val color=if(tab==i)a else Color(0xFFADB5C3)
 Canvas(Modifier.size(24.dp)){val w=size.width;val h=size.height;val stroke=Stroke(w*.072f);fun line(x:Float,y:Float,x2:Float,y2:Float)=drawLine(color,Offset(w*x,h*y),Offset(w*x2,h*y2),strokeWidth=w*.073f)
 when(i){
 0->{drawPath(Path().apply{moveTo(w*.12f,h*.45f);lineTo(w*.5f,h*.13f);lineTo(w*.88f,h*.45f);lineTo(w*.79f,h*.45f);lineTo(w*.79f,h*.86f);lineTo(w*.21f,h*.86f);lineTo(w*.21f,h*.45f);close()},color,style=stroke);line(.44f,.86f,.44f,.62f);line(.56f,.86f,.56f,.62f)}
 1->{drawCircle(color,w*.29f,Offset(w*.42f,h*.42f),style=stroke);line(.65f,.65f,.89f,.89f)}
 2->{drawPath(Path().apply{moveTo(w*.5f,h*.88f);cubicTo(w*.1f,h*.62f,w*.02f,h*.33f,w*.23f,h*.19f);cubicTo(w*.36f,h*.07f,w*.49f,h*.24f,w*.5f,h*.28f);cubicTo(w*.63f,h*.08f,w*.82f,h*.08f,w*.9f,h*.31f);cubicTo(w*.98f,h*.54f,w*.7f,h*.77f,w*.5f,h*.88f)},color,style=stroke)}
 3->{for(k in 0..2){val y=.25f+k*.25f;drawCircle(color,w*.06f,Offset(w*.16f,h*y));line(.34f,y,.85f,y)}}
 else->{drawCircle(color,w*.30f,style=stroke);drawCircle(color,w*.11f,style=stroke);for(k in 0..7){val r=k*Math.PI/4;line((.5+.30*kotlin.math.cos(r)).toFloat(),(.5+.30*kotlin.math.sin(r)).toFloat(),(.5+.43*kotlin.math.cos(r)).toFloat(),(.5+.43*kotlin.math.sin(r)).toFloat())}}
 }}
 Spacer(Modifier.height(4.dp));Text(t,fontSize=9.sp,color=color,maxLines=1,fontWeight=if(tab==i)FontWeight.SemiBold else FontWeight.Normal)
 }}
 }
 }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun VesperSheet(title:String,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit){
 ModalBottomSheet(onDismissRequest=onDismiss,containerColor=Color(0xF21A202C),contentColor=Color(0xFFF2F4F8),shape=RoundedCornerShape(topStart=34.dp,topEnd=34.dp),dragHandle={Box(Modifier.padding(top=13.dp,bottom=9.dp).size(38.dp,4.dp).clip(CircleShape).background(Color(0xFF6D788F)))}){Column(Modifier.fillMaxWidth().padding(horizontal=24.dp).padding(bottom=26.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(title,fontSize=24.sp,fontWeight=FontWeight.SemiBold);content()}}
}
@Composable fun NexusSheet(onDismiss:()->Unit,onAdd:(NexusSource)->Unit){
 var name by remember{mutableStateOf("")};var url by remember{mutableStateOf("")};var kind by remember{mutableStateOf("catalog")}
 VesperSheet("Подключение источника",onDismiss){
 Text("Только свои или разрешённые каталоги. Для обычного HLS-видео используй прямую ссылку.",fontSize=13.sp,color=Color(0xFFC0C6D1))
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("catalog" to "JSON","m3u" to "M3U","website" to "Сайт").forEach{(k,t)->Pill(t,k==kind){kind=k}}}
 OutlinedTextField(name,{name=it},label={Text("Название")},shape=CircleShape,modifier=Modifier.fillMaxWidth(),singleLine=true)
 OutlinedTextField(url,{url=it},label={Text("HTTPS URL")},shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth(),singleLine=true)
 Button(onClick={onAdd(NexusSource(name.trim().ifBlank{"Источник"},url.trim(),kind))},enabled=Obsidian.classify(url.trim())==1,modifier=Modifier.fillMaxWidth().height(50.dp),shape=CircleShape){Text("Подключить")}
 }
}
