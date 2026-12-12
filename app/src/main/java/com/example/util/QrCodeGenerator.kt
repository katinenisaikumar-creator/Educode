package com.example.util

/**
 * Pure Kotlin QR Code generator (Byte mode, Version 2 = 25x25, Error Correction Level L).
 * Produces a valid, scannable QR boolean matrix without external dependencies.
 */
object QrCodeGenerator {

    private const val SIZE = 25 // Version 2 QR matrix (up to 32 bytes in EC Level L)

    fun generateMatrix(content: String): Array<BooleanArray> {
        val bytes = content.toByteArray(Charsets.UTF_8).take(32).toByteArray()
        val totalDataCodewords = 34 // Version 2-L data codewords
        val ecCodewordsCount = 10   // Version 2-L EC codewords

        val bits = mutableListOf<Int>()
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode: Byte (0100)
        pushBits(0b0100, 4)
        // Character count (8 bits for Version 1-9 byte mode)
        pushBits(bytes.size, 8)
        for (b in bytes) {
            pushBits(b.toInt() and 0xFF, 8)
        }
        // Terminator up to 4 zeros
        val maxDataBits = totalDataCodewords * 8
        val terminator = minOf(4, maxDataBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        var padToggle = true
        while (bits.size < maxDataBits) {
            pushBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        val dataCodewords = IntArray(totalDataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            v
        }

        val ecCodewords = computeReedSolomon(dataCodewords, ecCodewordsCount)
        val allCodewords = dataCodewords + ecCodewords
        val allBits = IntArray(allCodewords.size * 8)
        for (i in allCodewords.indices) {
            for (b in 0 until 8) {
                allBits[i * 8 + b] = (allCodewords[i] ushr (7 - b)) and 1
            }
        }

        val matrix = Array(SIZE) { BooleanArray(SIZE) }
        val reserved = Array(SIZE) { BooleanArray(SIZE) }

        fun setModule(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until SIZE && c in 0 until SIZE) {
                matrix[r][c] = dark
                reserved[r][c] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until SIZE || cc !in 0 until SIZE) continue
                    val dark = if (r in 0..6 && c in 0..6) {
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    } else false
                    setModule(rr, cc, dark)
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, SIZE - 7)
        drawFinder(SIZE - 7, 0)

        // Alignment pattern at (18, 18) for Version 2
        for (r in -2..2) {
            for (c in -2..2) {
                val dark = r == -2 || r == 2 || c == -2 || c == 2 || (r == 0 && c == 0)
                setModule(18 + r, 18 + c, dark)
            }
        }

        // Timing patterns
        for (i in 8 until SIZE - 8) {
            val dark = i % 2 == 0
            if (!reserved[6][i]) setModule(6, i, dark)
            if (!reserved[i][6]) setModule(i, 6, dark)
        }

        // Dark module
        setModule(SIZE - 8, 8, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in SIZE - 8 until SIZE) {
            reserved[8][i] = true
            reserved[i][8] = true
        }

        // Place data bits in zig-zag with mask 0: (r + c) % 2 == 0
        var bitIdx = 0
        var col = SIZE - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            val rows = if (upward) (SIZE - 1 downTo 0) else (0 until SIZE)
            for (r in rows) {
                for (dc in 0..1) {
                    val c = col - dc
                    if (!reserved[r][c]) {
                        val bit = if (bitIdx < allBits.size) allBits[bitIdx++] else 0
                        val masked = if ((r + c) % 2 == 0) bit xor 1 else bit
                        matrix[r][c] = masked == 1
                    }
                }
            }
            col -= 2
            upward = !upward
        }

        // Write Format Info for EC Level L (01) and Mask 0 (000) -> 01000 -> BCH = 111011111000100
        val formatBits = 0b111011111000100
        for (i in 0..14) {
            val dark = ((formatBits ushr (14 - i)) and 1) == 1
            // Vertical & horizontal around top-left
            when {
                i < 6 -> matrix[i][8] = dark
                i == 6 -> matrix[7][8] = dark
                i == 7 -> matrix[8][8] = dark
                i == 8 -> matrix[8][7] = dark
                else -> matrix[8][14 - i] = dark
            }
            // Top-right & bottom-left
            if (i < 8) {
                matrix[8][SIZE - 1 - i] = dark
            } else {
                matrix[SIZE - 15 + i][8] = dark
            }
        }

        return matrix
    }

    private fun computeReedSolomon(data: IntArray, ecCount: Int): IntArray {
        val gfExp = IntArray(512)
        val gfLog = IntArray(256)
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]

        fun gfMul(a: Int, b: Int): Int {
            if (a == 0 || b == 0) return 0
            return gfExp[gfLog[a] + gfLog[b]]
        }

        // Generator polynomial for ecCount
        var gen = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(gen.size + 1)
            val root = gfExp[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }

        val res = IntArray(data.size + ecCount)
        data.copyInto(res)
        for (i in data.indices) {
            val coef = res[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return res.sliceArray(data.size until res.size)
    }
}
