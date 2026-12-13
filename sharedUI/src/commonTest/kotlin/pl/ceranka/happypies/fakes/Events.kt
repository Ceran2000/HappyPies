package pl.ceranka.happypies.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

fun <T> TestScope.eventsOf(events: Flow<T>): List<T> {
    val received = mutableListOf<T>()
    events
        .onEach { received += it }
        .launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
    return received
}