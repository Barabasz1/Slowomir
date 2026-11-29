package com.zpi.slowomir.overlay.ui.common

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class FlowExtTest {

    @Test
    fun `emits the latest value once a burst quiets down`() = runTest {
        val output = mutableListOf<Pair<Long, String>>()
        flow {
            emit("first")
            delay(30.milliseconds)
            emit("latest")
            delay(100.milliseconds)
            emit("next burst")
            delay(100.milliseconds)
        }.settled(50.milliseconds, 200.milliseconds)
            .collect { output += currentTime to it }

        assertEquals(listOf(80L to "latest", 180L to "next burst"), output)
    }

    @Test
    fun `continuous updates still emit before upstream goes quiet`() = runTest {
        val output = mutableListOf<Pair<Long, Int>>()
        flow {
            for (i in 0..6) {
                emit(i)
                delay(30.milliseconds)
            }
        }.settled(50.milliseconds, 100.milliseconds)
            .collect { output += currentTime to it }

        assertEquals(listOf(100L to 3, 210L to 6), output)
    }

    @Test
    fun `upstream completion flushes pending value and empty flow stays empty`() = runTest {
        val output = mutableListOf<Pair<Long, Int>>()
        flow {
            emit(1)
            delay(10.milliseconds)
            emit(2)
        }.settled(50.milliseconds, 100.milliseconds)
            .collect { output += currentTime to it }

        assertEquals(listOf(10L to 2), output)
        assertEquals(emptyList<Int>(), emptyFlow<Int>().settled(50.milliseconds, 100.milliseconds).toList())
    }
}
