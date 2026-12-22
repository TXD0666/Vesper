package io.vesper.cinema
// Local bilingual discovery index. Entries are metadata, not media providers.
object RebornIndex {
 private fun e(id:String,ru:String,en:String,year:String,kind:String="Фильм")=CinemaEntry("index-"+id,ru,en,year,kind,source="VESPER · локальный индекс",page="https://www.themoviedb.org/"+(if(kind=="Сериал")"tv/" else "movie/")+id)
 val featured=listOf(
 e("157336","Интерстеллар","Interstellar","2014"),
 e("27205","Начало","Inception","2010"),
 e("693134","Дюна: Часть вторая","Dune: Part Two","2024"),
 e("438631","Дюна","Dune","2021"),
 e("335984","Бегущий по лезвию 2049","Blade Runner 2049","2017"),
 e("872585","Оппенгеймер","Oppenheimer","2023"),
 e("414906","Бэтмен","The Batman","2022"),
 e("577922","Довод","Tenet","2020"),
 e("329865","Прибытие","Arrival","2016"),
 e("286217","Марсианин","The Martian","2015"),
 e("155","Тёмный рыцарь","The Dark Knight","2008"),
 e("603","Матрица","The Matrix","1999"),
 e("550","Бойцовский клуб","Fight Club","1999"),
 e("807","Семь","Se7en","1995"),
 e("77","Помни","Memento","2000"),
 e("1124","Престиж","The Prestige","2006"),
 e("19995","Аватар","Avatar","2009"),
 e("10681","ВАЛЛ·И","WALL·E","2008","Мультфильм"),
 e("129","Унесённые призраками","Spirited Away","2001","Мультфильм"),
 e("9799","Форсаж","The Fast and the Furious","2001"),
 e("18785","Мальчишник в Вегасе","The Hangover","2009"),
 e("1429","Атака титанов","Attack on Titan","2013","Сериал"),
 e("1396","Во все тяжкие","Breaking Bad","2008","Сериал"),
 e("1402","Ходячие мертвецы","The Walking Dead","2010","Сериал"),
 e("70523","Тьма","Dark","2017","Сериал"),
 e("19885","Шерлок","Sherlock","2010","Сериал"),
 CinemaEntry("index-shelter26","Убежище","Shelter","2026",source="IMDb",page="https://www.imdb.com/title/tt32357218/")).map(Atlas::indexed)
 fun rank(e:CinemaEntry,q:String)=maxOf(Obsidian.score(q,e.title),Obsidian.score(q,e.original))
 fun find(q:String)=if(q.isBlank())featured else featured.filter{rank(it,q)>=60||it.year==q.trim()}.sortedByDescending{rank(it,q)}
}
