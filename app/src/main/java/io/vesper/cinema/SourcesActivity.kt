package io.vesper.cinema

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.TextWatcher
import android.text.Editable
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import java.util.concurrent.Executors

object NetworkStatus {
 fun describe(context:Context):String {
  val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
  val caps=cm.getNetworkCapabilities(cm.activeNetwork) ?: return "Нет активного подключения"
  val type=when {caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN";caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi";caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Мобильная сеть";else->"Сеть"}
  return type + if(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) " · Интернет подтверждён Android" else " · Интернет не подтверждён Android"
 }
}

data class CatalogSource(val name:String,val url:String,val kind:String)
data class CatalogVideo(val title:String,val url:String,val note:String)
class SourcesActivity:Activity(){
 private val bg=Color.rgb(6,7,10)
 private val panel=Color.rgb(16,17,22)
 private val ink=Color.rgb(246,246,247)
 private val dim=Color.rgb(150,152,159)
 private val accent=Color.rgb(168,185,219)
 private val executor=Executors.newSingleThreadExecutor()
 private val prefs by lazy {getSharedPreferences("vesper_sources",MODE_PRIVATE)}
 private val library by lazy {Library(this)}
 private lateinit var body:LinearLayout
 private lateinit var status:TextView
 private lateinit var results:LinearLayout
 private lateinit var field:EditText
 private var items=emptyList<CatalogVideo>()
 private var generation=0
 private val sampleBase="https://storage.googleapis.com/gtv-videos-bucket/sample/"
 private val samples=listOf(CatalogVideo("Big Buck Bunny · HLS","https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8","Blender Foundation · Mux · адаптивный поток"),CatalogVideo("Big Buck Bunny",sampleBase+"BigBuckBunny.mp4","Blender Foundation · открытый фильм"),CatalogVideo("Elephants Dream",sampleBase+"ElephantsDream.mp4","Blender Foundation · открытый фильм"),CatalogVideo("Sintel",sampleBase+"Sintel.mp4","Blender Foundation · открытый фильм"),CatalogVideo("Tears of Steel",sampleBase+"TearsOfSteel.mp4","Blender Foundation · открытый фильм"))
 override fun onCreate(state:Bundle?){super.onCreate(state);items=samples;render()}
 override fun onResume(){super.onResume();if(::status.isInitialized)status.text=NetworkStatus.describe(this)}
 override fun onDestroy(){generation++;executor.shutdownNow();super.onDestroy()}
 private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
 private fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 private fun rounded(color:Int=panel)=GradientDrawable().apply{setColor(color);cornerRadius=dp(14).toFloat();setStroke(dp(1),Color.rgb(42,45,54))}
 private fun label(value:String,size:Float=15f,color:Int=ink,bold:Boolean=false)=TextView(this).apply{text=value;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD)}
 private fun gap(parent:LinearLayout,n:Int){parent.addView(View(this),LinearLayout.LayoutParams(1,dp(n)))}
 private fun heading(value:String){gap(body,22);body.addView(label(value,20f,ink,true));gap(body,10)}
 private fun button(parent:LinearLayout,value:String,primary:Boolean=false,action:()->Unit){parent.addView(label(value,14f,if(primary)bg else ink,true).apply{gravity=Gravity.CENTER;minHeight=dp(48);setPadding(dp(12),dp(10),dp(12),dp(10));background=rounded(if(primary)accent else panel);isClickable=true;isFocusable=true;setOnClickListener{action()}},LinearLayout.LayoutParams(-1,-2));gap(parent,8)}
 private fun saved():List<CatalogSource> = runCatching {val a=JSONArray(prefs.getString("list","[]")?:"[]");(0 until a.length()).map{val o=a.getJSONObject(it);CatalogSource(o.getString("name"),o.getString("url"),o.getString("kind"))}}.getOrDefault(emptyList())
 private fun save(sources:List<CatalogSource>){prefs.edit().putString("list",JSONArray().also{a->sources.forEach{a.put(JSONObject().put("name",it.name).put("url",it.url).put("kind",it.kind))}}.toString()).apply()}
 private fun render(){
 val root=col().apply{setBackgroundColor(bg)};setContentView(root)
 button(root,"‹   VESPER / ИСТОЧНИКИ"){finish()}
 val scroll=ScrollView(this);body=col().apply{setPadding(dp(20),dp(8),dp(20),dp(28))};scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 body.addView(label("Источники",28f,ink,true));gap(body,8)
 status=label(NetworkStatus.describe(this),13f,accent);body.addView(status);gap(body,12)
 button(body,"Проверить Google Video (MP4)"){probe(sampleBase+"BigBuckBunny.mp4",true)}
 button(body,"Проверить Mux (HLS)"){probe("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",true)}
 button(body,"＋ Подключить источник",true){addSource()}
 heading("Подключённые")
 button(body,"Открытые фильмы · встроенный список"){generation++;items=samples;refreshResults();status.text="Открытые фильмы · выбери видео для воспроизведения"}
 for(s in saved()){
 val box=col().apply{background=rounded();setPadding(dp(12),dp(12),dp(12),dp(4))}
 box.addView(label(s.name,16f,ink,true));box.addView(label(if(s.kind=="catalog")"HTTPS · JSON каталог" else "HTTPS · сайт",12f,dim));gap(box,8)
 button(box,if(s.kind=="catalog")"Загрузить каталог" else "Открыть в браузере"){if(s.kind=="catalog")load(s)else openSite(s.url)}
 button(box,"Проверить доступность"){probe(s.url,false)}
 button(box,"Удалить источник"){AlertDialog.Builder(this).setTitle("Удалить источник?").setNegativeButton("Отмена",null).setPositiveButton("Удалить"){_,_->generation++;save(saved().filterNot{it==s});items=samples;render()}.show()}
 body.addView(box);gap(body,8)
 }
 heading("Видео")
 field=EditText(this).apply{hint="Поиск в открытом каталоге";setSingleLine(true);setTextColor(ink);setHintTextColor(dim);background=rounded();setPadding(dp(14),dp(10),dp(14),dp(10))}
 body.addView(field);gap(body,12);results=col();body.addView(results)
 field.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){refreshResults()};override fun afterTextChanged(s:Editable?){} })
 refreshResults()
 }
 private fun refreshResults(){if(!::results.isInitialized)return;results.removeAllViews();val query=field.text.toString().trim();val visible=items.filter{it.title.contains(query,true)||it.note.contains(query,true)};if(visible.isEmpty())results.addView(label("Нет подходящих видео",14f,dim))
 for(v in visible.take(250)){val box=col().apply{background=rounded();setPadding(dp(12),dp(12),dp(12),dp(4))};box.addView(label(v.title,16f,ink,true));box.addView(label(v.note,12f,dim));gap(box,10);button(box,"▷ Смотреть",true){val f=store(v);startActivity(Intent(this,PlayerActivity::class.java).putExtra("id",f.id))};button(box,"Добавить в библиотеку"){store(v);Toast.makeText(this,"Добавлено",Toast.LENGTH_SHORT).show()};results.addView(box);gap(results,8)}
 }
 private fun store(v:CatalogVideo):Film=library.all().firstOrNull{it.url==v.url}?:Film(title=v.title,url=v.url,note=v.note).also(library::upsert)
 private fun openSite(url:String){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(e:Exception){status.text="Не найден браузер"}}
 private fun addSource(){
 val form=col().apply{setPadding(dp(18),dp(8),dp(18),0)}
 val name=EditText(this).apply{hint="Название";setSingleLine(true)}
 val url=EditText(this).apply{hint="https://…";setSingleLine(true);inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI}
 val type=Spinner(this).apply{adapter=ArrayAdapter(this@SourcesActivity,android.R.layout.simple_spinner_dropdown_item,listOf("JSON-каталог видео","Сайт (внешний браузер)"))}
 form.addView(name);form.addView(url);form.addView(type)
 val dialog=AlertDialog.Builder(this).setTitle("Подключить источник").setMessage("JSON: массив объектов title, url, note. Используй доступные тебе видео и официальные источники.").setView(form).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create()
 dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{val link=url.text.toString().trim();if(Obsidian.classify(link)!=1){url.error="Нужен корректный HTTPS-адрес";return@setOnClickListener};val s=CatalogSource(name.text.toString().trim().ifBlank{Uri.parse(link).host?:"Источник"},link,if(type.selectedItemPosition==0)"catalog" else "website");save(saved().filterNot{it.url==link&&it.kind==s.kind}+s);generation++;dialog.dismiss();render();if(s.kind=="catalog")load(s)}};dialog.show()
 }
 private fun connection(url:String,method:String):HttpURLConnection{
  require(Obsidian.classify(url)==1){"Нужен HTTPS"}
  return (URL(url).openConnection() as HttpURLConnection).apply{connectTimeout=10000;readTimeout=12000;instanceFollowRedirects=false;requestMethod=method;setRequestProperty("User-Agent","VESPER/0.2");setRequestProperty("Accept-Encoding","identity")}
 }
 private fun request(url:String,method:String,range:Boolean=false):HttpURLConnection{
  var current=url
  repeat(5){
   val c=connection(current,method)
   try{if(range)c.setRequestProperty("Range","bytes=0-0");val code=c.responseCode
    if(code in 300..399&&code!=304){val next=c.getHeaderField("Location")?:throw IllegalStateException("Нет адреса перенаправления");current=URL(URL(current),next).toString();c.disconnect();require(Obsidian.classify(current)==1){"Небезопасное перенаправление"}}
    else return c
   }catch(e:Exception){c.disconnect();throw e}
  }
  throw IllegalStateException("Слишком много перенаправлений")
 }
 private fun reason(e:Exception)=when(e){is UnknownHostException->"DNS: адрес не найден";is SocketTimeoutException->"Истекло время ожидания";is SSLException->"Ошибка защищённого соединения";else->e.message?.take(130)?:"Ошибка подключения"}
 private fun task(message:String,work:()->Unit){status.text=message;executor.execute{try{work()}catch(e:Exception){report("Ошибка · "+reason(e))}}}
 private fun report(message:String){runOnUiThread{if(!isFinishing&&!isDestroyed)status.text=message}}
 private fun probe(url:String,media:Boolean){task("Проверяем соединение…"){val c=request(url,if(media)"GET" else "HEAD",media);try{val code=c.responseCode;report(if(code in 200..299)"Соединение установлено · HTTP "+code else "Сервер ответил · HTTP "+code)}finally{c.disconnect()}}}
 private fun load(s:CatalogSource){val ticket=++generation;task("Загружаем "+s.name+"…"){
 val c=request(s.url,"GET")
 try{val code=c.responseCode;require(code in 200..299){"HTTP "+code};val bytes=java.io.ByteArrayOutputStream();c.inputStream.use{input->val buf=ByteArray(8192);while(true){val n=input.read(buf);if(n<0)break;require(bytes.size()+n<=2_000_000){"Каталог превышает 2 МБ"};bytes.write(buf,0,n)}}
 val raw=bytes.toString("UTF-8").trim();val a=if(raw.startsWith("["))JSONArray(raw)else JSONObject(raw).getJSONArray("videos")
 val list=(0 until minOf(a.length(),1000)).mapNotNull{i->val o=a.optJSONObject(i)?:return@mapNotNull null;val title=o.optString("title").trim();val url=o.optString("url").trim();if(title.isBlank()||Obsidian.classify(url)!=1)null else CatalogVideo(title.take(160),url,o.optString("note",s.name).take(300))}
 runOnUiThread{if(!isFinishing&&!isDestroyed&&ticket==generation){items=list;field.setText("");refreshResults();status.text="Каталог "+s.name+" · "+list.size+" видео"}}
 }finally{c.disconnect()}
 }}
}
