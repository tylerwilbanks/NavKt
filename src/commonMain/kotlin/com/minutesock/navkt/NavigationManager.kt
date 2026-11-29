package com.minutesock.navkt

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update

/** Owns navigation state after its routes and start destination have been configured. */
internal class NavigationManager<D : NavigationDestination> internal constructor(
    private val destinations: Set<String>,
    private val transitions: Map<Pair<String, String>, NavigationTransition>,
    startDestination: D,
    startArgs: NavArg = startDestination.defaultArgs,
) {
    private val mutableState = MutableStateFlow(
        NavigationState(listOf(NavigationEntry(startDestination, startArgs)), NavigationAction.Start, null),
    )
    val state: StateFlow<NavigationState<D>> = mutableState.asStateFlow()
    /** Navigation after startup. The initial destination is already present in [state]. */
    val changes: Flow<NavigationState<D>> = state.filter { it.action != NavigationAction.Start }

    /** Add a destination to the back stack. Returns false if it is already current. */
    fun navigateTo(
        destination: D,
        args: NavArg = destination.defaultArgs,
        transition: NavigationTransition? = null,
    ): Boolean {
        val entry = NavigationEntry(destination, args)
        return change(entry, NavigationAction.Push, transition) { it + entry }
    }

    /** Replace the current destination while retaining earlier back stack entries. */
    fun replaceWith(
        destination: D,
        args: NavArg = destination.defaultArgs,
        transition: NavigationTransition? = null,
    ): Boolean {
        val entry = NavigationEntry(destination, args)
        return change(entry, NavigationAction.Replace, transition) { it.dropLast(1) + entry }
    }

    /** Make a destination the only back stack entry. */
    fun resetTo(
        destination: D,
        args: NavArg = destination.defaultArgs,
        transition: NavigationTransition? = null,
    ): Boolean {
        val entry = NavigationEntry(destination, args)
        return change(entry, NavigationAction.Reset, transition) { listOf(entry) }
    }

    /** Return false at the root destination. */
    fun goBack(transition: NavigationTransition? = null): Boolean {
        var changed = false
        mutableState.update { value ->
            val current = value
            if (!current.canGoBack) {
                changed = false
                current
            } else {
                changed = true
                val destination = current.backStack[current.backStack.lastIndex - 1]
                NavigationState(
                    backStack = current.backStack.dropLast(1),
                    action = NavigationAction.Pop,
                    transition = transition ?: transitions[current.destination.route to destination.destination.route],
                )
            }
        }
        return changed
    }

    private fun change(
        entry: NavigationEntry<D>,
        action: NavigationAction,
        transition: NavigationTransition?,
        stack: (List<NavigationEntry<D>>) -> List<NavigationEntry<D>>,
    ): Boolean {
        requireDestinationRegistered(entry.destination)
        var changed = false
        mutableState.update { value ->
            val current = value
            if (current.entry == entry &&
                (action != NavigationAction.Reset || current.backStack.size == 1)
            ) {
                changed = false
                current
            } else {
                changed = true
                NavigationState(
                    backStack = stack(current.backStack),
                    action = action,
                    transition = transition ?: transitions[current.destination.route to entry.destination.route],
                )
            }
        }
        return changed
    }

    private fun requireDestinationRegistered(destination: D) {
        require(destination.route in destinations) { "Destination is not registered: ${destination.route}" }
    }
}
