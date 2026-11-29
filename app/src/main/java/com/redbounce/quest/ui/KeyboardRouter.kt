package com.redbounce.quest.ui

import android.view.KeyEvent
import com.redbounce.quest.game.GameInput

/**
 * Optional keyboard / gamepad support (handy in the emulator):
 * arrows or A/D to roll, Space / Up / W / gamepad A to jump, P / Esc / Start to pause.
 * MainActivity forwards key events here; the game screen sets the targets.
 */
object KeyboardRouter {
    var movementTarget: GameInput? = null
    var onPauseKey: (() -> Unit)? = null

    fun handle(event: KeyEvent): Boolean {
        val down = event.action == KeyEvent.ACTION_DOWN
        val firstPress = down && event.repeatCount == 0

        when (event.keyCode) {
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_BUTTON_START -> {
                val pause = onPauseKey ?: return false
                if (firstPress) pause()
                return true
            }
        }

        val input = movementTarget ?: return false
        return when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> {
                input.keyLeft = down
                true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> {
                input.keyRight = down
                true
            }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_BUTTON_A -> {
                if (firstPress) input.registerJumpPress()
                input.keyJump = down
                true
            }
            else -> false
        }
    }
}
