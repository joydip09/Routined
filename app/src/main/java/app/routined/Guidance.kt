package app.routined

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class Tip(val message:String) {
    ROUTINE("Tap a class to change one date or the weekly series."),
    ATTENDANCE("Absent means the class took place. If it didn’t, choose More → Class was canceled."),
    COURSE("Open a course for attendance history, progress and private notes.")
}

internal fun routineTip(tips:Set<Tip>,unmarked:Boolean,upcoming:Boolean):Tip? = when {
    unmarked && Tip.ATTENDANCE in tips -> Tip.ATTENDANCE
    upcoming && Tip.ROUTINE in tips -> Tip.ROUTINE
    else -> null
}

internal fun scopeText(date:LocalDate?,days:List<Int>,editing:Boolean,replacing:Boolean):String {
    if(date!=null) {
        val day=date.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy",Locale.ENGLISH))
        return when {
            replacing -> "Only $day. This replaces the original session."
            editing -> "Only $day. Other dates stay unchanged."
            else -> "Only $day. An extra class doesn’t move an existing one."
        }
    }
    val names=days.sortedBy { it%7 }.map { it.dayName() }
    if(names.isEmpty()) return "Choose at least one weekday."
    val repeat=if(names.size==1) names.first() else names.dropLast(1).joinToString()+" and "+names.last()
    return (if(editing) "Weekly series · " else "")+"Every $repeat"
}

internal fun dayMessage(s:Schedule,date:LocalDate,empty:Boolean):Pair<String,String> = when {
    empty -> "No classes added yet" to "Add a class to see when and where to go next. You can create a course in the class form."
    date<s.start -> "Semester starts later" to "Your semester starts on ${s.start}."
    s.end?.let { date>it }==true -> "Semester ended" to "Last day: ${s.end}. Your attendance is still in Courses."
    s.onVacation(date) -> "Vacation" to "Classes resume after ${s.breakAt(date)?.endInclusive}. Personal reminders stay on."
    else -> "No classes on this date" to "Choose another day in Routine to see its classes."
}

internal fun accessSummary(enabled:Boolean,allowed:Boolean,exact:Boolean,wake:Boolean):String? = when {
    !enabled -> "Off"
    !allowed -> "Needs notification access"
    !exact && wake -> "Needs precise alarm access"
    !exact -> "May be delayed"
    else -> null
}
