package com.example.core

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code Matrix Encoder (Byte mode UTF-8, ECC Level M, Versions 1..10).
 * Generates genuinely scannable QR codes offline and inside PDFs without external native dependencies.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val dataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val blocksGroup1: Int,
        val dataPerBlock1: Int,
        val blocksGroup2: Int = 0,
        val dataPerBlock2: Int = 0,
        val alignmentCenters: IntArray = intArrayOf()
    )

    // ECC Level M specs for versions 1..10
    private val VERSIONS = listOf(
        VersionSpec(1, 16, 10, 1, 16, alignmentCenters = intArrayOf()),
        VersionSpec(2, 28, 16, 1, 28, alignmentCenters = intArrayOf(6, 18)),
        VersionSpec(3, 44, 26, 1, 44, alignmentCenters = intArrayOf(6, 22)),
        VersionSpec(4, 64, 18, 2, 32, alignmentCenters = intArrayOf(6, 26)),
        VersionSpec(5, 86, 24, 2, 43, alignmentCenters = intArrayOf(6, 30)),
        VersionSpec(6, 108, 16, 4, 27, alignmentCenters = intArrayOf(6, 34)),
        VersionSpec(7, 124, 18, 4, 31, alignmentCenters = intArrayOf(6, 22, 38)),
        VersionSpec(8, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42)),
        VersionSpec(9, 182, 22, 3, 36, 2, 37, intArrayOf(6, 26, 46)),
        VersionSpec(10, 216, 26, 4, 43, 1, 44, intArrayOf(6, 28, 50))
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
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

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

    private fun rsComputeRemainder(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(ecLen)
        for (b in data) {
            val factor = b xor res[0]
            System.arraycopy(res, 1, res, 0, ecLen - 1)
            res[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                res[j] = res[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return res
    }

    fun encodeMatrix(content: String): Array<BooleanArray> {
        val payload = content.toByteArray(Charsets.UTF_8)
        val spec = VERSIONS.firstOrNull { v ->
            val charCountBits = if (v.version <= 9) 8 else 16
            val neededBits = 4 + charCountBits + payload.size * 8
            neededBits <= v.dataCodewords * 8
        } ?: VERSIONS.last()

        val maxBytes = (spec.dataCodewords * 8 - 4 - (if (spec.version <= 9) 8 else 16)) / 8
        val bytes = if (payload.size > maxBytes) payload.copyOf(maxBytes) else payload

        // Build bit buffer
        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        appendBits(0b0100, 4) // Byte mode
        appendBits(bytes.size, if (spec.version <= 9) 8 else 16)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)
        val capacityBits = spec.dataCodewords * 8
        val terminator = minOf(4, capacityBits - bits.size)
        appendBits(0, terminator)
        while (bits.size % 8 != 0) bits.add(0)
        var padIndex = 0
        while (bits.size < capacityBits) {
            appendBits(if (padIndex % 2 == 0) 0xEC else 0x11, 8)
            padIndex++
        }

        val dataCodewords = IntArray(spec.dataCodewords) { idx ->
            var v = 0
            for (bit in 0 until 8) {
                v = (v shl 1) or bits[idx * 8 + bit]
            }
            v
        }

        // Split into RS blocks & interleave
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        var offset = 0
        repeat(spec.blocksGroup1) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.dataPerBlock1)
            offset += spec.dataPerBlock1
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
        }
        repeat(spec.blocksGroup2) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.dataPerBlock2)
            offset += spec.dataPerBlock2
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, spec.ecCodewordsPerBlock))
        }

        val streamBits = ArrayList<Int>()
        val maxDataBlockLen = dataBlocks.maxOf { it.size }
        for (i in 0 until maxDataBlockLen) {
            for (b in dataBlocks) {
                if (i < b.size) {
                    for (bit in 7 downTo 0) streamBits.add((b[i] ushr bit) and 1)
                }
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in ecBlocks) {
                for (bit in 7 downTo 0) streamBits.add((b[i] ushr bit) and 1)
            }
        }

        val size = spec.version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y][x] = dark
                isFunc[y][x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        val dist = maxOf(abs(dx), abs(dy))
                        setFunc(x, y, dist != 2 && dist != 4)
                    }
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFunc(i, 6, i % 2 == 0)
            setFunc(6, i, i % 2 == 0)
        }

        // Dark module
        setFunc(8, size - 8, true)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                if ((cx == 6 && cy == 6) || (cx == 6 && cy == size - 7) || (cx == size - 7 && cy == 6)) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        setFunc(cx + dx, cy + dy, maxOf(abs(dx), abs(dy)) != 1)
                    }
                }
            }
        }

        // Reserve format info cells
        for (i in 0..8) {
            if (i != 6) {
                isFunc[8][i] = true
                isFunc[i][8] = true
            }
        }
        for (i in size - 8 until size) {
            isFunc[8][i] = true
            isFunc[i][8] = true
        }
        isFunc[8][size - 8] = true

        // Reserve version info for >= 7
        if (spec.version >= 7) {
            for (i in 0 until 6) {
                for (j in 0 until 3) {
                    isFunc[i][size - 11 + j] = true
                    isFunc[size - 11 + j][i] = true
                }
            }
        }

        // Place data bits in zig-zag
        var bitIdx = 0
        var right = size - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val x = right - dx
                    if (!isFunc[y][x]) {
                        modules[y][x] = if (bitIdx < streamBits.size) streamBits[bitIdx++] == 1 else false
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // Apply Mask 0 ((x + y) % 2 == 0) & format info (ECC M = 00, mask = 000 -> data 0b00000)
        // Pick best mask among 0..7
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        val baseModules = Array(size) { y -> modules[y].clone() }

        for (mask in 0..7) {
            val candidate = Array(size) { y ->
                BooleanArray(size) { x ->
                    val invert = !isFunc[y][x] && when (mask) {
                        0 -> (y + x) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (y + x) % 3 == 0
                        4 -> (y / 2 + x / 3) % 2 == 0
                        5 -> ((y * x) % 2) + ((y * x) % 3) == 0
                        6 -> (((y * x) % 2) + ((y * x) % 3)) % 2 == 0
                        else -> (((y + x) % 2) + ((y * x) % 3)) % 2 == 0
                    }
                    baseModules[y][x] xor invert
                }
            }
            applyFormatBits(candidate, mask)
            if (spec.version >= 7) applyVersionBits(candidate, spec.version)
            val p = penaltyScore(candidate)
            if (p < bestPenalty) {
                bestPenalty = p
                bestMask = mask
                for (y in 0 until size) modules[y] = candidate[y]
            }
        }
        return modules
    }

    private fun applyFormatBits(m: Array<BooleanArray>, mask: Int) {
        val size = m.size
        // ECC Level M = 00 -> 5-bit data = (0b00 shl 3) or mask
        val data = mask and 0x7
        var rem = data shl 10
        val poly = 0b10100110111
        for (i in 14 downTo 10) {
            if ((rem and (1 shl i)) != 0) {
                rem = rem xor (poly shl (i - 10))
            }
        }
        val bits = ((data shl 10) or rem) xor 0b101010000010010
        for (i in 0..5) m[8][i] = ((bits ushr i) and 1) == 1
        m[8][7] = ((bits ushr 6) and 1) == 1
        m[8][8] = ((bits ushr 7) and 1) == 1
        m[7][8] = ((bits ushr 8) and 1) == 1
        for (i in 9..14) m[14 - i][8] = ((bits ushr i) and 1) == 1

        for (i in 0..7) m[size - 1 - i][8] = ((bits ushr i) and 1) == 1
        for (i in 8..14) m[8][size - 15 + i] = ((bits ushr i) and 1) == 1
        m[size - 8][8] = true
    }

    private fun applyVersionBits(m: Array<BooleanArray>, version: Int) {
        val size = m.size
        var rem = version shl 12
        val poly = 0b1111100100101
        for (i in 17 downTo 12) {
            if ((rem and (1 shl i)) != 0) {
                rem = rem xor (poly shl (i - 12))
            }
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) == 1
            val a = size - 11 + (i % 3)
            val b = i / 3
            m[b][a] = dark
            m[a][b] = dark
        }
    }

    private fun penaltyScore(m: Array<BooleanArray>): Int {
        val n = m.size
        var score = 0
        for (y in 0 until n) {
            var run = 1
            for (x in 1 until n) {
                if (m[y][x] == m[y][x - 1]) run++ else {
                    if (run >= 5) score += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) score += 3 + (run - 5)
        }
        for (x in 0 until n) {
            var run = 1
            for (y in 1 until n) {
                if (m[y][x] == m[y - 1][x]) run++ else {
                    if (run >= 5) score += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) score += 3 + (run - 5)
        }
        for (y in 0 until n - 1) {
            for (x in 0 until n - 1) {
                val c = m[y][x]
                if (c == m[y][x + 1] && c == m[y + 1][x] && c == m[y + 1][x + 1]) score += 3
            }
        }
        return score
    }

    fun renderBitmap(
        content: String,
        sizePx: Int = 360,
        darkColor: Int = Color.parseColor("#3B0764"),
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val matrix = encodeMatrix(content)
        val quiet = 2
        val totalModules = matrix.size + quiet * 2
        val scale = maxOf(1, sizePx / totalModules)
        val dim = totalModules * scale
        val pixels = IntArray(dim * dim) { lightColor }
        for (my in matrix.indices) {
            for (mx in matrix.indices) {
                if (matrix[my][mx]) {
                    val startX = (mx + quiet) * scale
                    val startY = (my + quiet) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (startY + dy) * dim + startX
                        for (dx in 0 until scale) {
                            pixels[rowOffset + dx] = darkColor
                        }
                    }
                }
            }
        }
        return Bitmap.createBitmap(pixels, dim, dim, Bitmap.Config.ARGB_8888)
    }
}
