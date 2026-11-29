package com.redbounce.quest.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.redbounce.quest.game.LevelResult
import com.redbounce.quest.game.Levels
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Scrolling sky, bricks and a bouncing ball behind the menus. */
@Composable
fun MenuBackdrop(renderer: GameRenderer) {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now -> time = (now - start) / 1_000_000_000f }
        }
    }
    Canvas(Modifier.fillMaxSize()) { renderer.drawMenuBackdrop(this, time) }
}

@Composable
private fun GameTitle() {
    val transition = rememberInfiniteTransition(label = "title")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "bob",
    )
    Column(
        Modifier.offset(y = (bob * 6f).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("RED BOUNCE", style = retroText(44.sp, RetroColors.Red, shadow = 6f))
        Text("QUEST", style = retroText(34.sp, RetroColors.Gold, shadow = 5f))
    }
}

// ---------------------------------------------------------------------------- main menu

@Composable
fun MainMenuScreen(
    renderer: GameRenderer,
    highScore: Int,
    unlockedLevels: Int,
    soundOn: Boolean,
    musicOn: Boolean,
    onPlay: () -> Unit,
    onLevels: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        MenuBackdrop(renderer)
        Row(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                GameTitle()
                Spacer(Modifier.height(14.dp))
                Text("HIGH SCORE  ${scoreText(highScore)}", style = retroText(16.sp, RetroColors.Gold, 2f))
                Spacer(Modifier.height(6.dp))
                Text("Collect every ring to open the exit!", style = retroText(13.sp, RetroColors.Cream, 2f))
            }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RetroButton(
                    text = if (unlockedLevels > 1) "CONTINUE" else "PLAY",
                    onClick = onPlay,
                    modifier = Modifier.width(250.dp),
                    color = RetroColors.Green,
                    darkColor = RetroColors.GreenDark,
                    fontSize = 20.sp,
                )
                RetroButton(
                    text = "LEVELS",
                    onClick = onLevels,
                    modifier = Modifier.width(250.dp),
                    color = RetroColors.Blue,
                    darkColor = RetroColors.BlueDark,
                )
                Row(Modifier.width(250.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetroButton(
                        text = if (soundOn) "SFX ON" else "SFX OFF",
                        onClick = onToggleSound,
                        modifier = Modifier.weight(1f),
                        color = if (soundOn) RetroColors.Red else RetroColors.Gray,
                        darkColor = if (soundOn) RetroColors.RedDark else RetroColors.GrayDark,
                        fontSize = 14.sp,
                    )
                    RetroButton(
                        text = if (musicOn) "MUSIC ON" else "MUSIC OFF",
                        onClick = onToggleMusic,
                        modifier = Modifier.weight(1f),
                        color = if (musicOn) RetroColors.Red else RetroColors.Gray,
                        darkColor = if (musicOn) RetroColors.RedDark else RetroColors.GrayDark,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------- level select

@Composable
fun LevelSelectScreen(
    renderer: GameRenderer,
    unlockedLevels: Int,
    starsFor: (Int) -> Int,
    onPick: (Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val perRow = 3
    val levelCount = Levels.all.size
    val rowCount = (levelCount + perRow - 1) / perRow
    Box(Modifier.fillMaxSize()) {
        MenuBackdrop(renderer)
        Box(Modifier.fillMaxSize().background(Color(0x66000000)))
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RetroButton(
                    text = "< BACK",
                    onClick = onBack,
                    modifier = Modifier.width(120.dp),
                    color = RetroColors.Gray,
                    darkColor = RetroColors.GrayDark,
                    height = 40.dp,
                    fontSize = 15.sp,
                )
                Text("SELECT LEVEL", style = retroText(26.sp, RetroColors.Gold), modifier = Modifier.weight(1f))
                Spacer(Modifier.width(120.dp))
            }
            Spacer(Modifier.height(8.dp))
            for (row in 0 until rowCount) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    for (col in 0 until perRow) {
                        val index = row * perRow + col
                        if (index < levelCount) {
                            LevelCard(
                                number = index + 1,
                                name = Levels.all[index].name,
                                unlocked = index < unlockedLevels,
                                stars = starsFor(index),
                                onClick = { onPick(index) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelCard(number: Int, name: String, unlocked: Boolean, stars: Int, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .background(if (unlocked) Color(0xE6C8362B) else Color(0xCC2E3240), shape)
            .border(3.dp, if (unlocked) RetroColors.Gold else RetroColors.Gray, shape)
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("$number", style = retroText(30.sp, if (unlocked) Color.White else Color(0xFF8A90A0)))
        Text(name.uppercase(), style = retroText(12.sp, RetroColors.Cream, 2f), maxLines = 1)
        Spacer(Modifier.height(4.dp))
        if (unlocked) {
            Text(starsText(stars), style = retroText(20.sp, RetroColors.Gold, 2f))
        } else {
            Text("LOCKED", style = retroText(13.sp, Color(0xFFB0B6C3), 2f))
        }
    }
}

// ---------------------------------------------------------------------------- in-game pop-ups

@Composable
fun PauseMenu(
    soundOn: Boolean,
    musicOn: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onMenu: () -> Unit,
) {
    Scrim {
        RetroPanel(Modifier.width(420.dp)) {
            Text("PAUSED", style = retroText(30.sp, RetroColors.Gold))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RetroButton("RESUME", onResume, Modifier.weight(1f), RetroColors.Green, RetroColors.GreenDark)
                RetroButton("RESTART", onRestart, Modifier.weight(1f), RetroColors.Blue, RetroColors.BlueDark)
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RetroButton(
                    if (soundOn) "SFX ON" else "SFX OFF", onToggleSound, Modifier.weight(1f),
                    if (soundOn) RetroColors.Red else RetroColors.Gray,
                    if (soundOn) RetroColors.RedDark else RetroColors.GrayDark,
                    fontSize = 15.sp,
                )
                RetroButton(
                    if (musicOn) "MUSIC ON" else "MUSIC OFF", onToggleMusic, Modifier.weight(1f),
                    if (musicOn) RetroColors.Red else RetroColors.Gray,
                    if (musicOn) RetroColors.RedDark else RetroColors.GrayDark,
                    fontSize = 15.sp,
                )
            }
            Spacer(Modifier.height(4.dp))
            RetroButton("MAIN MENU", onMenu, Modifier.fillMaxWidth(), RetroColors.Gray, RetroColors.GrayDark)
        }
    }
}

@Composable
fun LevelCompleteMenu(
    result: LevelResult,
    isLastLevel: Boolean,
    newHighScore: Boolean,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onMenu: () -> Unit,
    onStarShown: () -> Unit,
) {
    var shownStars by remember(result) { mutableIntStateOf(0) }
    LaunchedEffect(result) {
        delay(250)
        repeat(result.stars) {
            delay(330)
            shownStars++
            onStarShown()
        }
    }
    Scrim {
        RetroPanel(Modifier.width(460.dp)) {
            Text(if (isLastLevel) "YOU BEAT THE GAME!" else "LEVEL COMPLETE!", style = retroText(26.sp, RetroColors.Gold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until 3) {
                    val scale by animateFloatAsState(
                        targetValue = if (i < shownStars) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.4f, stiffness = 300f),
                        label = "star$i",
                    )
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Text("☆", style = retroText(40.sp, Color(0x66FFFFFF), 2f))
                        Text(
                            "★",
                            style = retroText(40.sp, RetroColors.Gold, 2f),
                            modifier = Modifier.graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        )
                    }
                }
            }
            StatLine("COINS", "${result.coins}/${result.totalCoins}")
            StatLine("BONUS", "+${result.bonus}")
            StatLine("SCORE", scoreText(result.totalScore), RetroColors.Gold)
            if (newHighScore) Text("NEW HIGH SCORE!", style = retroText(14.sp, RetroColors.Mint, 2f))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RetroButton("MENU", onMenu, Modifier.weight(1f), RetroColors.Gray, RetroColors.GrayDark, fontSize = 16.sp)
                RetroButton("REPLAY", onReplay, Modifier.weight(1f), RetroColors.Blue, RetroColors.BlueDark, fontSize = 16.sp)
                RetroButton(
                    if (isLastLevel) "FINISH" else "NEXT >",
                    if (isLastLevel) onMenu else onNext,
                    Modifier.weight(1f), RetroColors.Green, RetroColors.GreenDark, fontSize = 16.sp,
                )
            }
        }
    }
}

@Composable
fun GameOverMenu(
    score: Int,
    highScore: Int,
    newHighScore: Boolean,
    onRetry: () -> Unit,
    onMenu: () -> Unit,
) {
    Scrim {
        RetroPanel(Modifier.width(400.dp)) {
            Text("GAME OVER", style = retroText(34.sp, Color(0xFFFF5A4E)))
            Spacer(Modifier.height(8.dp))
            StatLine("SCORE", scoreText(score), RetroColors.Gold)
            StatLine("BEST", scoreText(highScore))
            if (newHighScore) Text("NEW HIGH SCORE!", style = retroText(14.sp, RetroColors.Mint, 2f))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RetroButton("MENU", onMenu, Modifier.weight(1f), RetroColors.Gray, RetroColors.GrayDark)
                RetroButton("RETRY", onRetry, Modifier.weight(1f), RetroColors.Green, RetroColors.GreenDark)
            }
        }
    }
}

/** "LEVEL 1 / BRICK MEADOW" title shown for a moment when a level starts. */
@Composable
fun LevelBanner(levelNumber: Int, name: String, rings: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("LEVEL $levelNumber", style = retroText(22.sp, RetroColors.Gold))
        Text(name.uppercase(), style = retroText(32.sp, Color.White, 4f))
        Text("Collect $rings rings to open the exit", style = retroText(14.sp, RetroColors.Cream, 2f))
    }
}
