package com.minutesock.navkt

/** Install once on the owning lifecycle thread, before consumers access the navigator. */
class NavigatorHost<N : Any> : NavigatorProvider<N> {
    private var active: N? = null
    override val navigator: N
        get() = checkNotNull(active) { "Navigation has not started" }

    override fun install(create: () -> N): N {
        check(active == null) { "Navigation has already started" }
        return create().also { active = it }
    }
}
