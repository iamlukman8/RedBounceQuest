package com.redbounce.quest.game

import kotlin.math.sin

/** The red ball. (x, y) is the centre of the ball, in tiles. */
class Player(var x: Float, var y: Float) {
    val radius = Tuning.PLAYER_RADIUS
    var vx = 0f
    var vy = 0f
    var onGround = false
    var facing = 1                  // 1 = right, -1 = left
    var coyoteTimer = 0f
    var jumpBufferTimer = 0f
    var canCutJump = false
    var invulnerableTimer = 0f
    var riding: MovingPlatform? = null

    // Purely visual values used by the renderer
    var squash = 0f                 // > 0 = squashed flat after landing
    var rollAngle = 0f              // radians, grows as the ball rolls
    var visible = true
    var scale = 1f                  // shrinks when entering the exit door

    val left get() = x - radius
    val right get() = x + radius
    val top get() = y - radius
    val bottom get() = y + radius
}

class Coin(val x: Float, val y: Float) {
    var collected = false
    val phase = (x * 0.37f + y * 0.21f)   // so coins don't all spin in sync
}

/** Golden ring. Collect all of them to open the exit door. */
class Ring(val x: Float, val y: Float) {
    var collected = false
    var flash = 0f
}

class Checkpoint(val col: Int, val row: Int) {
    var active = false
    var raise = 0f   // 0..1 flag animation
    val respawnX get() = col + 0.5f
    val respawnY get() = row + 1f - Tuning.PLAYER_RADIUS - 0.01f
}

class Spring(val col: Int, val row: Int) {
    var bounceAnim = 0f   // counts down after the spring fires
}

class ExitDoor(val col: Int, val row: Int) {
    var open = false
    var openAnim = 0f     // 0..1
    val centerX get() = col + 0.5f
    val centerY get() = row + 0.5f
}

enum class Axis { HORIZONTAL, VERTICAL }

/** A spiky ball that swings back and forth. Touching it costs a life. */
class SpikeBall(
    private val originX: Float,
    private val originY: Float,
    private val axis: Axis,
    private val amplitude: Float,
    private val speed: Float,
    private val phase: Float,
) {
    var x = originX
    var y = originY
    val radius = Tuning.ENEMY_RADIUS

    fun update(time: Float) {
        val offset = amplitude * sin(time * speed + phase)
        if (axis == Axis.HORIZONTAL) x = originX + offset else y = originY + offset
    }

    /** The box the ball sweeps through over its whole path: [left, top, right, bottom]. */
    fun extent(): FloatArray = if (axis == Axis.HORIZONTAL)
        floatArrayOf(originX - amplitude - radius, originY - radius, originX + amplitude + radius, originY + radius)
    else
        floatArrayOf(originX - radius, originY - amplitude - radius, originX + radius, originY + amplitude + radius)
}

/** A brick platform that glides back and forth. You can stand on top of it. */
class MovingPlatform(
    private val originX: Float,   // left edge at the centre of its path
    private val originY: Float,   // top edge at the centre of its path
    val axis: Axis,
    private val amplitude: Float,
    private val speed: Float,
    private val phase: Float,
) {
    val width = Tuning.PLATFORM_WIDTH
    val thickness = Tuning.PLATFORM_THICKNESS
    var x = originX
    var y = originY
    var dx = 0f
    var dy = 0f

    init {
        update(0f)
        dx = 0f; dy = 0f
    }

    fun update(time: Float) {
        val offset = amplitude * sin(time * speed + phase)
        val nx = if (axis == Axis.HORIZONTAL) originX + offset else originX
        val ny = if (axis == Axis.VERTICAL) originY + offset else originY
        dx = nx - x
        dy = ny - y
        x = nx
        y = ny
    }

    /** Where the platform could be at the extremes of its path (used by level checks). */
    fun extent(): FloatArray = if (axis == Axis.HORIZONTAL)
        floatArrayOf(originX - amplitude, originY, originX + amplitude + width, originY + thickness)
    else
        floatArrayOf(originX, originY - amplitude, originX + width, originY + amplitude + thickness)
}

/** Small square used for sparkles, dust and the "pop" when the ball is hit. */
class Particle(
    var x: Float, var y: Float,
    var vx: Float, var vy: Float,
    var life: Float,
    val maxLife: Float,
    val color: Int,
    val size: Float,
    val gravity: Float,
)

/** Floating "+10" style text. */
class Popup(var x: Float, var y: Float, val text: String, var life: Float, val color: Int) {
    val maxLife = life
}

/** Moves [value] towards [target] by at most [delta]. */
internal fun approach(value: Float, target: Float, delta: Float): Float =
    if (value < target) minOf(value + delta, target) else maxOf(value - delta, target)
