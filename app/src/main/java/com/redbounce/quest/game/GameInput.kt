package com.redbounce.quest.game

/**
 * What the player is pressing right now. Touch buttons and a keyboard / gamepad
 * write to separate fields so neither can cancel the other.
 */
class GameInput {
    var touchLeft = false
    var touchRight = false
    var touchJump = false

    var keyLeft = false
    var keyRight = false
    var keyJump = false

    /** Counts every jump press, so even a very quick tap between two frames is never lost. */
    var jumpPresses = 0
        private set

    val left: Boolean get() = touchLeft || keyLeft
    val right: Boolean get() = touchRight || keyRight
    val jumpHeld: Boolean get() = touchJump || keyJump

    fun registerJumpPress() {
        jumpPresses++
    }

    fun clear() {
        touchLeft = false; touchRight = false; touchJump = false
        keyLeft = false; keyRight = false; keyJump = false
    }
}
