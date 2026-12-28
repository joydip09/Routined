package app.routined

internal object NotificationAccess {
    fun isUsable(appEnabled: Boolean, runtimeGranted: Boolean, channelBlocked: Boolean): Boolean =
        appEnabled && runtimeGranted && !channelBlocked
}
