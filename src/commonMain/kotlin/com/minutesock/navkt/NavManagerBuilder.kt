package com.minutesock.navkt

/** Defines a complete navigation graph before exposing its manager. */
class NavManagerBuilder<D : NavigationDestination> internal constructor() {
    private val registeredRoutes = linkedSetOf<String>()
    private val transitions = mutableMapOf<Pair<String, String>, NavigationTransition>()
    private var startEntry: NavigationEntry<D>? = null

    fun routes(routes: Iterable<String>) {
        routes.forEach { route ->
            require(route.isNotBlank()) { "A destination needs a route" }
            require(registeredRoutes.add(route)) { "Destination is already registered: $route" }
        }
    }

    fun startAt(destination: D, args: NavArg = destination.defaultArgs) {
        check(startEntry == null) { "A start destination has already been set" }
        startEntry = NavigationEntry(destination, args)
    }

    fun transition(from: D, to: D, transition: NavigationTransition) {
        transition(from.route, to.route, transition)
    }

    fun transition(fromRoute: String, toRoute: String, transition: NavigationTransition) {
        transitions[fromRoute to toRoute] = transition
    }

    internal fun build(): NavigationManager<D> {
        val start = checkNotNull(startEntry) { "A start destination is required" }
        require(start.destination.route in registeredRoutes) { "Destination is not registered: ${start.destination.route}" }
        transitions.keys.forEach { (from, to) ->
            require(from in registeredRoutes) { "Destination is not registered: $from" }
            require(to in registeredRoutes) { "Destination is not registered: $to" }
        }
        return NavigationManager(registeredRoutes.toSet(), transitions.toMap(), start.destination, start.args)
    }
}

internal fun <D : NavigationDestination> navManager(
    configure: NavManagerBuilder<D>.() -> Unit,
): NavigationManager<D> = NavManagerBuilder<D>().apply(configure).build()
