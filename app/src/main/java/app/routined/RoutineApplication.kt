package app.routined

import android.app.Application
import android.content.res.Configuration

class RoutineApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        kotlin.concurrent.thread(name = "routine-prefetch") {
            runCatching { if (PlannerStore.load(this)?.revision?.pending==true) RoutineAlarmScheduler.requestRebuild(this) }
        }
    }
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshWidgets(this)
    }
}