package com.redbounce.quest.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.redbounce.quest.game.GameEngine
import com.redbounce.quest.game.Tuning

/** The numbers shown at the top of the screen. Compose only redraws the HUD when one changes. */
class HudState {
    var lives by mutableIntStateOf(Tuning.START_LIVES)
    var score by mutableIntStateOf(0)
    var coins by mutableIntStateOf(0)
    var totalCoins by mutableIntStateOf(0)
    var rings by mutableIntStateOf(0)
    var totalRings by mutableIntStateOf(0)
    var exitOpen by mutableStateOf(false)

    fun sync(engine: GameEngine) {
        lives = engine.lives
        score = engine.score
        coins = engine.coinsCollected
        totalCoins = engine.totalCoins
        rings = engine.ringsCollected
        totalRings = engine.totalRings
        exitOpen = engine.exitOpen
    }
}

@Composable
fun Hud(
    state: HudState,
    sprites: Sprites,
    showPause: Boolean,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HudChip {
            for (i in 0 until Tuning.START_LIVES) {
                LifeIcon(filled = i < state.lives)
                if (i < Tuning.START_LIVES - 1) Spacer(Modifier.width(5.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        HudChip {
            Image(sprites.coin, contentDescription = "Coins", modifier = Modifier.size(18.dp), filterQuality = FilterQuality.None)
            Spacer(Modifier.width(6.dp))
            Text("${state.coins}/${state.totalCoins}", style = retroText(15.sp, shadow = 2f))
        }
        Spacer(Modifier.width(10.dp))
        HudChip {
            Image(sprites.ring, contentDescription = "Rings", modifier = Modifier.size(width = 11.dp, height = 22.dp), filterQuality = FilterQuality.None)
            Spacer(Modifier.width(6.dp))
            Text(
                "${state.rings}/${state.totalRings}",
                style = retroText(15.sp, if (state.exitOpen) RetroColors.Mint else Color.White, shadow = 2f),
            )
        }
        Spacer(Modifier.weight(1f))
        HudChip {
            Text("SCORE ${scoreText(state.score)}", style = retroText(15.sp, shadow = 2f))
        }
        Spacer(Modifier.width(10.dp))
        if (showPause) PauseButton(onPause) else Spacer(Modifier.size(44.dp))
    }
}

@Composable
private fun HudChip(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .background(Color(0x66000000), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun LifeIcon(filled: Boolean) {
    Canvas(Modifier.size(18.dp)) {
        val r = size.minDimension / 2f
        if (filled) {
            drawCircle(Color(0xFF6E0B0B), r)
            drawCircle(Color(0xFFE53935), r * 0.82f)
            drawCircle(Color(0xFFFF8A80), r * 0.3f, center + Offset(-r * 0.3f, -r * 0.3f))
        } else {
            drawCircle(Color(0x55FFFFFF), r)
            drawCircle(Color(0x55000000), r * 0.75f)
        }
    }
}

@Composable
private fun PauseButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(44.dp)
            .clip(shape)
            .background(Color(0x33FFFFFF))
            .border(2.dp, Color(0x99FFFFFF), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row {
            Box(Modifier.size(width = 6.dp, height = 18.dp).background(Color.White, RoundedCornerShape(1.dp)))
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(width = 6.dp, height = 18.dp).background(Color.White, RoundedCornerShape(1.dp)))
        }
    }
}
