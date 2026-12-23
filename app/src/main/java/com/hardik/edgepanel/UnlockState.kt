package com.hardik.edgepanel

/**
 * Remembers which locked apps were unlocked with the PIN and for how long.
 * A locked app stays unlocked for [WINDOW_MS] after the PIN is entered.
 */
object UnlockState {

    private const val WINDOW_MS = 5 * 60 * 1000L

    private val unlockedAt = HashMap<String, Long>()

    fun mark(pkg: String) {
        unlockedAt[pkg] = System.currentTimeMillis()
    }

    fun isUnlocked(pkg: String): Boolean {
        val at = unlockedAt[pkg] ?: return false
        if (System.currentTimeMillis() - at > WINDOW_MS) {
            unlockedAt.remove(pkg)
            return false
        }
        return true
    }

    fun clear() {
        unlockedAt.clear()
    }
}
