package com.redbounce.quest.ui

import kotlin.math.abs
import kotlin.math.sqrt

/** A tiny image stored as ARGB pixels. */
class PixelImage(val width: Int, val height: Int) {
    val pixels = IntArray(width * height)

    operator fun set(x: Int, y: Int, color: Long) {
        if (x in 0 until width && y in 0 until height) pixels[y * width + x] = color.toInt()
    }

    fun flippedVertically(): PixelImage {
        val out = PixelImage(width, height)
        for (y in 0 until height) for (x in 0 until width) {
            out.pixels[(height - 1 - y) * width + x] = pixels[y * width + x]
        }
        return out
    }
}

/**
 * Draws every retro sprite pixel by pixel in code (no image files needed).
 * Pure Kotlin, so the art can be previewed on a computer.
 */
object PixelArt {

    /** Deterministic "random" 0..99 used for brick speckles. */
    private fun noise(x: Int, y: Int, seed: Int): Int {
        var h = x * 374761393 + y * 668265263 + seed * 982451653
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0x7fffffff) % 100
    }

    fun brick(base: Long, light: Long, dark: Long, mortar: Long, seed: Int): PixelImage {
        val img = PixelImage(16, 16)
        for (y in 0 until 16) for (x in 0 until 16) {
            val course = y / 8
            val yi = y % 8
            val xi = (x + if (course == 0) 0 else 4) % 8
            img[x, y] = when {
                yi == 0 || xi == 7 -> mortar
                yi == 1 || xi == 0 -> light
                yi == 7 || xi == 6 -> dark
                noise(x, y, seed) < 10 -> dark
                noise(x, y, seed + 7) < 6 -> light
                else -> base
            }
        }
        return img
    }

    fun stone(): PixelImage {
        val img = PixelImage(16, 16)
        val base = 0xFF8C93A3; val light = 0xFFC9CED8; val mid = 0xFFA9AFBC; val dark = 0xFF5A6070; val edge = 0xFF3E4352
        for (y in 0 until 16) for (x in 0 until 16) {
            img[x, y] = when {
                x == 15 || y == 15 -> edge
                x == 0 || y == 0 -> light
                x == 14 || y == 14 -> dark
                x == 1 || y == 1 -> mid
                noise(x, y, 3) < 9 -> dark
                noise(x, y, 11) < 7 -> mid
                else -> base
            }
        }
        // a small crack
        for ((cx, cy) in listOf(10 to 4, 11 to 5, 11 to 6, 12 to 7, 4 to 10, 5 to 11)) img[cx, cy] = edge
        return img
    }

    fun spikes(): PixelImage {
        val img = PixelImage(16, 16)
        val light = 0xFFF1F4FA; val mid = 0xFFB9C1D0; val dark = 0xFF7B8497; val outline = 0xFF3D4352
        for (k in 0..1) {
            val center = k * 8 + 4
            for (y in 2 until 14) {
                val half = (y - 2) * 4f / 12f + 0.5f
                for (x in k * 8 until k * 8 + 8) {
                    val d = x + 0.5f - center
                    if (abs(d) <= half) {
                        img[x, y] = when {
                            abs(d) > half - 1f -> outline
                            d < -0.5f -> light
                            d < 0.8f -> mid
                            else -> dark
                        }
                    }
                }
            }
        }
        for (x in 0 until 16) { img[x, 14] = 0xFF6B7385; img[x, 15] = outline }
        return img
    }

    fun coin(): PixelImage {
        val img = PixelImage(12, 12)
        for (y in 0 until 12) for (x in 0 until 12) {
            val dx = x - 5.5f; val dy = y - 5.5f
            val d = sqrt(dx * dx + dy * dy)
            if (d > 5.9f) continue
            img[x, y] = when {
                d > 4.9f -> 0xFFB8730F
                d > 3.9f -> if (dx + dy < -1f) 0xFFFFF3B0 else 0xFFFFC933
                x in 5..6 && y in 3..8 -> 0xFFE09A1C
                dx + dy < -3f -> 0xFFFFF3B0
                else -> 0xFFFFDB4D
            }
        }
        return img
    }

    fun ring(): PixelImage {
        val img = PixelImage(12, 24)
        for (y in 0 until 24) for (x in 0 until 12) {
            val dx = x - 5.5f; val dy = y - 11.5f
            val outer = (dx / 5.9f) * (dx / 5.9f) + (dy / 11.9f) * (dy / 11.9f)
            val inner = (dx / 2.9f) * (dx / 2.9f) + (dy / 8.6f) * (dy / 8.6f)
            if (outer > 1f || inner < 1f) continue
            img[x, y] = when {
                outer > 0.8f || inner < 1.18f -> 0xFF9C6408
                dx < -2f -> 0xFFFFF09A
                dx > 2f -> 0xFFE2A21A
                else -> 0xFFFFC933
            }
        }
        return img
    }

    fun spring(extended: Boolean): PixelImage {
        val img = PixelImage(16, 16)
        val plateTop = if (extended) 1 else 7
        val coilTop = plateTop + 2
        for (x in 2..13) { img[x, 14] = 0xFF8A90A0; img[x, 15] = 0xFF4A5060 }
        for (y in coilTop until 14) {
            val wide = (y - coilTop) % 2 == 0
            val x0 = if (wide) 3 else 5
            val x1 = if (wide) 12 else 10
            for (x in x0..x1) img[x, y] = if (x == x0 || x == x1) 0xFF4A5060 else if (wide) 0xFFC0C6D2 else 0xFF8A90A0
        }
        for (x in 1..14) {
            img[x, plateTop] = 0xFFFF7A6E
            img[x, plateTop + 1] = 0xFFD32F2F
        }
        img[1, plateTop + 1] = 0xFF8E1F1A; img[14, plateTop + 1] = 0xFF8E1F1A
        return img
    }

    fun cloud(): PixelImage {
        val img = PixelImage(32, 14)
        val blobs = listOf(Triple(8f, 9f, 5.2f), Triple(15f, 6.5f, 6.5f), Triple(23f, 8.5f, 5.5f), Triple(12f, 10f, 4f), Triple(20f, 10f, 4.5f))
        for (y in 0 until 14) for (x in 0 until 32) {
            val inside = blobs.any { (bx, by, r) -> (x - bx) * (x - bx) + (y - by) * (y - by) <= r * r } && y <= 12
            if (inside) img[x, y] = if (y >= 10) 0xFFD8ECFF else 0xFFFFFFFF
        }
        return img
    }

    fun platform(): PixelImage {
        val img = PixelImage(32, 7)
        for (x in 0 until 32) {
            img[x, 0] = 0xFFFFE082
            img[x, 1] = 0xFFFFB300
            for (y in 2..4) img[x, y] = 0xFF7D8AA1
            img[x, 5] = 0xFF566178
            img[x, 6] = 0xFF323A4A
        }
        for (rx in listOf(3, 12, 19, 28)) { img[rx, 3] = 0xFF323A4A; img[rx, 2] = 0xFFB0BCD0 }
        for (y in 0..6) { img[0, y] = 0xFF323A4A; img[31, y] = 0xFF323A4A }
        return img
    }

    // Brick colour sets
    fun redBrick() = brick(0xFFC8362B, 0xFFEC6A50, 0xFF8E1F1A, 0xFFEBCBA8, 1)
    fun brownBrick() = brick(0xFF9A5B2E, 0xFFC27C45, 0xFF66381B, 0xFF4A2A14, 2)
    fun backWall() = brick(0xFF3F2620, 0xFF4E3027, 0xFF321D18, 0xFF241310, 3)
}
