package com.redbounce.quest.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.redbounce.quest.audio.SoundManager
import com.redbounce.quest.audio.Sfx
import com.redbounce.quest.data.SaveData
import com.redbounce.quest.game.Levels

/** Which screen is showing. */
private sealed interface Screen {
    data object MainMenu : Screen
    data object LevelSelect : Screen
    data class Playing(val level: Int, val startScore: Int, val runKey: Int) : Screen
}

/** Top of the UI: switches between the main menu, level select and the game. */
@Composable
fun GameApp(sound: SoundManager, save: SaveData) {
    val sprites = remember { Sprites() }
    val renderer = remember(sprites) { GameRenderer(sprites) }
    var screen by remember { mutableStateOf<Screen>(Screen.MainMenu) }
    var runCounter by remember { mutableIntStateOf(0) }
    var soundOn by remember { mutableStateOf(save.soundOn) }
    var musicOn by remember { mutableStateOf(save.musicOn) }

    fun toggleSound() {
        soundOn = !soundOn
        save.soundOn = soundOn
        sound.soundEnabled = soundOn
        sound.play(Sfx.CLICK)
    }

    fun toggleMusic() {
        musicOn = !musicOn
        save.musicOn = musicOn
        sound.musicEnabled = musicOn
        sound.play(Sfx.CLICK)
    }

    fun startLevel(level: Int, startScore: Int) {
        runCounter++
        screen = Screen.Playing(level, startScore, runCounter)
    }

    Crossfade(targetState = screen, animationSpec = tween(250), label = "screen") { current ->
        when (current) {
            Screen.MainMenu -> MainMenuScreen(
                renderer = renderer,
                highScore = save.highScore,
                unlockedLevels = save.unlockedLevels,
                soundOn = soundOn,
                musicOn = musicOn,
                onPlay = {
                    sound.play(Sfx.CLICK)
                    startLevel((save.unlockedLevels - 1).coerceIn(0, Levels.all.lastIndex), 0)
                },
                onLevels = {
                    sound.play(Sfx.CLICK)
                    screen = Screen.LevelSelect
                },
                onToggleSound = { toggleSound() },
                onToggleMusic = { toggleMusic() },
            )

            Screen.LevelSelect -> LevelSelectScreen(
                renderer = renderer,
                unlockedLevels = save.unlockedLevels,
                starsFor = { save.stars(it) },
                onPick = { level ->
                    sound.play(Sfx.CLICK)
                    startLevel(level, 0)
                },
                onBack = {
                    sound.play(Sfx.CLICK)
                    screen = Screen.MainMenu
                },
            )

            is Screen.Playing -> GameScreen(
                levelIndex = current.level,
                startScore = current.startScore,
                runKey = current.runKey,
                sprites = sprites,
                renderer = renderer,
                sound = sound,
                save = save,
                soundOn = soundOn,
                musicOn = musicOn,
                onToggleSound = { toggleSound() },
                onToggleMusic = { toggleMusic() },
                onRestart = {
                    sound.play(Sfx.CLICK)
                    startLevel(current.level, current.startScore)
                },
                onNextLevel = { total ->
                    sound.play(Sfx.CLICK)
                    if (current.level < Levels.all.lastIndex) {
                        startLevel(current.level + 1, total)
                    } else {
                        screen = Screen.MainMenu
                    }
                },
                onMenu = {
                    sound.play(Sfx.CLICK)
                    screen = Screen.MainMenu
                },
            )
        }
    }
}
