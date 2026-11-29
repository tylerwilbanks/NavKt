package com.minutesock.navkt

/** Shared navigation mechanics; composed by a consumer-defined navigator facade. */
open class Navigator<D : NavigationDestination>(
    destinations: Iterable<D>,
    startDestination: D,
    private val backFallback: D? = null,
    startArgs: NavArg = startDestination.defaultArgs,
    configure: NavManagerBuilder<D>.() -> Unit = {},
) {
    private val registeredRoutes = destinations.map { it.route }
    private val navigation = navManager<D> {
        routes(registeredRoutes)
        startAt(startDestination, startArgs)
        configure()
    }

    init {
        require(backFallback == null || backFallback.route in registeredRoutes) {
            "Back fallback must be a registered destination"
        }
    }

    val state = navigation.state
    val changes = navigation.changes

    fun navigate(
        destination: D,
        args: NavArg = destination.defaultArgs,
        mode: NavigationMode = NavigationMode.Push,
        transition: NavigationTransition? = null,
    ): Boolean = when (mode) {
        NavigationMode.Push -> navigation.navigateTo(destination, args, transition)
        NavigationMode.Replace -> navigation.replaceWith(destination, args, transition)
        NavigationMode.Reset -> navigation.resetTo(destination, args, transition)
    }

    fun navigateTo(destination: D, args: NavArg = destination.defaultArgs, transition: NavigationTransition? = null): Boolean =
        navigation.navigateTo(destination, args, transition)

    fun replaceWith(destination: D, args: NavArg = destination.defaultArgs, transition: NavigationTransition? = null): Boolean =
        navigation.replaceWith(destination, args, transition)

    fun resetTo(destination: D, args: NavArg = destination.defaultArgs, transition: NavigationTransition? = null): Boolean =
        navigation.resetTo(destination, args, transition)

    /** Pop when possible; root fallback always uses its own default arguments. */
    fun navBack(transition: NavigationTransition? = null): Boolean =
        navigation.goBack(transition) || (backFallback?.let { navigation.resetTo(it, transition = transition) } ?: false)

    fun currentDestination(): D = state.value.destination
    fun currentEntry(): NavigationEntry<D> = state.value.entry
}
