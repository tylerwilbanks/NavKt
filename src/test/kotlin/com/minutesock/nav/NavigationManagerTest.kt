package com.minutesock.nav

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class NavigationManagerTest {
    private enum class Screen(override val route: String) : NavigationDestination {
        Menu("menu"), Selection("selection"), World("world"),
    }

    private data class NumberDestination(val number: Int) : NavigationDestination {
        override val route: String = number.toString()
    }

    @Test
    fun navigationPublishesCurrentStateAndBackStack() {
        val navigation = navManager<Screen> {
            routes(Screen.entries.map { it.route })
            startAt(Screen.Menu)
        }

        assertEquals(Screen.Menu, navigation.state.value.destination)
        assertFalse(navigation.state.value.canGoBack)
        assertTrue(navigation.navigateTo(Screen.Selection))
        assertEquals(listOf(Screen.Menu, Screen.Selection), navigation.state.value.backStack.map { it.destination })
        assertEquals(NavigationAction.Push, navigation.state.value.action)
        assertFalse(navigation.navigateTo(Screen.Selection))
        assertTrue(navigation.goBack())
        assertEquals(Screen.Menu, navigation.state.value.destination)
        assertEquals(NavigationAction.Pop, navigation.state.value.action)
        assertFalse(navigation.goBack())
    }

    @Test
    fun transitionHintsAreSelectedByRouteAndCanBeOverridden() {
        val forward = NavigationTransition("slide", 250.milliseconds)
        val reverse = NavigationTransition("slide-back", 200.milliseconds)
        val navigation = navManager<Screen> {
            routes(Screen.entries.map { it.route })
            startAt(Screen.Menu)
            transition(Screen.Menu, Screen.Selection, forward)
            transition(Screen.Selection, Screen.Menu, reverse)
        }

        navigation.navigateTo(Screen.Selection)
        assertEquals(forward, navigation.state.value.transition)
        navigation.goBack()
        assertEquals(reverse, navigation.state.value.transition)
        navigation.navigateTo(Screen.Selection, transition = NavigationTransition("fade"))
        assertEquals("fade", navigation.state.value.transition?.name)
    }

    @Test
    fun replaceAndResetHaveDistinctBackStackBehavior() {
        val navigation = navManager<Screen> {
            routes(Screen.entries.map { it.route })
            startAt(Screen.Menu)
        }
        navigation.navigateTo(Screen.Selection)
        navigation.replaceWith(Screen.World)
        assertEquals(listOf(Screen.Menu, Screen.World), navigation.state.value.backStack.map { it.destination })
        assertEquals(NavigationAction.Replace, navigation.state.value.action)
        navigation.resetTo(Screen.Menu)
        assertEquals(listOf(Screen.Menu), navigation.state.value.backStack.map { it.destination })
        assertEquals(NavigationAction.Reset, navigation.state.value.action)
        navigation.navigateTo(Screen.Selection)
        navigation.navigateTo(Screen.Menu)
        assertTrue(navigation.resetTo(Screen.Menu))
        assertEquals(listOf(Screen.Menu), navigation.state.value.backStack.map { it.destination })
    }

    @Test
    fun incompleteGraphAndUnknownDestinationFailFast() {
        assertFailsWith<IllegalStateException> {
            navManager<Screen> { routes(listOf(Screen.Menu.route)) }
        }
        assertFailsWith<IllegalArgumentException> {
            navManager<Screen> {
                routes(listOf(Screen.Menu.route))
                startAt(Screen.World)
            }
        }
        val navigation = navManager<Screen> {
            routes(listOf(Screen.Menu.route))
            startAt(Screen.Menu)
        }
        assertFailsWith<IllegalArgumentException> { navigation.navigateTo(Screen.World) }
    }

    @Test
    fun concurrentNavigationKeepsEveryDistinctDestination() {
        val navigation = navManager<NumberDestination> {
            routes((0..100).map(Int::toString))
            startAt(NumberDestination(0))
        }
        val start = CountDownLatch(1)
        val workers = Executors.newFixedThreadPool(8)
        try {
            val results = (1..100).map { destination ->
                workers.submit<Boolean> {
                    start.await()
                    navigation.navigateTo(NumberDestination(destination))
                }
            }
            start.countDown()
            assertTrue(results.all { it.get(10, TimeUnit.SECONDS) })
            assertEquals(101, navigation.state.value.backStack.size)
            assertEquals((0..100).toSet(), navigation.state.value.backStack.map { it.destination.number }.toSet())
        } finally {
            workers.shutdownNow()
        }
    }

    @Test
    fun registeredRouteAcceptsDifferentTypedDestinationValues() {
        data class CharacterDestination(val characterId: Long) : NavigationDestination {
            override val route = "character"
        }

        val navigation = navManager<NavigationDestination> {
            routes(listOf(Screen.Menu.route, "character"))
            startAt(Screen.Menu)
        }
        navigation.navigateTo(CharacterDestination(42))

        val destination = navigation.state.value.destination as? CharacterDestination
        assertEquals(42L, destination?.characterId)
    }

    @Test
    fun changesExcludeTheInitialDestination() = runBlocking {
        val navigation = navManager<Screen> {
            routes(Screen.entries.map { it.route })
            startAt(Screen.Menu)
        }

        assertNull(withTimeoutOrNull(50) { navigation.changes.first() })
        navigation.navigateTo(Screen.Selection)
        assertEquals(Screen.Selection, navigation.changes.first().destination)
    }
}
