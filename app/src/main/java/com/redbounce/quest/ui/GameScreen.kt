package com.redbounce.quest.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.redbounce.quest.audio.SoundManager
import com.redbounce.quest.audio.Sfx
import com.redbounce.quest.data.SaveData
import com.redbounce.quest.game.GameEngine
import com.redbounce.quest.game.GameEvent
import com.redbounce.quest.game.LevelResult
import com.redbounce.quest.game.Levels
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Runs one level: the game loop, drawing, HUD, touch controls and the pop-up menus.
 * A new [runKey] (restart) creates a fresh [GameEngine].
 */
@Composable
fun GameScreen(
    levelIndex: Int,
    startScore: Int,
    runKey: Int,
    sprites: Sprites,
    renderer: GameRenderer,
    sound: SoundManager,
    save: SaveData,
    soundOn: Boolean,
    musicOn: Boolean,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: (totalScore: Int) -> Unit,
    onMenu: () -> Unit,
) {
    val engine = remember(levelIndex, startScore, runKey) { GameEngine(levelIndex, startScore) }
    val hud = remember(engine) { HudState().apply { sync(engine) } }
    val frameTick = remember { mutableLongStateOf(0L) }
    var paused by remember(engine) { mutableStateOf(false) }
    var result by remember(engine) { mutableStateOf<LevelResult?>(null) }
    var gameOver by remember(engine) { mutableStateOf(false) }
    var newHighScore by remember(engine) { mutableStateOf(false) }
    var bannerVisible by remember(engine) { mutableStateOf(true) }
    val playing = !paused && result == null && !gameOver
    val isLastLevel = levelIndex == Levels.all.lastIndex

    fun togglePause() {
        if (result != null || gameOver) return
        paused = !paused
        sound.play(Sfx.CLICK)
    }

    fun handle(event: GameEvent) {
        when (event) {
            GameEvent.Jump -> sound.play(Sfx.JUMP)
            GameEvent.Land -> sound.play(Sfx.LAND)
            GameEvent.Coin -> sound.play(Sfx.COIN)
            GameEvent.Ring -> sound.play(Sfx.RING)
            GameEvent.ExitOpened -> sound.play(Sfx.EXIT_OPEN)
            GameEvent.Checkpoint -> sound.play(Sfx.CHECKPOINT)
            GameEvent.Spring -> sound.play(Sfx.SPRING)
            GameEvent.Death -> sound.play(Sfx.DEATH)
            GameEvent.Respawn -> Unit
            GameEvent.EnterExit -> sound.play(Sfx.ENTER_EXIT)
            is GameEvent.LevelComplete -> {
                sound.playJingle(Sfx.LEVEL_COMPLETE, 2f)
                newHighScore = save.recordLevelComplete(
                    levelIndex = event.result.levelIndex,
                    stars = event.result.stars,
                    totalScore = event.result.totalScore,
                    levelCount = Levels.all.size,
                )
                result = event.result
            }
            GameEvent.GameOver -> {
                sound.playJingle(Sfx.GAME_OVER, 2.5f)
                newHighScore = save.recordScore(engine.score)
                gameOver = true
            }
        }
    }

    // ---- The game loop: one update per screen refresh.
    LaunchedEffect(engine) {
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last != 0L && !paused) {
                    engine.update((now - last) / 1_000_000_000f)
                    engine.drainEvents { handle(it) }
                    hud.sync(engine)
                }
                last = now
                frameTick.longValue = now
            }
        }
    }

    LaunchedEffect(engine) {
        delay(2200)
        bannerVisible = false
    }

    // Pause automatically when the app goes to the background.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (result == null && !gameOver) paused = true
    }

    BackHandler {
        if (result != null || gameOver) onMenu() else togglePause()
    }

    // Keyboard / gamepad support.
    DisposableEffect(engine, playing) {
        if (playing) KeyboardRouter.movementTarget = engine.input
        onDispose {
            if (KeyboardRouter.movementTarget === engine.input) KeyboardRouter.movementTarget = null
            engine.input.keyLeft = false
            engine.input.keyRight = false
            engine.input.keyJump = false
        }
    }
    DisposableEffect(engine) {
        val pauseKey: () -> Unit = { togglePause() }
        KeyboardRouter.onPauseKey = pauseKey
        onDispose {
            if (KeyboardRouter.onPauseKey === pauseKey) KeyboardRouter.onPauseKey = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // Reading the frame counter makes the canvas redraw on every frame.
            frameTick.longValue
            renderer.draw(this, engine)
        }

        if (playing) {
            TouchControls(
                input = engine.input,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout),
            )
        }

        Hud(
            state = hud,
            sprites = sprites,
            showPause = playing,
            onPause = { togglePause() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.displayCutout),
        )

        AnimatedVisibility(
            visible = bannerVisible && playing,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LevelBanner(levelIndex + 1, Levels.all[levelIndex].name, engine.totalRings)
        }

        if (paused) {
            PauseMenu(
                soundOn = soundOn,
                musicOn = musicOn,
                onResume = { togglePause() },
                onRestart = onRestart,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                onMenu = onMenu,
            )
        }

        result?.let { r ->
            LevelCompleteMenu(
                result = r,
                isLastLevel = isLastLevel,
                newHighScore = newHighScore,
                onNext = { onNextLevel(r.totalScore) },
                onReplay = onRestart,
                onMenu = onMenu,
                onStarShown = { sound.play(Sfx.COIN) },
            )
        }

        if (gameOver) {
            GameOverMenu(
                score = engine.score,
                highScore = save.highScore,
                newHighScore = newHighScore,
                onRetry = onRestart,
                onMenu = onMenu,
            )
        }
    }
}
