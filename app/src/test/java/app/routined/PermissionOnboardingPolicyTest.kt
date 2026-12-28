package app.routined

import org.junit.Assert.*
import org.junit.Test

class PermissionOnboardingPolicyTest {
    @Test fun `do not prompt when both permissions are already granted`() {
        assertFalse(PermissionOnboardingPolicy.shouldShow(true, true, false, true, true))
    }
    @Test fun `show when exact alarm access is missing`() {
        assertTrue(PermissionOnboardingPolicy.shouldShow(true, true, false, true, false))
    }
    @Test fun `do not prompt before choosing a routine`() {
        assertFalse(PermissionOnboardingPolicy.shouldShow(false, true, false, false, false))
    }
    @Test fun `do not prompt if reminders are disabled or the explanation was dismissed`() {
        assertFalse(PermissionOnboardingPolicy.shouldShow(true, false, false, false, false))
        assertFalse(PermissionOnboardingPolicy.shouldShow(true, true, true, false, false))
    }
    @Test fun `show once when a routine is selected and notification access is missing`() {
        assertTrue(PermissionOnboardingPolicy.shouldShow(true, true, false, false, true))
    }
}
