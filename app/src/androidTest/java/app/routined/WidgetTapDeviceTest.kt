package app.routined

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

internal fun awaitDetail(room: String,action:String="Done") {
    val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
    repeat(50) {
        val root=ui.rootInActiveWindow
        val labels=mutableSetOf<String>()
        fun visit(node:android.view.accessibility.AccessibilityNodeInfo) {
            node.text?.let { labels.add(it.toString()) }
            for (index in 0 until node.childCount) node.getChild(index)?.let(::visit)
        }
        root?.let(::visit)
        if (action in labels && room in labels) return
        if(it==49 && root?.packageName=="app.routined.integration") fail("Expected $action and $room in test UI: $labels")
        Thread.sleep(150)
    }
    fail("Expected a class sheet for $room")
}

@RunWith(AndroidJUnit4::class)
class WidgetTapDeviceTest {
    @Test fun bothWidgetTargetsOpenTheirOwnDatedSheet() = runBlocking {
        val inst=InstrumentationRegistry.getInstrumentation()
        val context=inst.targetContext
        require(context.packageName.endsWith(".integration"))
        val zone=listOf("UTC","Asia/Dhaka").map(ZoneId::of).first { ZonedDateTime.now(it).hour in 1..21 }
        val now=ZonedDateTime.now(zone).truncatedTo(ChronoUnit.MINUTES)
        val file=File(context.filesDir,"last-valid.md")
        val day=now.dayOfWeek
        file.writeText("""
            ## Settings
            | Key | Value |
            | --- | --- |
            | version | 1 |
            | timezone | $zone |
            | start | ${now.toLocalDate()} |
            ## Courses
            | Code | Name |
            | --- | --- |
            | EX | Example |
            ## Faculty
            | Initial | Name |
            | --- | --- |
            | T | Taylor |
            ## Classes
            | Day | Start | End | Course | Lecturers | Location |
            | --- | --- | --- | --- | --- | --- |
            | $day | ${now.minusMinutes(10).toLocalTime()} | ${now.plusMinutes(30).toLocalTime()} | EX | T | First Room |
            | $day | ${now.plusMinutes(30).toLocalTime()} | ${now.plusMinutes(60).toLocalTime()} | EX | T | Second Room |
        """.trimIndent())
        context.getSharedPreferences("MainActivity",0).edit().putBoolean("reminders_enabled",false).commit()
        PlannerStore.save(context,Transfer.markdown(file.readText()),0)
        file.delete()
        val activity=inst.startActivitySync(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            val remote=StandardRoutineWidget().compose(context,size=DpSize(350.dp,247.dp))
            val views=mutableListOf<View>()
            fun collect(v:View) {
                if(v.hasOnClickListeners()) views.add(v)
                if(v is ViewGroup) for(i in 0 until v.childCount) collect(v.getChildAt(i))
            }
            inst.runOnMainSync { collect(remote.apply(activity,android.widget.FrameLayout(activity))) }
            assertEquals(2,views.size)
            inst.runOnMainSync { views.first().performClick() }
            awaitDetail("First Room")
            inst.runOnMainSync { views.last().performClick() }
            awaitDetail("Second Room")
        } finally {
            inst.runOnMainSync { activity.finish() }
            file.delete()
            RoutineAlarmScheduler.reconcile(context,null)
            PlannerStore.db(context).clearAllTables()
        }
    }
}
