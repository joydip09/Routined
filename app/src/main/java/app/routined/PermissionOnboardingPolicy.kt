package app.routined

internal object PermissionOnboardingPolicy {
    fun shouldShow(sourceSelected: Boolean, remindersEnabled: Boolean, seen: Boolean, notificationsAllowed: Boolean, exactAllowed: Boolean): Boolean =
        sourceSelected && remindersEnabled && !seen && (!notificationsAllowed || !exactAllowed)
}
