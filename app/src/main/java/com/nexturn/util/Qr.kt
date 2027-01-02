package com.nexturn.util

import kotlin.math.abs

/**
 * A small QR code encoder for the share cards: byte mode, error correction
 * level L, versions 1 to 10 (up to 271 bytes of UTF-8). Pure Kotlin with no
 * Android imports, so the unit tests run it on the JVM.
 *
 * Follows ISO/IEC 18004: Reed-Solomon over GF(256) with polynomial 0x11D,
 * the eight data masks with the standard penalty rules, and both copies of
 * the format information. The version 7+ information blocks are included.
 */
object Qr {

    /** Text is longer than a version 10 code at level L can hold. */
    class TooLongException : IllegalArgumentException("Text is too long for a QR code up to version 10")

    /** Error-correction codewords per block at level L, versions 1..10. */
    private val ECC_L = intArrayOf(0, 7, 10, 15, 20, 26, 18, 20, 24, 30, 18)

    /**
     * Data codewords per block and how many such blocks, at level L.
     * Versions 1-5 have one block; 6-9 two equal ones; 10 two of 68 and two of 69.
     */
    private val BLOCKS_L: Array<List<Pair<Int, Int>>> = arrayOf(
        emptyList(),
        listOf(19 to 1),
        listOf(34 to 1),
        listOf(55 to 1),
        listOf(80 to 1),
        listOf(108 to 1),
        listOf(68 to 2),
        listOf(78 to 2),
        listOf(97 to 2),
        listOf(116 to 2),
        listOf(68 to 2, 69 to 2),
    )

    /** Centre positions of the alignment patterns per version; versions 1 and 2 have none. */
    private val ALIGN: Array<IntArray?> = arrayOf(
        null, null,
        intArrayOf(6, 18), intArrayOf(6, 22), intArrayOf(6, 26), intArrayOf(6, 30), intArrayOf(6, 34),
        intArrayOf(6, 22, 38), intArrayOf(6, 24, 42), intArrayOf(6, 26, 46), intArrayOf(6, 28, 50),
    )

    private const val MAX_VERSION = 10

    /** Data codewords a version holds at level L. */
    private fun dataCodewords(v: Int): Int = BLOCKS_L[v].sumOf { (data, count) -> data * count }

    /** Encodes [text] as UTF-8 and returns the modules, `[y][x]`, true meaning dark. */
    fun encode(text: String): Array<BooleanArray> = encode(text.toByteArray(Charsets.UTF_8))

    /** Encodes [payload] and returns the modules, `[y][x]`, true meaning dark. */
    fun encode(payload: ByteArray): Array<BooleanArray> {
        val version = chooseVersion(payload.size)
        val size = 17 + 4 * version
        val modules = Array(size) { BooleanArray(size) }
        val func = Array(size) { BooleanArray(size) }

        fun setf(x: Int, y: Int, dark: Boolean) {
            modules[y][x] = dark
            func[y][x] = true
        }

        fun finder(cx: Int, cy: Int) {
            for (dy in -4..4) for (dx in -4..4) {
                val x = cx + dx
                val y = cy + dy
                if (x in 0 until size && y in 0 until size) {
                    val d = maxOf(abs(dx), abs(dy))
                    setf(x, y, d != 2 && d != 4)
                }
            }
        }

        fun align(cx: Int, cy: Int) {
            for (dy in -2..2) for (dx in -2..2) {
                setf(cx + dx, cy + dy, maxOf(abs(dx), abs(dy)) != 1)
            }
        }

        // Timing patterns, then the three finders (each with its separator), then the alignment patterns.
        for (i in 0 until size) {
            setf(6, i, i % 2 == 0)
            setf(i, 6, i % 2 == 0)
        }
        finder(3, 3)
        finder(size - 4, 3)
        finder(3, size - 4)
        val alignPos = ALIGN[version]
        if (alignPos != null) {
            for (ay in alignPos) for (ax in alignPos) {
                // The three corners that already hold finders are skipped.
                if ((ax == 6 && ay == 6) || (ax == 6 && ay == size - 7) || (ax == size - 7 && ay == 6)) continue
                align(ax, ay)
            }
        }

        // Reserve the format information areas so the data never lands there.
        for (i in 0 until 9) {
            if (i != 6) {
                func[i][8] = true
                func[8][i] = true
            }
        }
        for (i in 0 until 8) {
            func[8][size - 1 - i] = true
            func[size - 1 - i][8] = true
        }
        // The dark module, always on.
        setf(8, size - 8, true)

        // Version information, versions 7 and up, in the two 6 x 3 blocks.
        if (version >= 7) {
            var rem = version
            repeat(12) { rem = (rem shl 1) xor ((rem shr 11) * 0x1F25) }
            val bits = (version shl 12) or rem
            for (i in 0 until 18) {
                val bit = (bits shr i) and 1 == 1
                val a = size - 11 + i % 3
                val b = i / 3
                setf(a, b, bit)
                setf(b, a, bit)
            }
        }

        // The codewords, most significant bit first, laid out in the two-column zigzag from the bottom right.
        val all = addEcc(encodeData(payload, version), version)
        val dataBits = BooleanArray(all.size * 8) { ((all[it / 8] shr (7 - it % 8)) and 1) == 1 }
        var idx = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5 // the vertical timing pattern column has no data
            val upward = ((right + 1) and 2) == 0
            for (vert in 0 until size) {
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!func[y][x] && idx < dataBits.size) {
                        modules[y][x] = dataBits[idx]
                        idx++
                    }
                }
            }
            right -= 2
        }

        // The format information, both copies: bit i at the standard positions.
        fun drawFormat(mask: Int) {
            val bits = formatBits(mask)
            val first = arrayOf(
                intArrayOf(8, 0), intArrayOf(8, 1), intArrayOf(8, 2), intArrayOf(8, 3), intArrayOf(8, 4),
                intArrayOf(8, 5), intArrayOf(8, 7), intArrayOf(8, 8), intArrayOf(7, 8), intArrayOf(5, 8),
                intArrayOf(4, 8), intArrayOf(3, 8), intArrayOf(2, 8), intArrayOf(1, 8), intArrayOf(0, 8),
            )
            val second = arrayOf(
                intArrayOf(size - 1, 8), intArrayOf(size - 2, 8), intArrayOf(size - 3, 8), intArrayOf(size - 4, 8),
                intArrayOf(size - 5, 8), intArrayOf(size - 6, 8), intArrayOf(size - 7, 8), intArrayOf(size - 8, 8),
                intArrayOf(8, size - 7), intArrayOf(8, size - 6), intArrayOf(8, size - 5), intArrayOf(8, size - 4),
                intArrayOf(8, size - 3), intArrayOf(8, size - 2), intArrayOf(8, size - 1),
            )
            for (i in 0 until 15) {
                val dark = (bits shr i) and 1 == 1
                modules[first[i][1]][first[i][0]] = dark
                modules[second[i][1]][second[i][0]] = dark
            }
        }

        fun applyMask(mask: Int) {
            for (y in 0 until size) for (x in 0 until size) {
                if (!func[y][x] && maskAt(mask, x, y)) modules[y][x] = !modules[y][x]
            }
        }

        // Try every mask, keep the one with the lowest penalty (lower is cleaner to scan).
        var best = 0
        var bestPenalty = Int.MAX_VALUE
        for (m in 0 until 8) {
            applyMask(m)
            drawFormat(m)
            val p = penalty(modules)
            applyMask(m)
            if (p < bestPenalty) {
                bestPenalty = p
                best = m
            }
        }
        applyMask(best)
        drawFormat(best)
        return modules
    }

    /** The smallest version 1..10 that holds the header and [length] bytes. */
    private fun chooseVersion(length: Int): Int {
        for (v in 1..MAX_VERSION) {
            val headerBits = 4 + (if (v <= 9) 8 else 16)
            if (headerBits + 8 * length <= dataCodewords(v) * 8) return v
        }
        throw TooLongException()
    }

    /** The data codewords: byte-mode header, the bytes, terminator, padding to a byte, then 0xEC / 0x11. */
    private fun encodeData(payload: ByteArray, version: Int): IntArray {
        val capacity = dataCodewords(version) * 8
        val bits = BooleanArray(capacity)
        var n = 0
        fun put(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits[n++] = ((value shr i) and 1) == 1
        }
        put(0b0100, 4) // byte mode
        put(payload.size, if (version <= 9) 8 else 16)
        for (b in payload) put(b.toInt() and 0xFF, 8)
        put(0, minOf(4, capacity - n)) // terminator, or as much of it as fits
        put(0, (8 - n % 8) % 8)
        var pad = 0xEC
        while (n < capacity) {
            put(pad, 8)
            pad = pad xor (0xEC xor 0x11)
        }
        return IntArray(capacity / 8) { i ->
            var v = 0
            for (j in 0 until 8) v = (v shl 1) or (if (bits[i * 8 + j]) 1 else 0)
            v
        }
    }

    /** Splits the data into blocks, adds the Reed-Solomon codewords, and interleaves them. */
    private fun addEcc(data: IntArray, version: Int): IntArray {
        val eccLen = ECC_L[version]
        val divisor = rsDivisor(eccLen)
        val blocks = ArrayList<Pair<IntArray, IntArray>>()
        var k = 0
        for ((dataLen, count) in BLOCKS_L[version]) {
            repeat(count) {
                val block = data.copyOfRange(k, k + dataLen)
                k += dataLen
                blocks += block to rsRemainder(block, divisor)
            }
        }
        val out = IntArray(k + blocks.size * eccLen)
        var o = 0
        val maxData = blocks.maxOf { it.first.size }
        for (i in 0 until maxData) {
            for ((block, _) in blocks) {
                if (i < block.size) out[o++] = block[i]
            }
        }
        for (i in 0 until eccLen) {
            for ((_, ecc) in blocks) out[o++] = ecc[i]
        }
        return out
    }

    /** Multiplication in GF(256) modulo x^8 + x^4 + x^3 + x^2 + 1 (0x11D). */
    private fun gfMul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z shr 7) * 0x11D)
            z = z xor (((y shr i) and 1) * x)
        }
        return z and 0xFF
    }

    /** The generator polynomial for [degree] error-correction codewords, without the leading 1. */
    private fun rsDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in 0 until degree) {
                result[j] = gfMul(result[j], root)
                if (j + 1 < degree) result[j] = result[j] xor result[j + 1]
            }
            root = gfMul(root, 0x02)
        }
        return result
    }

    /** The remainder of [data] times x^degree by the generator; these become the error-correction codewords. */
    private fun rsRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in divisor.indices) result[i] = result[i] xor gfMul(divisor[i], factor)
        }
        return result
    }

    /** True when module (x, y) is flipped under [mask]; the eight standard patterns. */
    private fun maskAt(mask: Int, x: Int, y: Int): Boolean = when (mask) {
        0 -> (x + y) % 2 == 0
        1 -> y % 2 == 0
        2 -> x % 3 == 0
        3 -> (x + y) % 3 == 0
        4 -> (x / 3 + y / 2) % 2 == 0
        5 -> x * y % 2 + x * y % 3 == 0
        6 -> (x * y % 2 + x * y % 3) % 2 == 0
        else -> ((x + y) % 2 + x * y % 3) % 2 == 0
    }

    /** The 15 format bits for level L and [mask]: BCH(15, 5), then XOR with 0x5412. */
    private fun formatBits(mask: Int): Int {
        val data = (0b01 shl 3) or mask // level L is 01
        var rem = data
        repeat(10) { rem = (rem shl 1) xor ((rem shr 9) * 0x537) }
        return ((data shl 10) or rem) xor 0x5412
    }

    /**
     * The mask penalty score: runs of five or more, 2 x 2 blocks of one colour,
     * finder-like 1:1:3:1:1 patterns with four light modules beside them, and
     * how far the dark share is from half.
     */
    private fun penalty(mod: Array<BooleanArray>): Int {
        val size = mod.size
        var p = 0
        for (y in 0 until size) {
            var run = 1
            for (x in 1 until size) {
                if (mod[y][x] == mod[y][x - 1]) run++ else {
                    if (run >= 5) p += 3 + run - 5
                    run = 1
                }
            }
            if (run >= 5) p += 3 + run - 5
        }
        for (x in 0 until size) {
            var run = 1
            for (y in 1 until size) {
                if (mod[y][x] == mod[y - 1][x]) run++ else {
                    if (run >= 5) p += 3 + run - 5
                    run = 1
                }
            }
            if (run >= 5) p += 3 + run - 5
        }
        for (y in 0 until size - 1) for (x in 0 until size - 1) {
            val c = mod[y][x]
            if (c == mod[y][x + 1] && c == mod[y + 1][x] && c == mod[y + 1][x + 1]) p += 3
        }
        val pat1 = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
        val pat2 = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
        fun matches(seg: BooleanArray) = seg.contentEquals(pat1) || seg.contentEquals(pat2)
        for (y in 0 until size) for (x in 0..size - 11) {
            if (matches(BooleanArray(11) { mod[y][x + it] })) p += 40
        }
        for (x in 0 until size) for (y in 0..size - 11) {
            if (matches(BooleanArray(11) { mod[y + it][x] })) p += 40
        }
        var dark = 0
        for (row in mod) for (c in row) if (c) dark++
        val total = size * size
        p += abs(dark * 20 - total * 10) / total * 10
        return p
    }
}
