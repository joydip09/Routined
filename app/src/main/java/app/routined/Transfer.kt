package app.routined

import java.time.*
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray

@Serializable data class Portable(val mode:String="System",val accent:String="System",val reminders:Boolean=true,
    val lead:Int=10,val alarm:Boolean=false,val minutes:Int=40,val vibrate:Boolean=true,val timeout:Int=3,
    val consumed:Set<String> = emptySet())
@Serializable data class Backup(val version:Int,val routine:Plan,val preferences:Portable)
@Serializable data class Archive(val version:Int,val routine:Plan,val preferences:Portable,val study:Study,val twelve:Boolean)

object Transfer {
    fun archive(value:Archive):String {
        val text=json.encodeToString(value)
        if(value.version!=2) return text
        val root=json.parseToJsonElement(text).jsonObject
        val study=root.getValue("study").jsonObject
        val rows=JsonArray(study.getValue("rows").jsonArray.map { JsonObject(it.jsonObject-"teacherIds"-"attribution") })
        return JsonObject(root+("study" to JsonObject(study-"minimum"-"carry"+("rows" to rows)))).toString()
    }
    fun readArchive(text:String):Archive {
        val tree=json.parseToJsonElement(text)
        if(tree.jsonObject["version"]?.jsonPrimitive?.content=="1") {
            val old=restore(text)
            return Archive(2,old.routine,old.preferences,Study(),false)
        }
        val data=json.decodeFromString<Archive>(text)
        require(data.version in 2..3 && tree==json.parseToJsonElement(archive(data))) { "Incomplete or unsupported backup" }
        restore(backup(Backup(1,data.routine,data.preferences)))
        data.study.validate(data.routine)
        if(data.version==2) {
            val rows=data.routine.resolveHistory(data.study.rows.map { it.copy(attribution=0) })
            return data.copy(study=data.study.copy(rows=rows))
        }
        return data
    }
    internal val json=Json { encodeDefaults=true }
    private const val fence="```routined-v2\n"
    fun backup(value:Backup)=json.encodeToString(value)
    fun restore(text:String):Backup {
        val b=json.decodeFromString<Backup>(text)
        require(b.version==1) { "Unsupported backup version" }
        // Backups always encode defaults. Missing lists or IDs must not silently regenerate.
        require(json.parseToJsonElement(text)==json.parseToJsonElement(backup(b))) { "Incomplete or inconsistent backup" }
        b.routine.schedule()
        with(b.preferences) {
            require(mode in setOf("System","Light","Dark") && accent in setOf("System","Ocean","Violet","Forest","Coral")) { "Invalid appearance" }
            require(lead in listOf(5,10,15,30) && minutes in listOf(30,40,50) && timeout in listOf(1,3,5)) { "Invalid alert settings" }
            consumed.forEach { it.asDate() }
        }
        return b
    }
    private fun publicCopy(p:Plan):Plan {
        val used=p.slots.flatMap { it.teachers }.toSet()
        return p.copy(teachers=p.teachers.filter { it.id in used }.map { Teacher(it.id,it.name,it.initial) },
            courses=p.courses.filter { c -> !c.archived || p.slots.any { it.course==c.id } },skips=p.skips.filterNot { it.personal })
    }
    fun share(plan:Plan):String {
        val p=publicCopy(plan);p.schedule()
        val names=p.courses.associate { it.id to it.label }
        return buildString {
            appendLine("# ${p.term.name.replace('\n',' ')}")
            appendLine("\n${p.term.start} · ${p.term.zone}\n")
            appendLine("| Day or date | Time | Course | Room |\n| --- | --- | --- | --- |")
            for(s in p.slots.sortedWith(compareBy({it.date},{it.day},{it.from}))) {
                val cells=listOf(s.date.ifBlank { DayOfWeek.of(s.day).name },"${s.from}–${s.until}",names.getValue(s.course),s.room)
                appendLine(cells.joinToString(" | ","| "," |") { it.replace("|","\\|").replace('\n',' ') })
            }
            appendLine("\nTimetable preview. Import the block below for exceptions, holidays and vacations.\n")
            append(fence);appendLine(json.encodeToString(p));appendLine("```")
        }
    }
    fun classic(plan:Plan):String {
        val p=publicCopy(plan); val t=p.term
        val unsupported="Use Markdown v2 for this routine. Classic requires codes, initials, rooms, at most one break and no replacements."
        require(p.breaks.size<=1 && p.slots.all { it.origin.isEmpty() && it.teachers.isNotEmpty() && it.room.isNotBlank() } &&
            p.courses.all { it.code.isNotBlank() } && p.teachers.all { it.initial.isNotBlank() } && p.skips.isEmpty()) { unsupported }
        val doc=buildString {
            fun row(vararg cells:String)=appendLine(cells.joinToString(" | ","| "," |") { it.replace("|","\\|") })
            appendLine("## Settings\n| Key | Value |\n| --- | --- |")
            row("version","1");row("timezone",t.zone);row("start",t.start)
            if(t.end.isNotBlank()) row("end",t.end)
            if(t.holidays.isNotEmpty()) row("holidays",t.holidays.joinToString { DayOfWeek.of(it).name })
            p.breaks.firstOrNull()?.let { row("vacation_start",it.start);row("vacation_end",it.end) }
            appendLine("\n## Courses\n| Code | Name |\n| --- | --- |")
            p.courses.forEach { row(it.code,it.name) }
            appendLine("\n## Faculty\n| Initial | Name |\n| --- | --- |")
            p.teachers.forEach { row(it.initial,it.name) }
            fun session(s:Slot,vararg prefix:String) {
                val teachers=s.teachers.mapIndexed { i,id -> (if(i==0) "" else " ${s.joins.getOrNull(i-1) ?: '+'} ")+p.teachers.first { it.id==id }.initial }.joinToString("")
                row(*prefix,s.from,s.until,p.courses.first { it.id==s.course }.code,teachers,s.room)
            }
            appendLine("\n## Classes\n| Day | Start | End | Course | Lecturers | Location |\n| --- | --- | --- | --- | --- | --- |")
            p.slots.filter { it.date.isEmpty() }.forEach { session(it,DayOfWeek.of(it.day).name) }
            appendLine("\n## Changes\n| Date | Action | Start | End | Course | Lecturers | Location |\n| --- | --- | --- | --- | --- | --- | --- |")
            p.slots.filter { it.date.isNotEmpty() }.forEach { session(it,it.date,"makeup") }
        }
        val check=RoutineParser.parse(doc)
        val expected=p.schedule()
        require(check.classes==expected.classes.map { it.copy(slotId="") } && check.courses==expected.courses && check.faculty==expected.faculty &&
            check.overrides==expected.overrides.mapValues { e->e.value.map { it.copy(slotId="") } }) { unsupported }
        return doc
    }
    fun markdown(text:String):Plan {
        val md=text.replace("\r\n","\n")
        if(md.contains(fence)) {
            val data=md.substringAfter(fence)
            require(data.trimEnd().endsWith("\n```")) { "Incomplete timetable block" }
            val p=publicCopy(json.decodeFromString<Plan>(data.trimEnd().removeSuffix("\n```")))
            p.schedule();return p
        }
        var rows=listOf<Lesson>();var days=setOf<DayOfWeek>()
        val s=RoutineParser.parseLegacy(md) { raw,off -> rows=raw;days=off }
        val term=Term(name="Imported semester",zone=s.timezone.id,start=s.start.toString(),end=s.end?.toString().orEmpty(),holidays=days.map { it.value })
        val courses=s.courses.mapValues { Course(name=it.value,code=it.key) }
        val people=s.faculty.mapValues { Teacher(name=it.value,initial=it.key) }
        fun slot(l:Lesson,date:String="")=Slot(course=courses.getValue(l.course).id,day=l.day.value,from=l.start.toString(),until=l.end.toString(),
            room=l.location,teachers=l.lecturerIds.map { people.getValue(it).id },date=date,joins=l.joins)
        val weekly=rows.associateWith { slot(it) };val slots=weekly.values.toMutableList();val skips=mutableListOf<Skip>()
        for((day,changed) in s.overrides) {
            val regular=s.classes.filter { it.day==day.dayOfWeek }
            val added=(changed-regular.toSet()).toMutableList()
            for(old in regular-changed.toSet()) {
                val original=weekly.getValue(old).id
                val replacement=added.firstOrNull { it.start==old.start && it.course==old.course }
                if(replacement==null) skips.add(Skip(original,day.toString(),false))
                else {
                    added.remove(replacement)
                    slots.add(slot(replacement,day.toString()).copy(origin=original,original=day.toString()))
                }
            }
            added.forEach { slots.add(slot(it,day.toString())) }
        }
        val p=Plan(term,courses.values.toList(),people.values.toList(),slots,listOfNotNull(s.vacation?.let { BreakPeriod(start=it.start.toString(),end=it.endInclusive.toString()) }),skips)
        val resolved=p.schedule()
        require(resolved.classes.map { it.copy(slotId="") }==s.classes && s.overrides.all { (d,l)->resolved.overrides[d].orEmpty().map { it.copy(slotId="") }==l || resolved.lessonsOn(d).map { it.copy(slotId="") }==s.lessonsOn(d) }) { "Conversion changed classes; import canceled" }
        return p
    }
}
