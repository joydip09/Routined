package app.routined

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun PermissionOnboardingDialog(notificationsAllowed: Boolean, exactAllowed: Boolean,
                                        onNotifications: () -> Unit, onNotificationSettings: () -> Unit,
                                        onExactSettings: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set up alerts") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Alerts need notifications. Without precise alarm access, reminders may be delayed and the first class alarm cannot ring. You can set this up later in Settings.")
            Spacer(Modifier.height(8.dp))
            Text(if (notificationsAllowed) "Notifications: allowed" else "Notifications: not allowed")
            if (!notificationsAllowed) NavRow("Open notification settings",cue=Cue.EXTERNAL,click=onNotificationSettings)
            Text(if (exactAllowed) "Precise alarms: allowed" else "Precise alarms: not allowed")
        }
    }, confirmButton = {
        when {
            !notificationsAllowed -> TextButton(onClick = onNotifications) { Text("Allow notifications") }
            !exactAllowed -> TextButton(onClick = onExactSettings) { Text("Open alarm settings") }
            else -> TextButton(onClick = onDismiss) { Text("Done") }
        }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } })
}
