package com.nexturn.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The QR encoder against a known-good reference matrix, plus the structural
 * rules a scanner relies on: finder patterns, timing lines, the dark module
 * and the size for each version.
 *
 * The reference matrix below was cross-checked two ways: an independent
 * encoder (ReportLab's qrcode) gives the same modules at the same mask, and
 * OpenCV's QR decoder reads the text back from the rendered code.
 */
class QrTest {

    private fun rows(m: Array<BooleanArray>) = m.map { row -> row.joinToString("") { if (it) "1" else "0" } }

    @Test fun allSizesFollowTheVersionRule() {
        // Version v is 17 + 4v modules wide; the capacity steps give v1..v10 sizes.
        // 200 bytes is 1616 bits of data: too big for v8 (level L holds 152 bytes), so it is a v9.
        val sizes = listOf(5, 20, 40, 60, 100, 120, 150, 200, 260)
        val expected = listOf(21, 25, 29, 33, 37, 41, 45, 53, 57)
        sizes.zip(expected).forEach { (len, size) ->
            val m = Qr.encode("x".repeat(len))
            assertEquals("length $len", size, m.size)
            assertTrue(m.all { it.size == size })
        }
    }

    @Test fun tooLongIsReported() {
        try {
            Qr.encode("x".repeat(272))
            fail("expected TooLongException")
        } catch (e: Qr.TooLongException) {
            // expected
        }
    }

    @Test fun finderPatternsSitInThreeCorners() {
        val m = Qr.encode("https://github.com/BijuWhites/NexTurn/releases")
        val n = m.size
        fun finderAt(ox: Int, oy: Int) {
            for (dy in 0 until 7) for (dx in 0 until 7) {
                val border = dx == 0 || dx == 6 || dy == 0 || dy == 6
                val centre = dx in 2..4 && dy in 2..4
                assertEquals("($ox,$oy)+($dx,$dy)", border || centre, m[oy + dy][ox + dx])
            }
        }
        finderAt(0, 0)
        finderAt(n - 7, 0)
        finderAt(0, n - 7)
    }

    @Test fun timingLinesAlternate() {
        val m = Qr.encode("https://github.com/BijuWhites/NexTurn/releases")
        val n = m.size
        for (i in 8 until n - 8) {
            assertEquals("row 6, col $i", i % 2 == 0, m[6][i])
            assertEquals("col 6, row $i", i % 2 == 0, m[i][6])
        }
    }

    @Test fun darkModuleIsAlwaysDark() {
        val m = Qr.encode("hello")
        assertTrue(m[m.size - 8][8])
    }

    @Test fun bothCopiesOfTheFormatInformationAgree() {
        val m = Qr.encode("https://github.com/BijuWhites/NexTurn/releases")
        val n = m.size
        // Bit i, top-left copy vs the copy split along the bottom-left and top-right.
        val first = arrayOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        )
        // (x, y) for each bit, as the encoder draws it: bit 0 lands on (n-1, 8) and the last on (8, n-1).
        val second = Array(15) { i ->
            if (i < 8) (n - 1 - i) to 8 else 8 to (n - 15 + i)
        }
        for (i in 0 until 15) {
            assertEquals("format bit $i", m[first[i].second][first[i].first], m[second[i].second][second[i].first])
        }
        // The 15 bits un-XOR to the 5-bit format: error level L (01) and a valid mask 0..7.
        val bits = (0 until 15).sumOf { i -> if (m[first[i].second][first[i].first]) 1 shl i else 0 } xor 0x5412
        val format = bits shr 10
        assertEquals("error level L", 0b01, format shr 3)
        // The five data bits are protected by a BCH(15, 5) remainder: recomputing it must reproduce the low 10 bits.
        var rem = format
        repeat(10) { rem = (rem shl 1) xor ((rem shr 9) * 0x537) }
        assertEquals(bits and 0x3FF, rem)
    }

    @Test fun matchesTheReferenceMatrixForAVersion3Code() {
        val expected = arrayOf(
        "11111110101011001001101111111",
        "10000010011111000110101000001",
        "10111010111001011010001011101",
        "10111010111011011001001011101",
        "10111010100111111111001011101",
        "10000010001100100111101000001",
        "11111110101010101010101111111",
        "00000000001010001110100000000",
        "11110010101110100110010011101",
        "00011101001010101111101110001",
        "01011111011111100100110100110",
        "11100001011001000000011010001",
        "10111011111011111100000001100",
        "01111100100110101000001000111",
        "11001011100101101001101000111",
        "10010001111100110001111110010",
        "11010110100001011011100011010",
        "01101100000000010010000101110",
        "10110110010000111000101110100",
        "00110000101000101100001110100",
        "01111111101010101110111111100",
        "00000000111100001010100011111",
        "11111110010110000111101011010",
        "10000010010011110010100011000",
        "10111010011011100100111110101",
        "10111010100010101111010111001",
        "10111010100011000100100100101",
        "10000010110110101000110101010",
        "11111110101111010001111000010"
        )
        assertEquals(expected.toList(), rows(Qr.encode("https://github.com/BijuWhites/NexTurn/releases")).toList())
    }
}
