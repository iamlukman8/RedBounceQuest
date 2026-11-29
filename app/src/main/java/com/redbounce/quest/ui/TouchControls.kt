package com.redbounce.quest.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.redbounce.quest.game.GameInput

private enum class Control { NONE, LEFT, RIGHT, JUMP }

/**
 * Transparent on-screen buttons: ◀ ▶ at the bottom left, jump at the bottom right.
 *
 * One touch layer tracks every finger at once, so you can hold a direction and jump
 * at the same time, and slide your thumb from ◀ to ▶ without lifting it.
 * The touch areas are larger than the drawn buttons so they're easy to hit.
 */
@Composable
fun TouchControls(input: GameInput, modifier: Modifier = Modifier) {
    var leftDown by remember { mutableStateOf(false) }
    var rightDown by remember { mutableStateOf(false) }
    var jumpDown by remember { mutableStateOf(false) }

    // Let go of everything when the controls disappear (pause, level end...).
    DisposableEffect(input) {
        onDispose {
            input.touchLeft = false
            input.touchRight = false
            input.touchJump = false
        }
    }

    BoxWithConstraints(modifier) {
        val buttonSize = minOf(maxHeight * 0.24f, 108.dp)
        val margin = 22.dp
        val density = LocalDensity.current
        val sizePx = with(density) { buttonSize.toPx() }
        val marginPx = with(density) { margin.toPx() }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(sizePx, marginPx) {
                    val leftCenter = marginPx + sizePx / 2f
                    val rightCenter = marginPx * 1.6f + sizePx * 1.5f
                    fun controlAt(pos: Offset): Control {
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        if (pos.y < h * 0.4f) return Control.NONE
                        if (pos.x < rightCenter + sizePx * 0.9f) {
                            return if (pos.x < (leftCenter + rightCenter) / 2f) Control.LEFT else Control.RIGHT
                        }
                        if (pos.x > w * 0.55f) return Control.JUMP
                        return Control.NONE
                    }
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            var l = false
                            var r = false
                            var j = false
                            for (change in event.changes) {
                                if (!change.pressed) continue
                                when (controlAt(change.position)) {
                                    Control.LEFT -> l = true
                                    Control.RIGHT -> r = true
                                    Control.JUMP -> j = true
                                    Control.NONE -> Unit
                                }
                            }
                            if (j && !input.touchJump) input.registerJumpPress()
                            input.touchLeft = l
                            input.touchRight = r
                            input.touchJump = j
                            leftDown = l
                            rightDown = r
                            jumpDown = j
                        }
                    }
                }
        )

        ControlButton(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = margin, bottom = margin)
                .size(buttonSize),
            pressed = leftDown,
            control = Control.LEFT,
        )
        ControlButton(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = margin * 1.6f + buttonSize, bottom = margin)
                .size(buttonSize),
            pressed = rightDown,
            control = Control.RIGHT,
        )
        ControlButton(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = margin, bottom = margin)
                .size(buttonSize * 1.12f),
            pressed = jumpDown,
            control = Control.JUMP,
        )
    }
}

@Composable
private fun ControlButton(modifier: Modifier, pressed: Boolean, control: Control) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = center
        drawCircle(Color.White.copy(alpha = if (pressed) 0.38f else 0.15f), r, c)
        drawCircle(
            Color.White.copy(alpha = if (pressed) 0.95f else 0.55f),
            r - 2.dp.toPx(),
            c,
            style = Stroke(width = 3.dp.toPx()),
        )
        val s = r * 0.4f
        val arrow = Path()
        when (control) {
            Control.LEFT -> {
                arrow.moveTo(c.x - s, c.y)
                arrow.lineTo(c.x + s * 0.7f, c.y - s)
                arrow.lineTo(c.x + s * 0.7f, c.y + s)
            }
            Control.RIGHT -> {
                arrow.moveTo(c.x + s, c.y)
                arrow.lineTo(c.x - s * 0.7f, c.y - s)
                arrow.lineTo(c.x - s * 0.7f, c.y + s)
            }
            else -> {
                arrow.moveTo(c.x, c.y - s)
                arrow.lineTo(c.x + s, c.y + s * 0.7f)
                arrow.lineTo(c.x - s, c.y + s * 0.7f)
            }
        }
        arrow.close()
        drawPath(arrow, Color.White.copy(alpha = if (pressed) 1f else 0.75f))
    }
}
