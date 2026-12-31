package app.routined

import android.content.Context
import androidx.room.*
import kotlinx.serialization.encodeToString
import java.time.Instant
import java.util.concurrent.Callable

class Lists {
    @TypeConverter fun days(value:List<Int>)=Transfer.json.encodeToString(value)
    @TypeConverter fun decodeDays(value:String)=Transfer.json.decodeFromString<List<Int>>(value)
    @TypeConverter fun staff(value:List<String>)=Transfer.json.encodeToString(value)
    @TypeConverter fun decodeStaff(value:String)=Transfer.json.decodeFromString<List<String>>(value)
}
@Entity data class Revision(@PrimaryKey val singleton:Int=1,val number:Long,val pending:Boolean=true,val restore:String="",val step:Int=0)
@Entity data class StudyState(@PrimaryKey val singleton:Int=1,val through:Long,val twelve:Boolean,
    @ColumnInfo(defaultValue="60") val minimum:Int=60,@ColumnInfo(defaultValue="''") val carry:String="")
data class Saved(val plan:Plan,val revision:Revision,val study:Study=Study(),val twelve:Boolean=false)

@Dao abstract class PlannerDao {
    @Query("SELECT * FROM Past ORDER BY rowid") abstract fun past():List<Past>
    @Query("SELECT * FROM Memo ORDER BY rowid") abstract fun notes():List<Memo>
    @Query("SELECT * FROM StudyState LIMIT 1") abstract fun state():StudyState?
    @Insert(onConflict=OnConflictStrategy.REPLACE) abstract fun putRows(values:List<Past>)
    @Insert(onConflict=OnConflictStrategy.REPLACE) abstract fun putState(value:StudyState)
    @Insert abstract fun putNotes(values:List<Memo>)
    @Query("DELETE FROM Past") abstract fun clearPast()
    @Query("DELETE FROM Memo") abstract fun clearNotes()
    @Query("SELECT * FROM Revision LIMIT 1") abstract fun revision():Revision?
    @Query("SELECT * FROM Term LIMIT 1") abstract fun term():Term
    @Query("SELECT * FROM Course ORDER BY rowid") abstract fun courses():List<Course>
    @Query("SELECT * FROM Teacher ORDER BY rowid") abstract fun teachers():List<Teacher>
    @Query("SELECT * FROM Slot ORDER BY rowid") abstract fun slots():List<Slot>
    @Query("SELECT * FROM BreakPeriod ORDER BY rowid") abstract fun breaks():List<BreakPeriod>
    @Query("SELECT * FROM Skip ORDER BY rowid") abstract fun skips():List<Skip>
    @Insert abstract fun insert(value:Term)
    @Insert abstract fun addCourses(values:List<Course>)
    @Insert abstract fun addTeachers(values:List<Teacher>)
    @Insert abstract fun addSlots(values:List<Slot>)
    @Insert abstract fun addBreaks(values:List<BreakPeriod>)
    @Insert abstract fun addSkips(values:List<Skip>)
    @Insert(onConflict=OnConflictStrategy.REPLACE) abstract fun stamp(value:Revision)
    @Query("DELETE FROM Term") abstract fun clearTerm()
    @Query("DELETE FROM Course") abstract fun clearCourses()
    @Query("DELETE FROM Teacher") abstract fun clearTeachers()
    @Query("DELETE FROM Slot") abstract fun clearSlots()
    @Query("DELETE FROM BreakPeriod") abstract fun clearBreaks()
    @Query("DELETE FROM Skip") abstract fun clearSkips()
    @Transaction open fun load():Saved? {
        val rev=revision() ?: return null
        val state=state()
        val p=Plan(term(),courses(),teachers(),slots(),breaks(),skips())
        val raw=past()
        val history=p.resolveHistory(raw)
        if(history!==raw) putRows(history)
        val carry=state?.carry?.takeIf { it.isNotEmpty() }?.let { Transfer.json.decodeFromString<Past>(it) }
        return Saved(p,rev,Study(history,notes(),state?.through ?: Long.MIN_VALUE,state?.minimum ?: 60,carry),state?.twelve ?: false)
    }
}

@Database(entities=[Term::class,Course::class,Teacher::class,Slot::class,BreakPeriod::class,Skip::class,Revision::class,Past::class,Memo::class,StudyState::class],version=3,
    autoMigrations=[AutoMigration(from=1,to=2),AutoMigration(from=2,to=3)])
@TypeConverters(Lists::class)
abstract class PlannerDb:RoomDatabase() {
    abstract fun data():PlannerDao
    private fun storeStudy(p:Plan,s:Study,twelve:Boolean,previous:Study?)=with(data()) {
        s.validate(p)
        require(Transfer.json.encodeToString(s).length<=8_000_000) { "Personal records too large" }
        if(previous==null) clearPast()
        val old=previous?.rows?.associateBy { it.key() }.orEmpty()
        putRows(s.rows.filter { old[it.key()]!=it })
        if(previous?.notes!=s.notes) { clearNotes();putNotes(s.notes) }
        putState(StudyState(through=s.through,twelve=twelve,minimum=s.minimum,carry=s.carry?.let { Transfer.json.encodeToString(it) }.orEmpty()))
    }
    fun changeStudy(before:Saved,value:Study,twelve:Boolean=before.twelve):Saved = runInTransaction(Callable {
        val rev=requireNotNull(data().revision())
        check(rev.number==before.revision.number) { "Routine changed. Reopen before saving." }
        storeStudy(before.plan,value,twelve,before.study)
        val alerts=before.study.notes!=value.notes || twelve!=before.twelve
        data().stamp(rev.copy(number=rev.number+1,pending=rev.pending || alerts))
        requireNotNull(data().load())
    })
    fun commit(p:Plan,expected:Long,restore:Portable?=null,step:Int=0,replacement:Study?=null,twelve:Boolean?=null,minimum:Int?=null):Saved {
        p.schedule()
        require(Transfer.json.encodeToString(p).toByteArray().size<=2_000_000) { "Routine is too large" }
        return runInTransaction(Callable {
            with(data()) {
                check((revision()?.number ?: 0L)==expected) { "Routine changed. Reopen before saving." }
                val before=load()
                val old=before?.takeIf { it.plan.term.id==p.term.id && replacement==null }
                val study=replacement ?: old?.let { prev ->
                    if(prev.revision.step!=0 || prev.plan==p) prev.study
                    else prev.plan.historyAfterEdit(p,prev.study,Instant.now())
                } ?: Study()
                storeStudy(p,study.copy(minimum=minimum ?: study.minimum),twelve ?: before?.twelve ?: false,old?.study)
                clearSkips();clearSlots();clearBreaks();clearCourses();clearTeachers();clearTerm()
                insert(p.term);addCourses(p.courses);addTeachers(p.teachers);addSlots(p.slots);addBreaks(p.breaks);addSkips(p.skips)
                stamp(Revision(number=expected+1,restore=restore?.let { Transfer.json.encodeToString(it) }.orEmpty(),step=step))
                requireNotNull(load()).also { check(it.plan==p) { "Storage verification failed" } }
            }
        })
    }
}

internal fun Context.settings()=getSharedPreferences("MainActivity",Context.MODE_PRIVATE)
internal fun Context.portable():Portable {
    val w=wakeOptions();val a=settings()
    return Portable(a.getString("appearance_mode",null)?:"System",a.getString("appearance_accent",null)?:"System",
        a.getBoolean("reminders_enabled",true),a.getInt("reminder_minutes",10),w.enabled,w.minutes,w.vibrate,w.timeout,w.consumed)
}
internal fun Context.applyPortable(p:Portable) {
    check(settings().edit().putString("appearance_mode",p.mode).putString("appearance_accent",p.accent)
        .putBoolean("reminders_enabled",p.reminders).putInt("reminder_minutes",p.lead).commit())
    check(wakePrefs().edit().putBoolean("enabled",p.alarm).putInt("minutes",p.minutes).putBoolean("vibrate",p.vibrate)
        .putInt("timeout",p.timeout).putStringSet("consumed",p.consumed).remove("snoozeCourse").remove("sound").commit())
}

internal object PlannerStore {
    private var instance:PlannerDb?=null
    @Volatile var latest:Schedule?=null
        private set
    @Synchronized fun db(c:Context):PlannerDb = instance ?: Room.databaseBuilder(c.applicationContext,PlannerDb::class.java,"routine.db").build().also { instance=it }
    @Synchronized fun load(c:Context):Saved? {
        val dao=db(c).data(); val saved=dao.load() ?: return null
        if(saved.revision.restore.isNotBlank()) {
            c.applyPortable(Transfer.json.decodeFromString(saved.revision.restore))
            dao.stamp(saved.revision.copy(restore=""))
        }
        latest=saved.plan.withHistory(saved.study,Instant.now())
        return saved.copy(revision=saved.revision.copy(restore=""))
    }
    @Synchronized fun schedule(c:Context):Schedule? {
        if(load(c)==null) latest=RoutineCache.read(c)?.display(c)
        return latest
    }
    fun save(c:Context,p:Plan,expected:Long,restore:Portable?=null,step:Int=0,replacement:Study?=null,twelve:Boolean?=null,minimum:Int?=null):Saved = synchronized(RoutineAlarmScheduler) {
        synchronized(this) {
            db(c).commit(p,expected,restore,step,replacement,twelve,minimum)
            val saved=requireNotNull(load(c))
            RoutineAlarmScheduler.requestRebuild(c)
            saved
        }
    }
    fun migrate(c:Context,old:RoutineSnapshot):Pair<Plan,Int> {
        val p=Transfer.markdown(old.markdown); val s=p.schedule()
        val targets=old.targets(c)
        val mapped=targets.mapNotNull { target -> target.resolve(s)?.let { Skip(it.lesson.slotId,it.start.toLocalDate().toString()) } }
        val plan=p.copy(skips=p.skips+mapped)
        val legacy=old.display(c); val after=plan.schedule(); val now=Instant.now()
        require(ReminderPlanner.plan(legacy,now,10).map { it.startsAt }==ReminderPlanner.plan(after,now,10).map { it.startsAt } &&
            nextWake(legacy,now,c.wakeOptions())?.at==nextWake(after,now,c.wakeOptions())?.at) { "Alert comparison failed; previous routine retained" }
        return plan to (targets.size-mapped.size)
    }
}
