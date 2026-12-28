package app.routined

import org.junit.Assert.*
import org.junit.Test

class SyncRequestGateTest {
    @Test fun `current sync commits once requested`() {
        val gate = SyncRequestGate()
        val current = gate.start()
        var cache = "previous"
        assertTrue(gate.commitIfCurrent(current) { cache = "valid" })
        assertEquals("valid", cache)
    }

    @Test fun `invalidated sync cannot commit`() {
        val gate = SyncRequestGate()
        val token = gate.start()
        gate.invalidate()
        assertFalse(gate.isCurrent(token))
        assertFalse(gate.commitIfCurrent(token) { fail("obsolete request committed") })
    }

    @Test fun `older sync cannot replace the cache after a newer request`() {
        val gate = SyncRequestGate()
        val old = gate.start()
        gate.start()
        var cache = "last valid"
        assertFalse(gate.commitIfCurrent(old) { cache = "old source" })
        assertEquals("last valid", cache)
    }
}
