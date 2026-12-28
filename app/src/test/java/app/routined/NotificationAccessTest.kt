package app.routined

import org.junit.Assert.*
import org.junit.Test

class NotificationAccessTest {
    @Test fun `all granted before channel creation is usable`() {
        assertTrue(NotificationAccess.isUsable(appEnabled = true, runtimeGranted = true, channelBlocked = false))
    }
    @Test fun `disabled app notifications and denied runtime access are not usable`() {
        assertFalse(NotificationAccess.isUsable(appEnabled = false, runtimeGranted = true, channelBlocked = false))
        assertFalse(NotificationAccess.isUsable(appEnabled = true, runtimeGranted = false, channelBlocked = false))
    }
    @Test fun `a blocked reminder channel prevents usable notifications`() {
        assertFalse(NotificationAccess.isUsable(appEnabled = true, runtimeGranted = true, channelBlocked = true))
    }
}
