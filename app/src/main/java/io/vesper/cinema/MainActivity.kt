package io.vesper.cinema
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity:Activity(){
 private val bg=Color.rgb(6,7,10)
 private val panel=Color.rgb(16,17,22)
 private val ink=Color.rgb(246,246,247)
 private val dim=Color.rgb(196,197,202)
 private val mute=Color.rgb(150,152,159)
 private val accent=Color.rgb(168,185,219)
 private lateinit var library:Library
 private lateinit var body:LinearLayout
 private var screen="Главная"
 private var selected:String?=null
 private var favoritesOnly=false
 private var query=""
 private val tabs=listOf("Главная","Поиск","Библиотека","Настройки")
 private val demoUrl="https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
 override fun onCreate(state:Bundle?){super.onCreate(state);library=Library(this);screen=state?.getString("screen")?:"Главная";selected=state?.getString("selected");query=state?.getString("query")?:"";favoritesOnly=state?.getBoolean("favorites")?:false;render()}
 override fun onSaveInstanceState(out:Bundle){out.putString("screen",screen);out.putString("selected",selected);out.putString("query",query);out.putBoolean("favorites",favoritesOnly);super.onSaveInstanceState(out)}
 override fun onResume(){super.onResume();if(::library.isInitialized&&(screen!="Поиск"||selected!=null))render()}
 @Deprecated("Platform document picker")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode!=41||resultCode!=RESULT_OK)return;val uri=data?.data?:return
 if(!runCatching{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}.isSuccess){toast("Не удалось сохранить доступ к файлу");return}
 val name=runCatching{contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}}.getOrNull()?:"Локальное видео"
 library.upsert(Film(title=name,url=uri.toString(),note="Локальный файл"));favoritesOnly=false;switch("Библиотека")}
 private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
 private fun round(color:Int,radius:Int=16,stroke:Int=0)=GradientDrawable().apply{setColor(color);cornerRadius=dp(radius).toFloat();if(stroke!=0)setStroke(dp(1),stroke)}
 private fun label(s:String,size:Float=15f,color:Int=ink,bold:Boolean=false)=TextView(this).apply{text=s;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD)}
 private fun col()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
 private fun gap(parent:LinearLayout,n:Int){parent.addView(View(this),LinearLayout.LayoutParams(1,dp(n)))}
 private fun text(parent:LinearLayout,s:String,size:Float=15f,color:Int=ink,bold:Boolean=false){parent.addView(label(s,size,color,bold))}
 private fun button(s:String,primary:Boolean=false,action:()->Unit)=label(s,14f,if(primary)bg else ink,true).apply{gravity=Gravity.CENTER;minHeight=dp(48);setPadding(dp(13),dp(10),dp(13),dp(10));background=round(if(primary)accent else panel,14,if(primary)0 else Color.rgb(42,45,54));isClickable=true;isFocusable=true;setOnClickListener{action()}}
 private fun addButton(parent:LinearLayout,s:String,primary:Boolean=false,action:()->Unit){parent.addView(button(s,primary,action),LinearLayout.LayoutParams(-1,-2));gap(parent,9)}
 private fun section(s:String){gap(body,22);text(body,s,19f,ink,true);gap(body,10)}
 private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
 private fun switch(tab:String){screen=tab;selected=null;query="";render()}
 private fun render(){
 val root=col().apply{setBackgroundColor(bg)};setContentView(root)
 val header=row().apply{setPadding(dp(20),dp(12),dp(20),dp(10))}
 header.addView(label(if(selected==null)"▽" else "‹",31f,accent,true).apply{gravity=Gravity.CENTER;setOnClickListener{if(selected!=null){selected=null;render()}else switch("Главная")}},LinearLayout.LayoutParams(dp(42),dp(46)))
 val words=col().apply{text(this,"V E S P E R",17f,ink,true);text(this,"P E R S O N A L  C I N E M A",9f,mute)}
 header.addView(words,LinearLayout.LayoutParams(0,-2,1f));header.addView(button("+"){addMenu()},LinearLayout.LayoutParams(dp(48),dp(48)));root.addView(header)
 val scroll=ScrollView(this).apply{isVerticalScrollBarEnabled=false};body=col().apply{setPadding(dp(20),dp(8),dp(20),dp(24))};scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 val f=selected?.let(library::get)
 if(f!=null)details(f)else{selected=null;when(screen){"Поиск"->search();"Библиотека"->collection();"Настройки"->settings();else->home()}}
 val nav=row().apply{setBackgroundColor(panel);setPadding(dp(6),dp(5),dp(6),dp(7))}
 val symbols=listOf("⌂","⌕","▤","⚙")
 tabs.forEachIndexed{index,tab->val active=screen==tab&&selected==null
 val item=col().apply{gravity=Gravity.CENTER;minimumHeight=dp(56);if(active)background=round(Color.rgb(30,35,48),13);isClickable=true;isFocusable=true;contentDescription=tab;setOnClickListener{switch(tab)}}
 item.addView(label(symbols[index],23f,if(active)accent else mute,true).apply{gravity=Gravity.CENTER});item.addView(label(tab,10f,if(active)ink else dim).apply{gravity=Gravity.CENTER})
 nav.addView(item,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),0,dp(2),0)})};root.addView(nav)
 }
 private fun hero(parent:LinearLayout,title:String,subtitle:String){val frame=FrameLayout(this).apply{background=round(panel,20,Color.rgb(43,46,55));clipToOutline=true};frame.addView(Waves(),FrameLayout.LayoutParams(-1,-1));val stack=col().apply{setPadding(dp(20),dp(20),dp(20),dp(18));gravity=Gravity.BOTTOM;text(this,"V E S P E R  /  0.2.1",10f,accent,true);gap(this,12);text(this,title,26f,ink,true);gap(this,7);text(this,subtitle,14f,dim)};frame.addView(stack,FrameLayout.LayoutParams(-1,-1));parent.addView(frame,LinearLayout.LayoutParams(-1,dp(220)))}
 private fun home(){hero(body,"Кино без границ",NetworkStatus.describe(this));gap(body,12);addButton(body,"▷  Онлайн-источники",true){openSources()};addButton(body,"＋  Добавить видео"){addMenu()};val films=library.all();val recent=films.filter{it.lastPlayed>0}.sortedByDescending{it.lastPlayed};if(recent.isNotEmpty()){section("Продолжить просмотр");recent.take(4).forEach{card(body,it)}};section("Моя библиотека");if(films.isEmpty()){text(body,"Добавь файл с телефона или прямую HTTPS-ссылку на доступное видео.",15f,dim);gap(body,12);addButton(body,"Попробовать демо"){demo()}}else films.take(6).forEach{card(body,it)};gap(body,20);text(body,"POWERED BY OBSIDIAN ENGINE",10f,mute)}
 private fun collection(){text(body,"Библиотека",26f,ink,true);gap(body,10);val filter=row();filter.addView(button("Все",!favoritesOnly){favoritesOnly=false;render()},LinearLayout.LayoutParams(0,-2,1f));filter.addView(button("Избранное",favoritesOnly){favoritesOnly=true;render()},LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(8)});body.addView(filter);gap(body,14);val items=library.all().filter{!favoritesOnly||it.favorite};if(items.isEmpty())text(body,"Пока ничего нет.",15f,mute)else items.forEach{card(body,it)};gap(body,12);addButton(body,"Добавить видео",true){addMenu()}}
 private fun search(){text(body,"Поиск",26f,ink,true);gap(body,12);addButton(body,"Поиск в онлайн-источниках"){openSources()};val field=EditText(this).apply{hint="Название видео";setHintTextColor(mute);setTextColor(ink);textSize=16f;background=round(panel,14,Color.rgb(42,45,54));setPadding(dp(14),dp(12),dp(14),dp(12));setSingleLine(true);setText(query)};body.addView(field,LinearLayout.LayoutParams(-1,-2));gap(body,16);val results=col();body.addView(results)
 fun update(){results.removeAllViews();val items=library.all().filter{it.title.contains(query,true)||it.note.contains(query,true)};if(items.isEmpty())text(results,"Ничего не найдено в локальной библиотеке.",15f,mute)else items.forEach{card(results,it)}}
 field.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){query=s.toString();update()};override fun afterTextChanged(s:Editable?){} });update()}
 private fun card(parent:LinearLayout,f:Film){val item=row().apply{background=round(panel,15,Color.rgb(34,36,43));setPadding(dp(12),dp(12),dp(12),dp(12));isClickable=true;isFocusable=true;setOnClickListener{selected=f.id;render()}}
 val thumb=label("▷",28f,accent).apply{gravity=Gravity.CENTER;background=round(Color.rgb(35,40,52),12)};item.addView(thumb,LinearLayout.LayoutParams(dp(52),dp(66)));val info=col().apply{setPadding(dp(12),0,dp(8),0);text(this,f.title,16f,ink,true);text(this,if(f.lastPlayed>0)"Просмотрено: "+format(f.position) else f.note.ifBlank{"Видео по ссылке"},12f,mute);if(f.duration>0){gap(this,5);addView(ProgressBar(this@MainActivity,null,android.R.attr.progressBarStyleHorizontal).apply{max=1000;progress=(f.position.toDouble()/f.duration*1000).toInt().coerceIn(0,1000);progressTintList=android.content.res.ColorStateList.valueOf(accent)},LinearLayout.LayoutParams(-1,dp(5)))}}
 item.addView(info,LinearLayout.LayoutParams(0,-2,1f));item.addView(label(if(f.favorite)"★" else "›",21f,accent));parent.addView(item,LinearLayout.LayoutParams(-1,-2));gap(parent,8)}
 private fun details(f:Film){hero(body,f.title,f.note.ifBlank{"Пользовательский источник"});gap(body,14);addButton(body,if(f.position>0)"▷ Продолжить · "+format(f.position) else "▷ Смотреть",true){play(f,false)};if(f.position>0)addButton(body,"Начать сначала"){play(f,true)};addButton(body,if(f.favorite)"★ Убрать из избранного" else "☆ В избранное"){library.upsert(f.copy(favorite=!f.favorite));render()};section("Источник");text(body,if(Obsidian.classify(f.url)==2)"Локальный файл" else "Прямой HTTPS-поток",14f,dim);gap(body,12);addButton(body,"Удалить из библиотеки"){AlertDialog.Builder(this).setTitle("Удалить видео из библиотеки?").setMessage("Исходный файл не будет удалён.").setNegativeButton("Отмена",null).setPositiveButton("Удалить"){_,_->library.remove(f.id);selected=null;render()}.show()}}
 private fun settings(){text(body,"Настройки",26f,ink,true);gap(body,12);text(body,NetworkStatus.describe(this),13f,accent);gap(body,10);addButton(body,"Сеть и источники"){openSources()};addButton(body,"Добавить видео"){addMenu()};addButton(body,"Открыть сайт в браузере"){website()};section("Данные");text(body,"История и избранное хранятся на телефоне.",14f,dim);gap(body,10);addButton(body,"Очистить историю"){AlertDialog.Builder(this).setTitle("Очистить историю?").setNegativeButton("Отмена",null).setPositiveButton("Очистить"){_,_->library.clearHistory();render()}.show()};section("О приложении");text(body,"VESPER 0.2.1 · Eclipse",16f,ink,true);gap(body,6);text(body,if(Obsidian.nativeAvailable)"OBSIDIAN ENGINE · Rust JNI подключён" else "OBSIDIAN ENGINE · Android fallback",14f,accent);gap(body,8);text(body,"Media3 · локальные файлы и прямые HTTPS-потоки. Без телеметрии VESPER. Внешние источники могут получать сетевые данные.",13f,mute)}
 private fun openSources(){startActivity(Intent(this,SourcesActivity::class.java))}
 private fun addMenu(){AlertDialog.Builder(this).setTitle("Добавить источник").setItems(arrayOf("Файл с телефона","Прямая HTTPS-ссылка","Демонстрационное видео","Открыть сайт в браузере","Подключить онлайн-источник")){_,i->when(i){0->pick();1->addUrl();2->demo();3->website();4->openSources()}}.show()}
 private fun pick(){val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="video/*";addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)};try{startActivityForResult(intent,41)}catch(e:Exception){toast("Нет доступного проводника")}}
 private fun input(hintText:String,url:Boolean=false)=EditText(this).apply{hint=hintText;setSingleLine(true);if(url)inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI}
 private fun addUrl(){val form=col().apply{setPadding(dp(20),dp(8),dp(20),0)};val name=input("Название");val url=input("https://…/video.m3u8",true);form.addView(name);form.addView(url);val dialog=AlertDialog.Builder(this).setTitle("Прямое видео").setMessage("MP4, HLS, DASH. Не адрес страницы сайта.").setView(form).setNegativeButton("Отмена",null).setPositiveButton("Добавить",null).create();dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{val link=url.text.toString().trim();if(Obsidian.classify(link)!=1){url.error="Нужна корректная HTTPS-ссылка";return@setOnClickListener};library.upsert(Film(title=name.text.toString().trim().ifBlank{"Видео"},url=link,note="HTTPS"));dialog.dismiss();switch("Библиотека")}};dialog.show()}
 private fun website(){val url=input("https://example.org",true);val form=col().apply{setPadding(dp(20),dp(8),dp(20),0);addView(url)};val dialog=AlertDialog.Builder(this).setTitle("Открыть сайт").setMessage("Откроется внешний браузер.").setView(form).setNegativeButton("Отмена",null).setPositiveButton("Открыть",null).create();dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{val link=url.text.toString().trim();if(Obsidian.classify(link)!=1){url.error="Нужна HTTPS-ссылка";return@setOnClickListener};try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(link)));dialog.dismiss()}catch(e:Exception){toast("Не найден браузер")}}};dialog.show()}
 private fun demo(){val f=library.all().firstOrNull{it.url==demoUrl}?:Film(title="Big Buck Bunny",url=demoUrl,note="Демо · Blender Foundation").also(library::upsert);selected=f.id;render()}
 private fun play(f:Film,restart:Boolean){startActivity(Intent(this,PlayerActivity::class.java).putExtra("id",f.id).putExtra("restart",restart))}
 private fun format(ms:Long):String{val s=ms.coerceAtLeast(0)/1000;return if(s>=3600)"%d:%02d:%02d".format(s/3600,s/60%60,s%60)else "%d:%02d".format(s/60,s%60)}
 @Deprecated("Back navigation") override fun onBackPressed(){if(selected!=null){selected=null;render()}else if(screen!="Главная")switch("Главная")else super.onBackPressed()}
 private inner class Waves:View(this@MainActivity){private val paint=Paint(Paint.ANTI_ALIAS_FLAG);override fun onDraw(canvas:Canvas){super.onDraw(canvas);val w=width.toFloat();val h=height.toFloat();if(w<=0||h<=0)return;paint.style=Paint.Style.STROKE;paint.strokeWidth=dp(1)*.65f;for(i in 0..27){paint.color=Color.argb(12+i*2,168,185,219);val p=Path();p.moveTo(-w*.1f,h*(.22f+i*.014f));p.cubicTo(w*.25f,h*(-.45f+i*.03f),w*.52f,h*(.96f-i*.013f),w*1.1f,h*(.12f+i*.018f));canvas.drawPath(p,paint)};paint.style=Paint.Style.FILL;paint.shader=LinearGradient(0f,h*.12f,0f,h,intArrayOf(Color.TRANSPARENT,Color.argb(240,6,7,10)),null,Shader.TileMode.CLAMP);canvas.drawRect(0f,0f,w,h,paint);paint.shader=null}}
}
