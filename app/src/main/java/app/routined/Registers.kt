package app.routined

internal data class Register(val id:String,val name:String,val totals:Totals,val next:Pair<String,String>?,val advice:Advice)

internal fun Progress.index(plan:Plan,minimum:Int):Map<String,List<Register>> {
    val names=plan.teachers.associateBy { it.id }
    val held=past.filterNot { it.canceled }.groupBy { it.course }
    val upcoming=next.keys.groupBy { it.first }
    return (held.keys+upcoming.keys).associateWith { course ->
        val rows=held[course].orEmpty()
        val uncertain=rows.any { it.attribution==2 }
        val ids=rows.flatMap { it.teacherIds }.toSet()+upcoming[course].orEmpty().map { it.second }
        ids.filter { it.isNotEmpty() }.map { id ->
            val totals=byTeacher(course,id)
            val event=next[course to id]
            val advice=if(uncertain) Advice(Risk.REVIEW,null,null,"Review teacher assignments","") else totals.advice(minimum,event!=null)
            val person=names.getValue(id)
            val name=if(person.initial.isBlank()) person.name else "${person.name} (${person.initial})"
            Register(id,name,totals,event,advice)
        }.sortedWith(compareBy({it.advice.risk},{it.next?.second ?: "~"},{it.name}))
    }
}
