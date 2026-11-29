package com.redbounce.quest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The game's colour palette for menus and HUD. */
object RetroColors {
    val Red = Color(0xFFE53935)
    val RedDark = Color(0xFF8E1F1A)
    val Green = Color(0xFF43A047)
    val GreenDark = Color(0xFF1B5E20)
    val Blue = Color(0xFF1E88E5)
    val BlueDark = Color(0xFF0D3C7A)
    val Gold = Color(0xFFFFC933)
    val Gray = Color(0xFF6B7385)
    val GrayDark = Color(0xFF2E3240)
    val Panel = Color(0xF0141A33)
    val Cream = Color(0xFFFFF3D6)
    val Mint = Color(0xFF7CFF8A)
}

/** Chunky monospace text with a hard drop shadow, for an arcade look. */
fun retroText(size: TextUnit, color: Color = Color.White, shadow: Float = 3f, align: TextAlign = TextAlign.Center) =
    TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Black,
        fontSize = size,
        color = color,
        textAlign = align,
        shadow = Shadow(color = Color(0xCC000000), offset = Offset(shadow, shadow), blurRadius = 0f),
    )

private fun Color.lighten(amount: Float = 0.3f) = lerp(this, Color.White, amount)

/** A raised arcade button that sinks in when pressed. */
@Composable
fun RetroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = RetroColors.Red,
    darkColor: Color = RetroColors.RedDark,
    height: Dp = 48.dp,
    fontSize: TextUnit = 18.sp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth = 5.dp
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier
            .height(height + depth)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .background(darkColor, shape)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = if (pressed) depth else 0.dp)
                .background(Brush.verticalGradient(listOf(color.lighten(), color)), shape)
                .border(2.dp, Color(0x40000000), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = retroText(fontSize, shadow = 2f), maxLines = 1)
        }
    }
}

/** Dark rounded panel with a gold border, used by every pop-up menu. */
@Composable
fun RetroPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .background(RetroColors.Panel, shape)
            .border(4.dp, RetroColors.Gold, shape)
            .padding(horizontal = 26.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** Darkens the game behind a pop-up and centres the pop-up. */
@Composable
fun Scrim(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** "LABEL ........ value" line used in result screens. */
@Composable
fun StatLine(label: String, value: String, valueColor: Color = Color.White) {
    Row(Modifier.width(280.dp).padding(vertical = 2.dp)) {
        Text(label, style = retroText(15.sp, RetroColors.Cream, 2f, TextAlign.Start), modifier = Modifier.weight(1f))
        Text(value, style = retroText(15.sp, valueColor, 2f, TextAlign.End))
    }
}

fun starsText(stars: Int): String = buildString { repeat(3) { append(if (it < stars) '★' else '☆') } }

fun scoreText(score: Int): String = score.toString().padStart(6, '0')
