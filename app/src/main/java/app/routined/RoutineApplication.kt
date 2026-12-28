package app.routined

import android.app.Application
import android.content.res.Configuration

class RoutineApplication : Application() {
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshWidgets(this)
    }
}