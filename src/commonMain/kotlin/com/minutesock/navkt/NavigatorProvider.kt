package com.minutesock.navkt

/** Delegate this interface from an app-owned engine node or another lifecycle adapter. */
interface NavigatorProvider<N : Any> {
    val navigator: N
    fun install(create: () -> N): N
}

