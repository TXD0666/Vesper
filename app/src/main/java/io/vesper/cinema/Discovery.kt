package io.vesper.cinema

internal val genres = mapOf("драма" to 18,"комедия" to 35,"мультфильм" to 16,
    "криминал" to 80,"детектив" to 9648,"документальный" to 99,"семейный" to 10751,
    "боевик" to 28,"триллер" to 53,"ужасы" to 27,"фантастика" to 878,"мелодрама" to 10749)

internal data class Discovery(val text:String,val year:String,val genre:Int?) {
    companion object {
        fun parse(input:String):Discovery {
            val words=input.trim().split(Regex("\\s+"))
            val year=words.last().takeIf{it.toIntOrNull() in 1888..(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)+2)}.orEmpty()
            val title=if(year.isEmpty()) input.trim() else words.dropLast(1).joinToString(" ")
            return Discovery(title,year,genres[title.lowercase()])
        }
    }
}

internal fun recentQueries(previous:List<String>, query:String) =
    (listOf(query.trim())+previous).filter{it.length>=2}.distinctBy{it.lowercase()}.take(12)

internal fun resumeEligible(position:Long,duration:Long) =
    position>0 && (duration<=0 || position<duration*0.98)

internal fun episodeAfter(current:String,candidate:String):Boolean {
    val pattern=Regex("""^(.+?)[ ._-]+s(\d{1,2})e(\d{1,3})(?:[ ._-].*)?$""",RegexOption.IGNORE_CASE)
    val a=pattern.matchEntire(current.trim())?.groupValues?:return false
    val b=pattern.matchEntire(candidate.trim())?.groupValues?:return false
    return a[1].equals(b[1],true)&&a[2].toInt()==b[2].toInt()&&a[3].toInt()+1==b[3].toInt()
}
