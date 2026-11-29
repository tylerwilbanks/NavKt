package com.minutesock.navkt

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NavigationConcurrencyTest {
    private data class NumberDestination(val number: Int) : NavigationDestination {
        override val route: String = number.toString()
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

}
