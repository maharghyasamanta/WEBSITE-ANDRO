package com.example.utils

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code generator (Byte mode, ECC Level M, automatic version 1..4).
 * Produces scannable QR matrices for table deep links without external dependencies.
 */
object QrCodeGenerator {
    data class QrMatrix(val size: Int, val modules: Array<BooleanArray>)

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignCenter: Int?
    )

    // Level M specs for versions 1..4 (single block)
    private val VERSIONS = listOf(
        VersionSpec(1, 21, 16, 10, null),
        VersionSpec(2, 25, 28, 16, 18),
        VersionSpec(3, 29, 44, 26, 22),
        VersionSpec(4, 33, 64, 36, 26)
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) GF_EXP[i] = GF_EXP[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else GF_EXP[GF_LOG[a] + GF_LOG[b]]

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(data.size + ecLen)
        data.copyInto(res)
        for (i in data.indices) {
            val factor = res[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return res.copyOfRange(data.size, res.size)
    }

    fun encode(text: String): QrMatrix {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = VERSIONS.firstOrNull { bytes.size + 2 <= it.dataCodewords } ?: VERSIONS.last()
        val payload = bytes.take(spec.dataCodewords - 2)

        val bits = ArrayList<Boolean>(spec.dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (b in count - 1 downTo 0) bits.add(((value shr b) and 1) == 1)
        }

        // Byte mode = 0100, 8-bit length (valid for versions 1..9)
        pushBits(0b0100, 4)
        pushBits(payload.size, 8)
        for (b in payload) pushBits(b.toInt() and 0xFF, 8)
        val maxBits = spec.dataCodewords * 8
        val termLen = minOf(4, maxBits - bits.size)
        pushBits(0, termLen)
        while (bits.size % 8 != 0) bits.add(false)

        var padIndex = 0
        while (bits.size < maxBits) {
            pushBits(if (padIndex % 2 == 0) 0xEC else 0x11, 8)
            padIndex++
        }

        val dataCw = IntArray(spec.dataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
            }
            v
        }
        val ecCw = rsEncode(dataCw, spec.ecCodewords)
        val allCw = dataCw + ecCw

        val n = spec.size
        val matrix = Array(n) { BooleanArray(n) }
        val reserved = Array(n) { BooleanArray(n) }

        fun setModule(r: Int, c: Int, dark: Boolean, lock: Boolean = true) {
            if (r in 0 until n && c in 0 until n) {
                matrix[r][c] = dark
                if (lock) reserved[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until n || cc !in 0 until n) continue
                    val dark = r in 0..6 && c in 0..6 && (
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                        )
                    setModule(rr, cc, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        spec.alignCenter?.let { center ->
            for (r in -2..2) {
                for (c in -2..2) {
                    val dark = kotlin.math.abs(r) == 2 || kotlin.math.abs(c) == 2 || (r == 0 && c == 0)
                    setModule(center + r, center + c, dark)
                }
            }
        }

        for (i in 8 until n - 8) {
            val dark = i % 2 == 0
            if (!reserved[6][i]) setModule(6, i, dark)
            if (!reserved[i][6]) setModule(i, 6, dark)
        }
        setModule(n - 8, 8, true)

        // Reserve format info strips
        for (i in 0..8) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in 0 until 8) {
            reserved[8][n - 1 - i] = true
            reserved[n - 1 - i][8] = true
        }

        // Place data bits (mask 0: (r + c) % 2 == 0)
        var cwIdx = 0
        var bitIdx = 7
        var up = true
        var col = n - 1
        while (col > 0) {
            if (col == 6) col--
            val rows = if (up) (n - 1 downTo 0) else (0 until n)
            for (row in rows) {
                for (dx in 0..1) {
                    val c = col - dx
                    if (!reserved[row][c]) {
                        val rawBit = if (cwIdx < allCw.size) ((allCw[cwIdx] shr bitIdx) and 1) == 1 else false
                        val masked = rawBit xor ((row + c) % 2 == 0)
                        matrix[row][c] = masked
                        bitIdx--
                        if (bitIdx < 0) {
                            bitIdx = 7
                            cwIdx++
                        }
                    }
                }
            }
            up = !up
            col -= 2
        }

        // Format info: Level M (00), Mask 0 (000) -> 15-bit BCH + XOR 0x5412 = 0x5412? Let's compute exact 15-bit format.
        val formatBits = computeFormatBits(eccLevelM = 0, mask = 0)
        for (i in 0 until 15) {
            val bit = ((formatBits shr (14 - i)) and 1) == 1
            // Horizontal/vertical strips
            when {
                i < 6 -> matrix[8][i] = bit
                i == 6 -> matrix[8][7] = bit
                i == 7 -> matrix[8][8] = bit
                i == 8 -> matrix[7][8] = bit
                else -> matrix[14 - i][8] = bit
            }
            if (i < 8) {
                matrix[n - 1 - i][8] = bit
            } else {
                matrix[8][n - 15 + i] = bit
            }
        }

        return QrMatrix(n, matrix)
    }

    private fun computeFormatBits(eccLevelM: Int, mask: Int): Int {
        val data = (eccLevelM shl 3) or mask
        var rem = data shl 10
        val poly = 0b10100110111
        for (shift in 14 downTo 10) {
            if ((rem and (1 shl shift)) != 0) {
                rem = rem xor (poly shl (shift - 10))
            }
        }
        return ((data shl 10) or rem) xor 0b101010000010010
    }
}
