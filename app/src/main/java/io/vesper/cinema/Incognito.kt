package io.vesper.cinema
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.*

@Composable internal fun Blind14(entries:List<CinemaEntry>,dismiss:()->Unit,play:(CinemaEntry)->Unit){
    val pool=remember{entries.distinctBy{it.stamp}.shuffled()}
    var index by remember{mutableIntStateOf(0)}
    val movie=pool.getOrNull(index)
    val focus=remember{FocusRequester()}
    AlertDialog(onDismissRequest=dismiss,containerColor=Color(0xff100c17),title={Text("I N C O G N I T O",color=lavender,fontWeight=FontWeight.Bold)},
        text={Column(verticalArrangement=Arrangement.spacedBy(14.dp)){
            if(movie==null)Text("В этой подборке больше нет вариантов.")
            else{
                Text(listOf(movie.genre.ifBlank{movie.kind},movie.year,movie.runtime,if(movie.rating!="")"★ "+movie.rating else "").filter{it.isNotBlank()}.joinToString("   ·   "),fontSize=17.sp)
                Text(listOf("Вы доверились алгоритму. Последствия обсудим после титров.","Название засекречено. Пульт у вас.","Кино выбрано. Свидетелей просим остаться.")[index%3])
                if(index+1<pool.size)OutlinedButton(onClick={index++}){Text("Другой вариант")}
            }
        }},confirmButton={if(movie!=null)Button(onClick={play(movie)},modifier=Modifier.focusRequester(focus)){
            Text("Смотреть вслепую")
            LaunchedEffect(Unit){withFrameNanos{};focus.requestFocus()}
        }},dismissButton={TextButton(onClick=dismiss){Text("Назад")}})
}
