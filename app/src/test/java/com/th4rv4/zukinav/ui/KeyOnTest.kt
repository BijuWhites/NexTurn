package com.th4rv4.zukinav.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyOnTest {

    @Test fun rangeIsGoneBeforeTheSweepStarts() {
        assertEquals(1f, KeyOn.rangeLeft(0f), 0f)
        for (i in 0..100) {
            val t = i / 100f
            assertTrue("t=$t", KeyOn.rangeLeft(t) == 0f || KeyOn.sweep(t) == 0f)
        }
    }

    @Test fun sweepsToTheEndAndBack() {
        val s = (0..200).map { KeyOn.sweep(it / 200f) }
        assertEquals(0f, s.first(), 0f)
        assertEquals(0f, s.last(), 0f)
        assertEquals(1f, s.max(), 0f)
        val top = s.indexOf(1f)
        assertTrue((1..top).all { s[it] >= s[it - 1] })
        assertTrue((s.lastIndexOf(1f) + 1 until s.size).all { s[it] <= s[it - 1] })
        // No jumps the eye would catch.
        assertTrue((1 until s.size).all { kotlin.math.abs(s[it] - s[it - 1]) < 0.04f })
    }

    @Test fun barsLightOneAfterAnother() {
        assertEquals(0f, KeyOn.bar(0f, 0, 6), 0f)
        assertEquals(1f, KeyOn.bar(0.5f, 2, 6), 0f)
        assertEquals(0f, KeyOn.bar(0.5f, 3, 6), 0f)
        assertEquals(1f, KeyOn.bar(1f, 5, 6), 0f)
    }
}
