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
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set up class reminders") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Reminders need notification access. Precise alarms help deliver them on time; without it, Android may delay them. You can change both later in Settings.")
            Spacer(Modifier.height(8.dp))
            Text(if (notificationsAllowed) "Notifications: allowed" else "Notifications: not allowed")
            if (!notificationsAllowed) TextButton(onClick = onNotificationSettings) { Text("Open notification settings") }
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
