package com.minutesock.navkt

/** Immutable payload values supplied by a consumer. */
interface NavArg

data object EmptyNavArg : NavArg

/** Consumer-defined route and default payload. No resource naming conventions are imposed. */
interface NavigationDestination {
    val route: String
    val defaultArgs: NavArg get() = EmptyNavArg
}

/** Arguments belong to a particular navigation call, never to mutable route definitions. */
data class NavigationEntry<D : NavigationDestination>(
    val destination: D,
    val args: NavArg = destination.defaultArgs,
) {
    init {
        require(args::class == destination.defaultArgs::class) {
            "Arguments for ${destination.route} must be ${destination.defaultArgs::class.simpleName}, got ${args::class.simpleName}"
        }
    }
}
