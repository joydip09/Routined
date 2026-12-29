package app.routined

import android.app.Application
import android.content.res.Configuration

class RoutineApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Overlap cache parsing with Activity creation, never wait for the document provider.
        kotlin.concurrent.thread(name = "routine-prefetch") { RoutineCache.read(this) }
    }
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshWidgets(this)
    }
}