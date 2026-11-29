package com.redbounce.quest.game

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class GameState { PLAYING, DYING, EXITING, COMPLETE, GAME_OVER }

/**
 * The whole game world for one level: physics, collisions, pickups, hazards, lives and score.
 *
 * It has no Android code in it, so it can be unit-tested on a normal computer.
 * Call [update] once per frame, then read the public fields to draw the world.
 */
class GameEngine(
    val levelIndex: Int,
    startScore: Int = 0,
    levelDef: LevelDef = Levels.all[levelIndex],
) {

    val level = Level(levelDef)
    val player = Player(level.spawnX, level.spawnY)
    val input = GameInput()
    val camera = Camera()
    val particles = ArrayList<Particle>()
    val popups = ArrayList<Popup>()

    var state = GameState.PLAYING
        private set
    var lives = Tuning.START_LIVES
        private set
    var score = startScore
        private set
    var coinsCollected = 0
        private set
    var ringsCollected = 0
        private set
    var deaths = 0
        private set
    val totalCoins = level.coins.size
    val totalRings = level.rings.size

    /** Seconds since the level started (keeps running for animations). */
    var time = 0f
        private set
    /** Seconds the player has actually been playing (used in the results). */
    var levelTime = 0f
        private set
    /** Screen-shake strength, counts down to 0. */
    var shake = 0f
        private set

    val exitOpen: Boolean get() = level.exit?.open == true

    private val scoreAtStart = startScore
    private var respawnX = level.spawnX
    private var respawnY = level.spawnY
    private var stateTimer = 0f
    private var lastJumpPresses = 0
    private var dustTimer = 0f
    private val events = ArrayList<GameEvent>()
    private val random = Random(levelIndex * 7919 + 17)

    init {
        if (totalRings == 0) level.exit?.let { it.open = true; it.openAnim = 1f }
        camera.snapTo(player, level)
    }

    /** Called by the screen when it knows how many tiles fit on the display. */
    fun setViewSize(widthTiles: Float, heightTiles: Float) {
        camera.setViewSize(widthTiles, heightTiles)
        camera.snapTo(player, level)
    }

    /** Hands every event that happened since the last call to [handler], then forgets them. */
    fun drainEvents(handler: (GameEvent) -> Unit) {
        for (e in events) handler(e)
        events.clear()
    }

    /** Advance the game by [frameSeconds]. Physics runs in small sub-steps for accuracy. */
    fun update(frameSeconds: Float) {
        val dt = frameSeconds.coerceIn(0f, Tuning.MAX_FRAME_DT)
        if (dt <= 0f) return
        val steps = ceil(dt / Tuning.MAX_STEP).toInt().coerceAtLeast(1)
        val h = dt / steps
        repeat(steps) { step(h) }

        if (state == GameState.PLAYING || state == GameState.EXITING) {
            camera.follow(player, level, dt)
        }
        updateEffects(dt)
    }

    // ------------------------------------------------------------------ simulation step

    private fun step(h: Float) {
        time += h
        for (p in level.platforms) p.update(time)
        for (e in level.spikeBalls) e.update(time)
        animateProps(h)

        when (state) {
            GameState.PLAYING -> {
                levelTime += h
                updatePlayer(h)
            }
            GameState.DYING -> {
                stateTimer -= h
                if (stateTimer <= 0f) finishDeath()
            }
            GameState.EXITING -> {
                stateTimer -= h
                val door = level.exit
                if (door != null) {
                    val pull = 1f - exp(-10f * h)
                    player.x += (door.centerX - player.x) * pull
                    player.y += (door.centerY - player.y) * pull
                }
                player.scale = (stateTimer / Tuning.EXIT_DURATION).coerceIn(0f, 1f)
                player.rollAngle += 14f * h
                if (stateTimer <= 0f) completeLevel()
            }
            GameState.COMPLETE, GameState.GAME_OVER -> Unit
        }
        if (shake > 0f) shake = (shake - h).coerceAtLeast(0f)
    }

    private fun updatePlayer(h: Float) {
        val p = player

        // 1. Ride along with a moving platform we were standing on.
        val ride = p.riding
        if (ride != null) {
            moveX(ride.dx)
            p.y = ride.y - p.radius
        }
        p.riding = null

        // 2. Read input.
        if (input.jumpPresses != lastJumpPresses) {
            lastJumpPresses = input.jumpPresses
            p.jumpBufferTimer = Tuning.JUMP_BUFFER_TIME
        }
        var dir = 0
        if (input.left) dir -= 1
        if (input.right) dir += 1

        if (dir != 0) {
            val accel = if (p.onGround) Tuning.GROUND_ACCEL else Tuning.AIR_ACCEL
            val boost = if (p.vx * dir < 0f) Tuning.TURN_BOOST else 1f
            p.vx = (p.vx + dir * accel * boost * h).coerceIn(-Tuning.MAX_RUN_SPEED, Tuning.MAX_RUN_SPEED)
            p.facing = dir
        } else {
            val friction = if (p.onGround) Tuning.GROUND_FRICTION else Tuning.AIR_DRAG
            p.vx = approach(p.vx, 0f, friction * h)
        }

        // 3. Timers.
        if (p.onGround) p.coyoteTimer = Tuning.COYOTE_TIME else p.coyoteTimer -= h
        p.jumpBufferTimer -= h
        p.invulnerableTimer -= h
        p.squash = approach(p.squash, 0f, h * 2.4f)

        // 4. Jump (buffered + coyote time make it feel responsive).
        if (p.jumpBufferTimer > 0f && p.coyoteTimer > 0f) {
            p.vy = -Tuning.JUMP_VELOCITY
            p.onGround = false
            p.coyoteTimer = 0f
            p.jumpBufferTimer = 0f
            p.canCutJump = true
            p.squash = -0.2f
            events += GameEvent.Jump
            dust(p.x, p.bottom, 6)
        }
        // Let go of jump early = smaller hop.
        if (p.canCutJump && !input.jumpHeld && p.vy < 0f) {
            p.vy *= Tuning.JUMP_CUT_FACTOR
            p.canCutJump = false
        }
        if (p.vy >= 0f) p.canCutJump = false

        // 5. Gravity.
        p.vy = min(p.vy + Tuning.GRAVITY * h, Tuning.MAX_FALL_SPEED)

        // 6. Move one axis at a time and push out of bricks.
        moveX(p.vx * h)
        val bottomBefore = p.bottom
        p.onGround = false
        moveY(p.vy * h)
        if (p.vy >= 0f) landOnPlatforms(bottomBefore)

        p.rollAngle += p.vx * h / p.radius

        // Rolling dust.
        if (p.onGround && kotlin.math.abs(p.vx) > 4.5f) {
            dustTimer -= h
            if (dustTimer <= 0f) {
                dustTimer = 0.09f
                dust(p.x - p.facing * p.radius * 0.6f, p.bottom, 1)
            }
        }

        // 7. Interact with the world.
        collectPickups()
        if (state == GameState.PLAYING) checkHazards()
        if (state == GameState.PLAYING && p.top > level.rows + 1f) killPlayer()
    }

    private fun moveX(dx: Float) {
        val p = player
        p.x += dx
        if (dx > 0f) {
            val col = floor(p.right).toInt()
            if (solidInColumn(col, p.top, p.bottom)) {
                p.x = col - p.radius - 0.0005f
                if (p.vx > 0f) p.vx = 0f
            }
        } else if (dx < 0f) {
            val col = floor(p.left).toInt()
            if (solidInColumn(col, p.top, p.bottom)) {
                p.x = col + 1f + p.radius + 0.0005f
                if (p.vx < 0f) p.vx = 0f
            }
        }
    }

    private fun moveY(dy: Float) {
        val p = player
        p.y += dy
        if (dy > 0f) {
            val row = floor(p.bottom).toInt()
            if (solidInRow(row, p.left, p.right)) {
                p.y = row - p.radius
                land()
            }
        } else if (dy < 0f) {
            val row = floor(p.top).toInt()
            if (solidInRow(row, p.left, p.right)) {
                p.y = row + 1f + p.radius
                if (p.vy < 0f) p.vy = 0f   // bonk!
                p.canCutJump = false
            }
        }
    }

    private fun land() {
        val p = player
        val impact = p.vy
        if (impact > Tuning.BOUNCE_MIN_IMPACT) {
            // Big fall: the ball bounces a little. Jumping is still allowed during the bounce.
            p.vy = -impact * Tuning.BOUNCE_RESTITUTION
            p.coyoteTimer = Tuning.BOUNCE_JUMP_GRACE
        } else {
            p.vy = 0f
            p.onGround = true
        }
        if (impact > Tuning.LAND_SOUND_MIN_IMPACT) {
            p.squash = min(0.38f, impact / 42f)
            events += GameEvent.Land
            dust(p.x, p.bottom, 4)
        }
    }

    private fun landOnPlatforms(bottomBefore: Float) {
        val p = player
        for (pl in level.platforms) {
            if (p.right <= pl.x || p.left >= pl.x + pl.width) continue
            val top = pl.y
            val previousTop = top - pl.dy
            if (bottomBefore <= maxOf(top, previousTop) + 0.1f && p.bottom >= top) {
                if (p.vy > Tuning.LAND_SOUND_MIN_IMPACT) {
                    p.squash = min(0.38f, p.vy / 42f)
                    events += GameEvent.Land
                }
                p.y = top - p.radius
                p.vy = 0f
                p.onGround = true
                p.riding = pl
                return
            }
        }
    }

    private fun solidInColumn(col: Int, top: Float, bottom: Float): Boolean {
        val r0 = floor(top + EPS).toInt()
        val r1 = floor(bottom - EPS).toInt()
        for (r in r0..r1) if (level.isSolid(col, r)) return true
        return false
    }

    private fun solidInRow(row: Int, left: Float, right: Float): Boolean {
        val c0 = floor(left + EPS).toInt()
        val c1 = floor(right - EPS).toInt()
        for (c in c0..c1) if (level.isSolid(c, row)) return true
        return false
    }

    // ------------------------------------------------------------------ pickups & hazards

    private fun collectPickups() {
        val p = player

        val reach = p.radius + 0.3f
        for (coin in level.coins) {
            if (coin.collected) continue
            val dx = coin.x - p.x
            val dy = coin.y - p.y
            if (dx * dx + dy * dy < reach * reach) {
                coin.collected = true
                coinsCollected++
                score += Tuning.SCORE_COIN
                events += GameEvent.Coin
                burst(coin.x, coin.y, 8, GOLD, 3f, 0.45f, 0.09f, 0f)
                popups += Popup(coin.x, coin.y - 0.3f, "+${Tuning.SCORE_COIN}", 0.8f, GOLD)
            }
        }

        for (ring in level.rings) {
            if (ring.collected) continue
            if (kotlin.math.abs(ring.x - p.x) < 0.5f && kotlin.math.abs(ring.y - p.y) < 0.8f) {
                ring.collected = true
                ring.flash = 1f
                ringsCollected++
                score += Tuning.SCORE_RING
                events += GameEvent.Ring
                burst(ring.x, ring.y, 16, GOLD, 4.5f, 0.6f, 0.11f, 0f)
                popups += Popup(ring.x, ring.y - 0.6f, "+${Tuning.SCORE_RING}", 0.9f, GOLD)
                val door = level.exit
                if (ringsCollected == totalRings && door != null && !door.open) {
                    door.open = true
                    events += GameEvent.ExitOpened
                    popups += Popup(p.x, p.y - 1.2f, "EXIT OPEN!", 1.6f, WHITE)
                }
            }
        }

        for (cp in level.checkpoints) {
            if (cp.active) continue
            if (kotlin.math.abs(cp.respawnX - p.x) < 0.7f && kotlin.math.abs(cp.row + 0.5f - p.y) < 1.1f) {
                cp.active = true
                respawnX = cp.respawnX
                respawnY = cp.respawnY
                score += Tuning.SCORE_CHECKPOINT
                events += GameEvent.Checkpoint
                burst(cp.col + 0.5f, cp.row - 0.3f, 12, GREEN, 3f, 0.6f, 0.1f, 4f)
                popups += Popup(cp.col + 0.5f, cp.row - 0.8f, "CHECKPOINT", 1.2f, GREEN)
            }
        }

        if (p.vy >= 0f) {
            for (s in level.springs) {
                val inX = p.right > s.col + 0.12f && p.left < s.col + 0.88f
                val inY = p.bottom > s.row + 0.5f && p.top < s.row + 1f
                if (inX && inY) {
                    p.vy = -Tuning.SPRING_VELOCITY
                    p.onGround = false
                    p.coyoteTimer = 0f
                    p.canCutJump = false
                    p.riding = null
                    p.squash = -0.3f
                    s.bounceAnim = 0.35f
                    events += GameEvent.Spring
                    break
                }
            }
        }

        val door = level.exit
        if (door != null && door.open &&
            kotlin.math.abs(door.centerX - p.x) < 0.5f && kotlin.math.abs(door.centerY - p.y) < 0.7f
        ) {
            state = GameState.EXITING
            stateTimer = Tuning.EXIT_DURATION
            p.vx = 0f
            p.vy = 0f
            events += GameEvent.EnterExit
            burst(door.centerX, door.centerY, 18, WHITE, 3.5f, 0.7f, 0.1f, 0f)
        }
    }

    private fun checkHazards() {
        val p = player
        if (p.invulnerableTimer > 0f) return

        // Spikes: a slightly smaller box than the ball keeps it fair.
        val shrink = 0.08f
        val l = p.left + shrink
        val r = p.right - shrink
        val t = p.top + shrink
        val b = p.bottom - shrink
        for (row in floor(t).toInt()..floor(b).toInt()) {
            for (col in floor(l).toInt()..floor(r).toInt()) {
                val tile = level.tileAt(col, row)
                if (!tile.isSpike) continue
                val hx0 = col + 0.14f
                val hx1 = col + 0.86f
                val hy0 = if (tile == Tile.SPIKE_UP) row + 0.42f else row.toFloat()
                val hy1 = if (tile == Tile.SPIKE_UP) row + 1f else row + 0.58f
                if (r > hx0 && l < hx1 && b > hy0 && t < hy1) {
                    killPlayer()
                    return
                }
            }
        }

        for (e in level.spikeBalls) {
            val dx = e.x - p.x
            val dy = e.y - p.y
            val rr = e.radius + p.radius - 0.1f
            if (dx * dx + dy * dy < rr * rr) {
                killPlayer()
                return
            }
        }
    }

    // ------------------------------------------------------------------ life & death

    private fun killPlayer() {
        if (state != GameState.PLAYING) return
        state = GameState.DYING
        stateTimer = Tuning.DEATH_DURATION
        lives--
        deaths++
        val p = player
        p.visible = false
        burst(p.x, p.y, 26, RED, 6f, 0.9f, 0.14f, 14f)
        burst(p.x, p.y, 10, WHITE, 4f, 0.6f, 0.08f, 10f)
        p.vx = 0f
        p.vy = 0f
        p.riding = null
        shake = 0.35f
        events += GameEvent.Death
    }

    private fun finishDeath() {
        if (lives <= 0) {
            state = GameState.GAME_OVER
            events += GameEvent.GameOver
        } else {
            respawn()
        }
    }

    private fun respawn() {
        val p = player
        p.x = respawnX
        p.y = respawnY
        p.vx = 0f
        p.vy = 0f
        p.onGround = false
        p.riding = null
        p.squash = 0f
        p.scale = 1f
        p.visible = true
        p.jumpBufferTimer = 0f
        p.invulnerableTimer = Tuning.RESPAWN_INVULNERABILITY
        lastJumpPresses = input.jumpPresses
        state = GameState.PLAYING
        burst(p.x, p.y, 14, WHITE, 3f, 0.5f, 0.09f, 0f)
        events += GameEvent.Respawn
    }

    private fun completeLevel() {
        val allCoins = coinsCollected == totalCoins
        val bonus = lives * Tuning.SCORE_PER_LIFE_LEFT + (if (allCoins) Tuning.SCORE_ALL_COINS else 0)
        score += bonus
        val stars = 1 + (if (allCoins) 1 else 0) + (if (deaths == 0) 1 else 0)
        state = GameState.COMPLETE
        player.visible = false
        events += GameEvent.LevelComplete(
            LevelResult(
                levelIndex = levelIndex,
                totalScore = score,
                levelScore = score - scoreAtStart,
                bonus = bonus,
                coins = coinsCollected,
                totalCoins = totalCoins,
                livesLeft = lives,
                deaths = deaths,
                timeSeconds = levelTime,
                stars = stars,
            )
        )
    }

    // ------------------------------------------------------------------ visual effects

    private fun animateProps(h: Float) {
        for (s in level.springs) if (s.bounceAnim > 0f) s.bounceAnim = (s.bounceAnim - h).coerceAtLeast(0f)
        for (cp in level.checkpoints) if (cp.active) cp.raise = approach(cp.raise, 1f, h * 2.5f)
        for (r in level.rings) if (r.flash > 0f) r.flash = (r.flash - h * 2f).coerceAtLeast(0f)
        level.exit?.let { if (it.open) it.openAnim = approach(it.openAnim, 1f, h * 1.5f) }
    }

    private fun updateEffects(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val pt = particles[i]
            pt.life -= dt
            if (pt.life <= 0f) {
                particles[i] = particles[particles.size - 1]
                particles.removeAt(particles.size - 1)
            } else {
                pt.vy += pt.gravity * dt
                pt.x += pt.vx * dt
                pt.y += pt.vy * dt
            }
            i--
        }
        var j = popups.size - 1
        while (j >= 0) {
            val pop = popups[j]
            pop.life -= dt
            if (pop.life <= 0f) popups.removeAt(j) else pop.y -= 1.1f * dt
            j--
        }
    }

    private fun burst(x: Float, y: Float, count: Int, color: Int, speed: Float, life: Float, size: Float, gravity: Float) {
        if (particles.size > MAX_PARTICLES) return
        repeat(count) {
            val angle = random.nextFloat() * 2f * PI.toFloat()
            val s = speed * (0.35f + 0.65f * random.nextFloat())
            val l = life * (0.6f + 0.4f * random.nextFloat())
            particles += Particle(x, y, cos(angle) * s, sin(angle) * s - speed * 0.25f, l, l, color, size, gravity)
        }
    }

    private fun dust(x: Float, y: Float, count: Int) {
        if (particles.size > MAX_PARTICLES) return
        repeat(count) {
            val vx = (random.nextFloat() - 0.5f) * 2.4f
            val vy = -random.nextFloat() * 1.2f
            val l = 0.25f + random.nextFloat() * 0.2f
            particles += Particle(x + vx * 0.1f, y - 0.05f, vx, vy, l, l, DUST, 0.08f, 2f)
        }
    }

    companion object {
        private const val EPS = 0.001f
        private const val MAX_PARTICLES = 300

        // ARGB colours shared with the renderer.
        const val GOLD = 0xFFFFD23F.toInt()
        const val RED = 0xFFE53935.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GREEN = 0xFF5BE36B.toInt()
        const val DUST = 0xFFE8D8B8.toInt()
    }
}
