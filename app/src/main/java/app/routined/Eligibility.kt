package app.routined

internal enum class Risk { SHORT, LOW, NEXT, REVIEW, OK }
internal data class Advice(val risk:Risk,val needed:Int?,val bestNeeded:Int?,val warning:String,val target:String)

// Round to tenths except when doing so would falsely reach a whole-number minimum.
internal fun percentText(n:Int,d:Int):String {
    if(d==0) return "—"
    val rounded=(1000L*n+d/2)/d
    val tenths=if(rounded%10==0L && rounded*d>1000L*n) rounded-1 else rounded
    return "${tenths/10}"+(if(tenths%10==0L) "" else ".${tenths%10}")+"%"
}
internal fun Totals.advice(minimum:Int,next:Boolean):Advice {
    require(minimum in 1..100)
    val t=minimum.toLong()
    val high=attended+unmarked
    val need=remaining?.let { (t*(held+it)+99)/100 }?.toInt()
    val needed=need?.let { maxOf(0,it-attended) }
    val best=need?.let { maxOf(0,it-high) }
    val risk=when {
        held==0 -> Risk.OK
        remaining!=null && requireNotNull(best)>remaining -> Risk.SHORT
        100L*high<t*held -> Risk.LOW
        next && 100L*high<t*(held+1) -> Risk.NEXT
        100L*attended<t*(held+if(next) 1 else 0) -> Risk.REVIEW
        else -> Risk.OK
    }
    val warning=when(risk) {
        Risk.SHORT -> if(remaining==0) "Below $minimum% · No more classes scheduled" else
            "Below $minimum% · At most ${percentText(high+remaining!!,held+remaining)} on this schedule"
        Risk.LOW -> "Attendance below $minimum%"
        Risk.NEXT -> if(unmarked==0) "One more miss: ${percentText(attended,held+1)}, below $minimum%" else "One more miss puts attendance below $minimum% even with all missing marks credited"
        Risk.REVIEW -> "Review unmarked classes to check the $minimum% minimum"
        Risk.OK -> ""
    }
    val target=when {
        remaining==null || remaining==0 || risk==Risk.SHORT -> ""
        best!=needed -> if(needed!!>remaining) "Review marks: you need at least $best of $remaining and may fall short." else "Need $best–$needed of $remaining depending on unmarked classes."
        needed==remaining -> "Attend all $remaining remaining to finish at or above $minimum%."
        needed==0 -> "Minimum met even without further attendance on this schedule."
        else -> "Attend at least $needed of $remaining remaining to finish at or above $minimum%."
    }
    return Advice(risk,needed,best,warning,target)
}
