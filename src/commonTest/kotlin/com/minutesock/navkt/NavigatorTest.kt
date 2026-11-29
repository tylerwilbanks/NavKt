package com.minutesock.navkt

import kotlin.test.*

class NavigatorTest {
    private data class Args(val value: Int = 0) : NavArg
    private data object WrongArgs : NavArg
    private enum class Dest(override val route: String, override val defaultArgs: NavArg = EmptyNavArg) : NavigationDestination {
        Menu("menu"), Detail("account/custom-route?view=detail", Args()),
    }

    @Test
    fun defaultsAndPerCallArgumentsRemainIndependent() {
        val navigator = Navigator(Dest.entries, Dest.Menu, Dest.Menu)
        assertSame(EmptyNavArg, navigator.state.value.args)
        navigator.navigate(Dest.Detail)
        assertEquals(Args(), navigator.state.value.args)
        navigator.navigate(Dest.Detail, Args(5))
        assertEquals(Args(5), navigator.state.value.args)
        assertFalse(navigator.navigate(Dest.Detail, Args(5)))
        assertTrue(navigator.navigate(Dest.Detail, Args(6)))
        assertEquals(Args(), Dest.Detail.defaultArgs)
        navigator.navBack()
        assertEquals(NavigationEntry(Dest.Detail, Args(5)), navigator.currentEntry())
    }

    @Test
    fun wrongArgumentsNeverChangeStateForAnyOperation() {
        val navigator = Navigator(Dest.entries, Dest.Menu)
        val before = navigator.state.value
        val invalid = listOf<() -> Any>(
            { navigator.navigate(Dest.Detail, EmptyNavArg) },
            { navigator.navigateTo(Dest.Menu, Args(1)) },
            { navigator.replaceWith(Dest.Detail, WrongArgs) },
            { navigator.resetTo(Dest.Detail, EmptyNavArg) },
        )
        invalid.forEach {
            assertFailsWith<IllegalArgumentException> { it() }
            assertSame(before, navigator.state.value)
        }
        assertFailsWith<IllegalArgumentException> { Navigator(Dest.entries, Dest.Detail, startArgs = EmptyNavArg) }
        assertFailsWith<IllegalArgumentException> { NavigationEntry(Dest.Detail).copy(args = WrongArgs) }
    }

    @Test
    fun initialArgumentsAndRootFallbackDefaultsAreValidated() {
        val navigator = Navigator(Dest.entries, Dest.Detail, Dest.Menu, startArgs = Args(7))
        assertEquals(Args(7), navigator.state.value.args)
        navigator.navBack()
        assertEquals(NavigationEntry(Dest.Menu), navigator.currentEntry())
        assertFalse(navigator.navBack())
        assertFailsWith<IllegalArgumentException> { Navigator(listOf(Dest.Menu), Dest.Menu, Dest.Detail) }
    }

    @Test
    fun navigateDispatchesEveryModeAndPreservesEntryArgumentsAndTransitions() {
        for (mode in NavigationMode.entries) {
            val navigator = Navigator(Dest.entries, Dest.Menu)
            navigator.navigate(Dest.Detail, Args(1))
            val transition = NavigationTransition("slide")
            navigator.navigate(Dest.Detail, Args(2), mode, transition)
            val detail = NavigationEntry(Dest.Detail, Args(2))
            val expected = when (mode) {
                NavigationMode.Push -> listOf(NavigationEntry(Dest.Menu), NavigationEntry(Dest.Detail, Args(1)), detail)
                NavigationMode.Replace -> listOf(NavigationEntry(Dest.Menu), detail)
                NavigationMode.Reset -> listOf(detail)
            }
            assertEquals(expected, navigator.state.value.backStack)
            assertEquals(transition, navigator.state.value.transition)
        }
    }

    @Test
    fun resetCollapsesEqualCurrentEntryAndBackRestoresPriorPayload() {
        val navigator = Navigator(Dest.entries, Dest.Menu)
        navigator.navigate(Dest.Detail, Args(1))
        navigator.navigate(Dest.Detail, Args(2))
        navigator.replaceWith(Dest.Detail, Args(3))
        navigator.navBack()
        assertEquals(Args(1), navigator.state.value.args)
        assertTrue(navigator.resetTo(Dest.Detail, Args(1)))
        assertEquals(listOf(NavigationEntry(Dest.Detail, Args(1))), navigator.state.value.backStack)
    }

    @Test
    fun transitionsUseDestinationRoutesWhileBackRestoresArguments() {
        val forward = NavigationTransition("fade")
        val reverse = NavigationTransition("back")
        val navigator = Navigator(Dest.entries, Dest.Menu) {
            transition(Dest.Menu, Dest.Detail, forward)
            transition(Dest.Detail, Dest.Menu, reverse)
        }
        navigator.navigate(Dest.Detail, Args(7))
        assertEquals(forward, navigator.state.value.transition)
        navigator.navBack()
        assertEquals(reverse, navigator.state.value.transition)
        assertSame(EmptyNavArg, navigator.state.value.args)
    }

    @Test
    fun consumerDefinesEntireRouteWithoutFormattingConventions() {
        data class Destination(override val route: String) : NavigationDestination
        val destinations = listOf("home", "/settings/preferences", "urn:account:details", "https://example.test/view?tab=2").map(::Destination)
        val navigator = Navigator(destinations, destinations.first())
        destinations.drop(1).forEach { navigator.navigate(it) }
        assertEquals(destinations, navigator.state.value.backStack.map { it.destination })
    }

    @Test
    fun hostRequiresInstallationAndNeverRecreatesInstalledNavigator() {
        val provider: NavigatorProvider<Navigator<Dest>> = NavigatorHost()
        assertFailsWith<IllegalStateException> { provider.navigator }
        var creations = 0
        val navigator = provider.install { creations++; Navigator(Dest.entries, Dest.Menu) }
        assertSame(navigator, provider.navigator)
        assertFailsWith<IllegalStateException> { provider.install { creations++; Navigator(Dest.entries, Dest.Menu) } }
        assertEquals(1, creations)
    }

    @Test
    fun failedFactoryLeavesHostAvailableForInstallation() {
        val host = NavigatorHost<Navigator<Dest>>()
        assertFailsWith<IllegalArgumentException> { host.install { throw IllegalArgumentException("factory failure") } }
        host.install { Navigator(Dest.entries, Dest.Menu) }
        assertEquals(Dest.Menu, host.navigator.currentDestination())
    }
}
