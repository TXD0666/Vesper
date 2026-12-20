package io.vesper.cinema

// Full works from Wikimedia Commons. Keep the File page with each source.
// The device validates the media response before offering native playback.
internal object Commons {
    private const val root="https://upload.wikimedia.org/wikipedia/commons/"
    private fun movie(path:String,title:String,en:String,year:String,genre:String,minutes:Int,story:String,thumb:String,variants:String):CinemaEntry{
        val file=path.substringAfterLast('/')
        val poster=root+"thumb/"+path+"/"+thumb+file+".jpg"
        val streams=variants.split(",").map{res->
            when(res){
               "orig"->root+path
               "360"->root+"transcoded/"+path+"/"+file+".360p.mpeg4.mov"
               else->root+"transcoded/"+path+"/"+file+"."+res+"p.vp9.webm"
            }
        }
        return CinemaEntry("commons-"+year+"-"+cleanTitle(en),title,en,year,
            overview=story+" Немое кино.",source="Wikimedia Commons",poster=poster,backdrop=poster,
            genre=genre,runtime=minutes.toString()+" мин",streams=streams,
            page="https://commons.wikimedia.org/wiki/File:"+file)
    }
    val movies=listOf(
        movie("2/2d/Battleship_Potemkin_%281925%29.webm","Броненосец «Потёмкин»","Battleship Potemkin","1925","Драма, История",71,"Матросы поднимают восстание. В Одессе горожане выходят встречать корабль.","250px-","480,360,1080,orig"),
        movie("f/f5/%D0%A7%D0%B5%D0%BB%D0%BE%D0%B2%D0%B5%D0%BA_%D1%81_%D0%BA%D0%B8%D0%BD%D0%BE%D0%B0%D0%BF%D0%BF%D0%B0%D1%80%D0%B0%D1%82%D0%BE%D0%BC_%281929%29.webm","Человек с киноаппаратом","Man with a Movie Camera","1929","Документальный",67,"Город просыпается. С рассвета и до вечера кинокамера Дзиги Вертова следит за людьми, машинами и самой съёмочной группой.","250px-seek%3D100-","480,360,1080,orig"),
        movie("7/78/Nosferatu_%281922%29.webm","Носферату","Nosferatu","1922","Ужасы, Фэнтези",92,"Молодой агент по продаже недвижимости едет в замок графа Орлока. Его новый клиент собирается переселиться поближе к семье агента.","250px-seek%3D0-","480,360,1080,orig"),
        movie("d/d4/The_Gold_Rush.webm","Золотая лихорадка","The Gold Rush","1925","Комедия, Приключения",87,"Одинокий золотоискатель попадает в снежную бурю на Аляске. В хижине на краю пропасти ему предстоит проявить кулинарную изобретательность.","250px-seek%3D1-","480,360,1080,orig"),
        movie("9/95/Sherlock_Jr._%281924%29.webm","Шерлок-младший","Sherlock Jr.","1924","Комедия, Детектив, Фэнтези",44,"Киномеханик мечтает стать сыщиком. Уснув у проектора, он попадает внутрь фильма и берётся за расследование кражи.","250px-seek%3D2-","480,360,1080,orig"),
        movie("e/ea/The_Kid_%281921%29.webm","Малыш","The Kid","1921","Комедия, Драма",70,"Бродяга находит на улице младенца. Через несколько лет они уже вместе зарабатывают на жизнь в оконном деле.","250px-seek%3D5-","480,360,1080,orig"),
        movie("e/ef/Safety_Last%21_%281923%29_by_Fred_C._Newmeyer.webm","Наконец в безопасности!","Safety Last!","1923","Комедия, Боевик",74,"Сотрудник универмага придумывает рекламный трюк. По стечению обстоятельств карабкаться на небоскрёб придётся ему самому.","250px-seek%3D27-","480,360,orig,240"),
        movie("9/92/Steamboat_Bill_Jr._%281928%29_by_Charles_Riesner.webm","Пароходный Билл","Steamboat Bill, Jr.","1928","Комедия, Боевик",70,"Студент возвращается к отцу, капитану старого парохода. Семейный конфликт прерывает надвигающийся ураган.","250px-seek%3D4-","480,360,1080,orig"),
        movie("b/ba/Das_Cabinet_des_Dr._Caligari.webm","Кабинет доктора Калигари","The Cabinet of Dr. Caligari","1920","Ужасы, Детектив",75,"На ярмарке загадочный доктор показывает публике сомнамбулу, способного предсказывать будущее.","250px-seek%3D11-","480,360,1080,orig"),
        movie("6/6d/Le_Voyage_dans_la_Lune_%281902%29.webm","Путешествие на Луну","A Trip to the Moon","1902","Фантастика, Приключения",13,"Общество астрономов отправляет на Луну экспедицию. Там путешественников ждут гигантские грибы и воинственные селениты.","250px-seek%3D375-","480,360,1080,orig"),
        movie("b/b7/Our_Hospitality_%281923%29_by_Buster_Keaton_and_John_G._Blystone.webm","Наше гостеприимство","Our Hospitality","1923","Комедия, Приключения",74,"Вернувшись за наследством, Уилли оказывается за столом у кровных врагов. Пока он гость, обычаи запрещают им трогать его.","250px-seek%3D1-","480,1080,orig,240"),
        movie("3/32/The_Navigator_%281924%29_by_Donald_Crisp_and_Buster_Keaton.webm","Навигатор","The Navigator","1924","Комедия, Приключения",60,"Двое избалованных наследников остаются на огромном корабле без экипажа. Сначала им надо хотя бы приготовить завтрак.","250px-seek%3D26-","480,360,orig,240"),
        movie("4/46/Seven_Chances_%281925%29.webm","Семь шансов","Seven Chances","1925","Комедия, Мелодрама",57,"Джеймс получит огромное наследство, только если успеет жениться до семи вечера. До назначенного часа остаётся совсем немного времени.","250px-seek%3D3-","480,360,1080,orig"),
        movie("0/06/The_Circus_%281928%29_by_Charlie_Chaplin_%28restored_version%29.webm","Цирк","The Circus","1928","Комедия, Мелодрама",72,"Спасаясь от погони, Бродяга случайно выбегает на манеж и становится любимцем публики.","250px-seek%3D1-","480,360,1080,orig"),
        movie("2/2e/The_Lost_World_%281925%29.webm","Затерянный мир","The Lost World","1925","Фантастика, Приключения",103,"На изолированном плато в Южной Америке экспедиция профессора Челленджера встречает живых динозавров.","250px-","480,360,1080,orig"),
        movie("b/b0/1927._%D0%9E%D0%BA%D1%82%D1%8F%D0%B1%D1%80%D1%8C_%28%D0%AD%D0%B9%D0%B7%D0%B5%D0%BD%D1%88%D1%82%D0%B5%D0%B9%D0%BD%29.webm","Октябрь","October","1928","История, Драма",115,"Сергей Эйзенштейн и Григорий Александров воссоздают события 1917 года от падения монархии до штурма Зимнего дворца.","500px-","480,360,orig,240"),
    )
}
