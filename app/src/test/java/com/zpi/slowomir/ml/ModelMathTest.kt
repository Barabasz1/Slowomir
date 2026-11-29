package com.zpi.slowomir.ml

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelMathTest {

    @Test
    fun `softmax handles extreme logits and is invariant to offsets`() {
        val ordinary = softmax(floatArrayOf(0f, 2f, -3f))
        val shifted = softmax(floatArrayOf(10_000f, 10_002f, 9_997f))
        assertArrayEquals(ordinary, shifted, 0.00001f)
        assertEquals(1f, shifted.sum(), 0.00001f)
        assertTrue(shifted.all { it > 0f && it.isFinite() })
        assertEquals(1, argmax(shifted))
    }

    @Test
    fun `equal logits are uniformly distributed and argmax prefers the first class`() {
        val distribution = softmax(floatArrayOf(-10_000f, -10_000f, -10_000f))
        assertArrayEquals(floatArrayOf(1f / 3, 1f / 3, 1f / 3), distribution, 0.00001f)
        assertEquals(0, argmax(distribution))
        assertEquals(-1, argmax(floatArrayOf()))
    }
}
