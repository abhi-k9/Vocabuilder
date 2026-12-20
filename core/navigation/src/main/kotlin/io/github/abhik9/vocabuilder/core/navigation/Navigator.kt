package io.github.abhik9.vocabuilder.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Moves around a single back stack whose bottom entry is always the root screen. The other
 * top-level screens sit directly on top of it, so Back from them returns to the root, as users
 * expect.
 */
class Navigator(private val backStack: MutableList<NavKey>) {
    init {
        if (backStack.isEmpty()) backStack.add(ROOT)
    }

    val currentKey: NavKey get() = backStack.last()

    /** The top-level screen the user is in: the last top-level key on the stack. */
    val currentTopLevelKey: NavKey get() = backStack.last { isTopLevel(it) }

    fun navigate(key: NavKey) {
        if (key == currentKey) return
        if (isTopLevel(key)) {
            backStack.subList(1, backStack.size).clear()
        } else {
            // Related words can link back to one another. Reuse that entry and its saved state.
            val existing = backStack.indexOf(key)
            if (existing >= 0) {
                backStack.subList(existing + 1, backStack.size).clear()
                return
            }
        }
        if (key != ROOT) backStack.add(key)
    }

    /** Replaces the current screen, so Back skips it: used to go from one session to the next. */
    fun replace(key: NavKey) {
        if (currentKey == key) return
        goBack()
        navigate(key)
    }

    /** Returns false when there is nothing to go back to, so the caller can finish the app. */
    fun goBack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    companion object {
        /** The screen at the bottom of the back stack, where the app starts. */
        val ROOT: NavKey = HomeNavKey

        private val TOP_LEVEL: Set<NavKey> = setOf(HomeNavKey, DecksNavKey, WordsNavKey, SettingsNavKey)

        fun isTopLevel(key: NavKey): Boolean = key in TOP_LEVEL
    }
}
