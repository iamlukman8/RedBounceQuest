package com.redbounce.quest.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.redbounce.quest.game.GameEngine
import com.redbounce.quest.game.Level
import com.redbounce.quest.game.Theme
import com.redbounce.quest.game.Tile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Draws the game world onto a Compose Canvas.
 * World units are tiles; [VIEW_TILES_TALL] tiles always fit the screen height,
 * so the game looks the same on every screen size.
 */
class GameRenderer(private val sprites: Sprites) {

    private var ts = 1f          // tile size in pixels
    private var camX = 0f
    private var camY = 0f
    private var viewW = 1f
    private var viewH = 1f
    private val path = Path()

    private val textFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val textStroke = Paint(textFill).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = android.graphics.Color.BLACK
    }

    private fun sx(x: Float) = (x - camX) * ts
    private fun sy(y: Float) = (y - camY) * ts

    private fun visible(x: Float, y: Float, margin: Float = 2f) =
        x > camX - margin && x < camX + viewW + margin && y > camY - margin && y < camY + viewH + margin

    // ------------------------------------------------------------------ entry points

    fun draw(scope: DrawScope, engine: GameEngine) = with(scope) {
        ts = size.height / VIEW_TILES_TALL
        viewW = size.width / ts
        viewH = VIEW_TILES_TALL
        // Tell the camera how much of the world fits on this screen (first frame / resize).
        if (engine.camera.viewWidth != viewW || engine.camera.viewHeight != viewH) {
            engine.setViewSize(viewW, viewH)
        }
        var shakeX = 0f
        var shakeY = 0f
        if (engine.shake > 0f) {
            val s = engine.shake * 0.5f
            shakeX = sin(engine.time * 97f) * s
            shakeY = cos(engine.time * 83f) * s
        }
        camX = engine.camera.x + shakeX
        camY = engine.camera.y + shakeY

        drawSky(engine.time, engine.level.rows.toFloat(), skyFor(engine.level.def.theme))
        drawTiles(engine.level)
        drawCheckpoints(engine)
        drawExit(engine)
        drawSprings(engine)
        drawRings(engine)
        drawCoins(engine)
        drawPlatforms(engine)
        drawSpikeBalls(engine)
        drawPlayer(engine)
        drawParticles(engine)
        drawPopups(engine)
    }

    /** Animated scenery behind the menus: scrolling sky, brick ground and a bouncing ball. */
    fun drawMenuBackdrop(scope: DrawScope, time: Float) = with(scope) {
        ts = size.height / VIEW_TILES_TALL
        viewW = size.width / ts
        viewH = VIEW_TILES_TALL
        camX = time * 1.3f
        camY = 0f
        drawSky(time, VIEW_TILES_TALL, DAY)

        val groundRow = VIEW_TILES_TALL.toInt() - 2
        val c0 = floor(camX).toInt() - 1
        val c1 = floor(camX + viewW).toInt() + 1
        for (col in c0..c1) {
            drawTile(sprites.redBrick, col, groundRow)
            drawTile(sprites.brownBrick, col, groundRow + 1)
            if (col % 9 == 4) drawTile(sprites.spikeUp, col, groundRow - 1)
            if (col % 13 == 7) {
                val spin = max(abs(cos(time * 4f + col)), 0.15f)
                val full = 0.62f * ts
                val w = spin * full
                drawImage(
                    sprites.coin,
                    dstOffset = IntOffset((sx(col + 0.5f) - w / 2f).roundToInt(), (sy(groundRow - 2.5f) - full / 2f).roundToInt()),
                    dstSize = IntSize(w.roundToInt().coerceAtLeast(1), full.roundToInt()),
                    filterQuality = FilterQuality.None,
                )
            }
        }
        // The hero bounces along.
        val r = 0.38f * ts
        val phase = (time * 2.4f) % PI.toFloat()
        val height = sin(phase) * 2.6f
        val squash = if (height < 0.25f) (0.25f - height) * 1.2f else -abs(cos(phase)) * 0.12f
        drawBall(
            cx = viewW * 0.32f * ts,
            bottom = sy(groundRow.toFloat()) - height * ts,
            r = r, squash = squash, facing = 1f, lookY = -cos(phase), time = time,
        )
    }

    // ------------------------------------------------------------------ background

    private class Sky(
        val top: Color, val bottom: Color,
        val farHills: Color, val nearHills: Color,
        val sun: Color, val sunLow: Boolean, val night: Boolean, val cloudAlpha: Float,
    )

    private fun skyFor(theme: Theme) = when (theme) {
        Theme.DAY -> DAY
        Theme.AFTERNOON -> AFTERNOON
        Theme.SUNSET -> SUNSET
        Theme.NIGHT -> NIGHT
    }

    private fun DrawScope.drawSky(time: Float, levelRows: Float, sky: Sky) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(listOf(sky.top, sky.bottom)), size = size)

        if (sky.night) {
            for (i in 0 until 60) {
                val x = posMod(hash01(i * 3 + 1) * w * 1.5f - camX * ts * 0.03f, w)
                val y = hash01(i * 7 + 2) * h * 0.65f
                val a = 0.35f + 0.65f * abs(sin(time * (0.6f + hash01(i) * 2f) + i))
                val s = if (i % 6 == 0) ts * 0.09f else ts * 0.05f
                drawRect(Color.White.copy(alpha = a), Offset(x, y), Size(s, s))
            }
        }

        // Sun (or moon at night)
        val sunCenter = Offset(w * 0.8f, h * if (sky.sunLow) 0.42f else 0.2f)
        val sunR = ts * if (sky.sunLow) 1.5f else 1f
        drawCircle(sky.sun.copy(alpha = 0.18f), sunR * 1.7f, sunCenter)
        drawCircle(sky.sun, sunR, sunCenter)
        if (sky.night) drawCircle(Color(0xFF0E1638), sunR * 0.85f, sunCenter + Offset(sunR * 0.45f, -sunR * 0.25f))

        // Hills move slower than the camera (parallax) to give depth.
        val camBottom = max(levelRows - VIEW_TILES_TALL, 0f)
        val base = h * 0.8f + (camBottom - camY) * ts * 0.35f
        drawHills(0.12f, 11f, 3.4f, sky.farHills, base - ts * 0.6f, 1)
        drawClouds(time, sky)
        drawHills(0.3f, 7f, 2f, sky.nearHills, base + ts * 0.5f, 2)
    }

    private fun DrawScope.drawHills(parallax: Float, periodTiles: Float, heightTiles: Float, color: Color, base: Float, seed: Int) {
        val period = periodTiles * ts
        val scroll = camX * ts * parallax
        val first = floor(scroll / period).toInt() - 1
        val count = (size.width / period).toInt() + 3
        for (k in 0 until count) {
            val idx = first + k
            val cx = idx * period - scroll + period * 0.5f
            val r = hash01(idx * 31 + seed * 977)
            val hw = period * (1.1f + 0.5f * r)
            val hh = heightTiles * ts * (0.6f + 0.4f * r)
            drawOval(color, topLeft = Offset(cx - hw / 2f, base - hh), size = Size(hw, hh * 2f))
        }
        if (base < size.height) drawRect(color, Offset(0f, base), Size(size.width, size.height - base))
    }

    private fun DrawScope.drawClouds(time: Float, sky: Sky) {
        val cw = ts * 3.4f
        val ch = cw * 14f / 32f
        val span = size.width + cw * 2f
        for (i in 0 until 7) {
            val speed = 0.12f + 0.15f * hash01(i * 5 + 9)
            val x = posMod(hash01(i * 11 + 4) * span - camX * ts * 0.22f + time * ts * speed, span) - cw
            val y = ts * (0.4f + 3.2f * hash01(i * 17 + 6)) - camY * ts * 0.08f
            val scale = 0.75f + 0.5f * hash01(i * 23 + 1)
            drawImage(
                sprites.cloud,
                dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                dstSize = IntSize((cw * scale).roundToInt(), (ch * scale).roundToInt()),
                alpha = sky.cloudAlpha,
                filterQuality = FilterQuality.None,
            )
        }
    }

    // ------------------------------------------------------------------ level

    private fun DrawScope.drawTile(img: ImageBitmap, col: Int, row: Int) {
        val x0 = sx(col.toFloat()).roundToInt()
        val x1 = sx(col + 1f).roundToInt()
        val y0 = sy(row.toFloat()).roundToInt()
        val y1 = sy(row + 1f).roundToInt()
        drawImage(img, dstOffset = IntOffset(x0, y0), dstSize = IntSize(x1 - x0, y1 - y0), filterQuality = FilterQuality.None)
    }

    private fun DrawScope.drawTiles(level: Level) {
        val c0 = floor(camX).toInt() - 1
        val c1 = floor(camX + viewW).toInt() + 1
        val r0 = floor(camY).toInt() - 1
        val r1 = floor(camY + viewH).toInt() + 1
        for (row in r0..r1) {
            for (col in c0..c1) {
                if (level.hasBackWall(col, row)) drawTile(sprites.backWall, col, row)
                val img = when (level.tileAt(col, row)) {
                    Tile.RED_BRICK -> sprites.redBrick
                    Tile.BROWN_BRICK -> sprites.brownBrick
                    Tile.STONE -> if (col in 0 until level.cols) sprites.stone else null
                    Tile.SPIKE_UP -> sprites.spikeUp
                    Tile.SPIKE_DOWN -> sprites.spikeDown
                    Tile.BACK_WALL, Tile.EMPTY -> null
                }
                if (img != null) drawTile(img, col, row)
            }
        }
    }

    private fun DrawScope.drawCoins(engine: GameEngine) {
        val full = 0.62f * ts
        for (c in engine.level.coins) {
            if (c.collected || !visible(c.x, c.y)) continue
            val spin = cos(engine.time * 4f + c.phase)
            val w = max(abs(spin), 0.15f) * full
            val bob = sin(engine.time * 3f + c.phase) * 0.05f * ts
            val cx = sx(c.x)
            val cy = sy(c.y) + bob
            drawImage(
                sprites.coin,
                dstOffset = IntOffset((cx - w / 2f).roundToInt(), (cy - full / 2f).roundToInt()),
                dstSize = IntSize(w.roundToInt().coerceAtLeast(1), full.roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }
    }

    private fun DrawScope.drawRings(engine: GameEngine) {
        val w = 0.62f * ts
        val h = 1.24f * ts
        val u = ts / 16f
        for (r in engine.level.rings) {
            if (!visible(r.x, r.y)) continue
            if (r.collected) {
                if (r.flash <= 0f) continue
                val grow = 1f + (1f - r.flash) * 0.9f
                drawImage(
                    sprites.ring,
                    dstOffset = IntOffset((sx(r.x) - w * grow / 2f).roundToInt(), (sy(r.y) - h * grow / 2f).roundToInt()),
                    dstSize = IntSize((w * grow).roundToInt(), (h * grow).roundToInt()),
                    alpha = r.flash,
                    filterQuality = FilterQuality.None,
                )
                continue
            }
            val cx = sx(r.x)
            val cy = sy(r.y) + sin(engine.time * 2.5f + r.x) * 0.06f * ts
            drawImage(
                sprites.ring,
                dstOffset = IntOffset((cx - w / 2f).roundToInt(), (cy - h / 2f).roundToInt()),
                dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                filterQuality = FilterQuality.None,
            )
            // a little sparkle running around the ring
            val g = posMod(engine.time * 0.9f + r.x * 0.37f, 2.2f)
            if (g < 1f) {
                val a = g * 2f * PI.toFloat()
                val gx = cx + sin(a) * w * 0.42f
                val gy = cy - cos(a) * h * 0.44f
                drawRect(Color.White, Offset(gx - u, gy - u), Size(2f * u, 2f * u))
            }
        }
    }

    private fun DrawScope.drawSprings(engine: GameEngine) {
        for (s in engine.level.springs) {
            if (!visible(s.col + 0.5f, s.row + 0.5f)) continue
            drawTile(if (s.bounceAnim > 0.12f) sprites.springOut else sprites.springIdle, s.col, s.row)
        }
    }

    private fun DrawScope.drawCheckpoints(engine: GameEngine) {
        val u = ts / 16f
        for (cp in engine.level.checkpoints) {
            if (!visible(cp.col + 0.5f, cp.row.toFloat(), 3f)) continue
            val bx = sx(cp.col + 0.5f)
            val ground = sy(cp.row + 1f)
            val top = ground - 1.7f * ts
            drawRect(Color(0xFF3E4352), Offset(bx - 3f * u, ground - 2f * u), Size(6f * u, 2f * u))
            drawRect(Color(0xFFDDE2EA), Offset(bx - u, top), Size(2f * u, ground - top))
            drawRect(Color(0xFF9AA2B2), Offset(bx, top), Size(u, ground - top))
            drawCircle(Color(0xFFFFC933), 1.8f * u, Offset(bx, top))

            val low = ground - 0.75f * ts
            val high = top + 2f * u
            val flagTop = low + (high - low) * cp.raise
            val fw = 0.75f * ts
            val fh = 0.5f * ts
            val wave = if (cp.active) sin(engine.time * 8f) * 0.08f * ts else 0f
            path.reset()
            path.moveTo(bx + u, flagTop)
            path.lineTo(bx + u + fw, flagTop + fh * 0.5f + wave)
            path.lineTo(bx + u, flagTop + fh)
            path.close()
            drawPath(path, if (cp.active) Color(0xFF3DDC5A) else Color(0xFFB8BEC9))
        }
    }

    private fun DrawScope.drawExit(engine: GameEngine) {
        val door = engine.level.exit ?: return
        if (!visible(door.centerX, door.centerY, 3f)) return
        val u = ts / 16f
        val x = sx(door.col.toFloat())
        val top = sy(door.row - 1f)
        val w = ts
        val h = 2f * ts

        // Stone frame
        drawRect(Color(0xFF2E3240), Offset(x - u, top - u), Size(w + 2f * u, h + u))
        drawRect(Color(0xFF8C93A3), Offset(x, top), Size(w, h))
        drawRect(Color(0xFFC9CED8), Offset(x, top), Size(w, u))

        // Doorway
        val ix = x + 3f * u
        val iy = top + 4f * u
        val iw = w - 6f * u
        val ih = h - 4f * u
        drawRect(Color(0xFF151824), Offset(ix, iy), Size(iw, ih))
        val open = door.openAnim
        if (open > 0f) {
            drawRect(Color(0xFF3A1E8C).copy(alpha = open), Offset(ix, iy), Size(iw, ih))
            for (k in 0 until 6) {
                val f = posMod(engine.time * 0.9f + k / 6f, 1f)
                val insetX = f * iw * 0.5f
                val insetY = f * ih * 0.5f
                drawRect(
                    PORTAL[k % 3].copy(alpha = open * (1f - f) * 0.8f),
                    Offset(ix + insetX, iy + insetY),
                    Size(iw - 2f * insetX, ih - 2f * insetY),
                )
            }
        }
        // Bars slide up into the frame as the door opens.
        clipRect(ix, iy, ix + iw, iy + ih) {
            for (b in 1..3) {
                val bx = ix + iw * b / 4f - u
                drawRect(Color(0xFF6B7385), Offset(bx, iy - open * ih), Size(2f * u, ih))
                drawRect(Color(0xFFB9C1D0), Offset(bx, iy - open * ih), Size(u, ih))
            }
        }
        // Lamp: red = locked, green = open
        drawCircle(if (door.open) Color(0xFF3DDC5A) else Color(0xFFE53935), 1.6f * u, Offset(x + w / 2f, top + 2f * u))
    }

    private fun DrawScope.drawPlatforms(engine: GameEngine) {
        for (pl in engine.level.platforms) {
            if (!visible(pl.x + 1f, pl.y)) continue
            val x0 = sx(pl.x).roundToInt()
            val x1 = sx(pl.x + pl.width).roundToInt()
            val y0 = sy(pl.y).roundToInt()
            val y1 = sy(pl.y + pl.thickness).roundToInt()
            drawImage(sprites.platform, dstOffset = IntOffset(x0, y0), dstSize = IntSize(x1 - x0, y1 - y0), filterQuality = FilterQuality.None)
        }
    }

    private fun DrawScope.drawSpikeBalls(engine: GameEngine) {
        val player = engine.player
        for (e in engine.level.spikeBalls) {
            if (!visible(e.x, e.y)) continue
            val c = Offset(sx(e.x), sy(e.y))
            val r = e.radius * ts
            val spin = engine.time * 2.5f
            path.reset()
            for (k in 0 until 8) {
                val a = spin + k * (PI.toFloat() / 4f)
                path.moveTo(c.x + cos(a - 0.24f) * r * 0.8f, c.y + sin(a - 0.24f) * r * 0.8f)
                path.lineTo(c.x + cos(a) * r * 1.45f, c.y + sin(a) * r * 1.45f)
                path.lineTo(c.x + cos(a + 0.24f) * r * 0.8f, c.y + sin(a + 0.24f) * r * 0.8f)
                path.close()
            }
            drawPath(path, Color(0xFFD5DAE3))
            drawCircle(Color(0xFF1E2030), r, c)
            drawCircle(Color(0xFF4A4E66), r * 0.82f, c)
            drawCircle(Color(0xFF6A6F8C), r * 0.4f, c + Offset(-r * 0.28f, -r * 0.32f))
            // Angry eyes that watch the player
            val look = if (player.x < e.x) -1f else 1f
            for (side in -1..1 step 2) {
                val ex = c.x + side * r * 0.3f + look * r * 0.1f
                val ey = c.y + r * 0.02f
                drawRect(Color(0xFFFF5252), Offset(ex - r * 0.13f, ey - r * 0.1f), Size(r * 0.26f, r * 0.22f))
                drawRect(Color.Black, Offset(ex - r * 0.05f + look * r * 0.05f, ey - r * 0.03f), Size(r * 0.1f, r * 0.12f))
                drawRect(Color.Black, Offset(ex - r * 0.16f, ey - r * 0.2f), Size(r * 0.32f, r * 0.07f))
            }
        }
    }

    // ------------------------------------------------------------------ player & effects

    private fun DrawScope.drawPlayer(engine: GameEngine) {
        val p = engine.player
        if (!p.visible) return
        // Blink while invulnerable after a respawn.
        if (p.invulnerableTimer > 0f && (engine.time * 14f).toInt() % 2 == 0) return
        val r = p.radius * ts * p.scale
        if (r < 0.5f) return
        var squash = p.squash
        if (!p.onGround) squash -= min(abs(p.vy) / 90f, 0.14f)   // stretch while flying
        drawBall(
            cx = sx(p.x),
            bottom = sy(p.y) + r,
            r = r,
            squash = squash,
            facing = p.facing.toFloat(),
            lookY = (p.vy / 25f).coerceIn(-1f, 1f),
            time = engine.time,
        )
    }

    /** The red ball hero: squash/stretch keeps the bottom on the ground, eyes look where it's going. */
    private fun DrawScope.drawBall(cx: Float, bottom: Float, r: Float, squash: Float, facing: Float, lookY: Float, time: Float) {
        val sq = squash.coerceIn(-0.3f, 0.38f)
        withTransform({
            translate(cx, bottom)
            scale(1f + sq, 1f - sq, pivot = Offset.Zero)
        }) {
            val c = Offset(0f, -r)
            drawCircle(Color(0xFF6E0B0B), r, c)
            drawCircle(Color(0xFFB71C1C), r * 0.9f, c)
            drawCircle(Color(0xFFE53935), r * 0.8f, c + Offset(-r * 0.07f, -r * 0.08f))
            drawCircle(Color(0xFFFF6F61), r * 0.42f, c + Offset(-r * 0.3f, -r * 0.32f))
            drawOval(Color(0xE6FFFFFF), topLeft = c + Offset(-r * 0.6f, -r * 0.66f), size = Size(r * 0.38f, r * 0.24f))

            val blink = posMod(time, 3.4f) < 0.12f
            val eyeH = if (blink) r * 0.07f else r * 0.36f
            for (side in -1..1 step 2) {
                val ex = c.x + facing * r * 0.2f + side * r * 0.24f
                val ey = c.y - r * 0.08f
                drawOval(Color.White, topLeft = Offset(ex - r * 0.13f, ey - eyeH / 2f), size = Size(r * 0.26f, eyeH))
                if (!blink) drawCircle(Color(0xFF1A1A2E), r * 0.085f, Offset(ex + facing * r * 0.05f, ey + lookY * r * 0.08f))
            }
        }
    }

    private fun DrawScope.drawParticles(engine: GameEngine) {
        for (pt in engine.particles) {
            val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val s = pt.size * ts
            drawRect(Color(pt.color).copy(alpha = a), Offset(sx(pt.x) - s / 2f, sy(pt.y) - s / 2f), Size(s, s))
        }
    }

    private fun DrawScope.drawPopups(engine: GameEngine) {
        if (engine.popups.isEmpty()) return
        textFill.textSize = ts * 0.42f
        textStroke.textSize = ts * 0.42f
        textStroke.strokeWidth = ts * 0.09f
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            for (pop in engine.popups) {
                val alpha = (min(1f, pop.life / pop.maxLife * 2f) * 255).toInt()
                textStroke.alpha = alpha
                textFill.color = pop.color
                textFill.alpha = alpha
                nc.drawText(pop.text, sx(pop.x), sy(pop.y), textStroke)
                nc.drawText(pop.text, sx(pop.x), sy(pop.y), textFill)
            }
        }
    }

    companion object {
        /** How many tiles fit vertically on screen, on every device. */
        const val VIEW_TILES_TALL = 11f

        private val DAY = Sky(
            Color(0xFF2F86E0), Color(0xFFA6DCFF), Color(0xFF9AD7B0), Color(0xFF55B06E),
            Color(0xFFFFE25A), sunLow = false, night = false, cloudAlpha = 0.95f,
        )
        private val AFTERNOON = Sky(
            Color(0xFF3F8FE0), Color(0xFFFFE0A8), Color(0xFFA9CFA0), Color(0xFF5FA563),
            Color(0xFFFFD04A), sunLow = false, night = false, cloudAlpha = 0.9f,
        )
        private val SUNSET = Sky(
            Color(0xFF4B2F8F), Color(0xFFFF9C5B), Color(0xFF9A5C8E), Color(0xFF5E3A72),
            Color(0xFFFFB347), sunLow = true, night = false, cloudAlpha = 0.75f,
        )
        private val NIGHT = Sky(
            Color(0xFF070B26), Color(0xFF283A7A), Color(0xFF243266), Color(0xFF151D42),
            Color(0xFFF2F0D8), sunLow = false, night = true, cloudAlpha = 0.35f,
        )
        private val PORTAL = listOf(Color(0xFF7C4DFF), Color(0xFF40C4FF), Color(0xFFFFFFFF))

        private fun posMod(v: Float, m: Float): Float = ((v % m) + m) % m

        /** Stable pseudo-random number 0..1 for an index (used to scatter scenery). */
        private fun hash01(n: Int): Float {
            var x = n * 0x45d9f3b
            x = ((x ushr 16) xor x) * 0x45d9f3b
            x = (x ushr 16) xor x
            return (x and 0xFFFF) / 65535f
        }
    }
}
