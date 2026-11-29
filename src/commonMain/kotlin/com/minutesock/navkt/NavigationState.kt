package com.minutesock.navkt

import kotlin.time.Duration

/** A hint for the UI. The navigation library does not play or wait for an animation. */
data class NavigationTransition(val name: String, val duration: Duration? = null) {
    init {
        require(name.isNotBlank()) { "A transition needs a name" }
        require(duration == null || duration >= Duration.ZERO) { "A transition duration cannot be negative" }
    }
}

enum class NavigationAction { Start, Push, Pop, Replace, Reset }

data class NavigationState<D : NavigationDestination>(
    val backStack: List<NavigationEntry<D>>,
    val action: NavigationAction,
    val transition: NavigationTransition?,
) {
    init {
        require(backStack.isNotEmpty()) { "The back stack cannot be empty" }
    }

    val entry: NavigationEntry<D> get() = backStack.last()
    val destination: D get() = entry.destination
    val args: NavArg get() = entry.args
    val canGoBack: Boolean get() = backStack.size > 1
}

