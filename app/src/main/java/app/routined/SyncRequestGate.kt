package app.routined

/** Serializes source selection with cache replacement so obsolete reads cannot commit. */
internal class SyncRequestGate {
    private var current = 0L
    @Synchronized fun start(): Long = ++current
    @Synchronized fun isCurrent(token: Long): Boolean = current == token
    @Synchronized fun commitIfCurrent(token: Long, commit: () -> Unit): Boolean {
        if (current != token) return false
        commit()
        return true
    }
    @Synchronized fun invalidate() { current++ }
}
