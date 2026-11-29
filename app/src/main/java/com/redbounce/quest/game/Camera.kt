package com.redbounce.quest.game

import kotlin.math.exp

/**
 * Smoothly follows the player. [x] and [y] are the top-left corner of the view, in tiles.
 * The renderer tells the camera how many tiles fit on screen via [setViewSize].
 */
class Camera {
    var x = 0f
        private set
    var y = 0f
        private set
    var viewWidth = 20f
        private set
    var viewHeight = 11f
        private set

    private var lookAhead = 0f

    fun setViewSize(widthTiles: Float, heightTiles: Float) {
        viewWidth = widthTiles
        viewHeight = heightTiles
    }

    fun snapTo(player: Player, level: Level) {
        lookAhead = 0f
        x = clampX(player.x - viewWidth / 2f, level)
        y = clampY(player.y - viewHeight * 0.55f, level)
    }

    fun follow(player: Player, level: Level, dt: Float) {
        // Look a little ahead in the direction the ball is rolling.
        val lookTarget = (player.vx / Tuning.MAX_RUN_SPEED) * viewWidth * 0.12f
        lookAhead += (lookTarget - lookAhead) * (1f - exp(-2.5f * dt))

        val targetX = clampX(player.x + lookAhead - viewWidth / 2f, level)
        val targetY = clampY(player.y - viewHeight * 0.55f, level)
        x += (targetX - x) * (1f - exp(-7f * dt))
        y += (targetY - y) * (1f - exp(-5f * dt))
    }

    private fun clampX(value: Float, level: Level): Float {
        val max = level.cols - viewWidth
        return if (max <= 0f) max / 2f else value.coerceIn(0f, max)
    }

    private fun clampY(value: Float, level: Level): Float {
        val max = level.rows - viewHeight
        // If the level is shorter than the screen, keep the ground at the bottom and show sky above.
        return if (max <= 0f) max else value.coerceIn(0f, max)
    }
}
