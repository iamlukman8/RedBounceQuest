package com.redbounce.quest.game

/**
 * Things that happened during a frame. The UI reads these to play sounds
 * and to show the level-complete / game-over screens.
 */
sealed interface GameEvent {
    data object Jump : GameEvent
    data object Land : GameEvent
    data object Coin : GameEvent
    data object Ring : GameEvent
    data object ExitOpened : GameEvent
    data object Checkpoint : GameEvent
    data object Spring : GameEvent
    data object Death : GameEvent
    data object Respawn : GameEvent
    data object EnterExit : GameEvent
    data class LevelComplete(val result: LevelResult) : GameEvent
    data object GameOver : GameEvent
}

/** Summary shown on the level-complete screen. */
data class LevelResult(
    val levelIndex: Int,
    val totalScore: Int,
    val levelScore: Int,
    val bonus: Int,
    val coins: Int,
    val totalCoins: Int,
    val livesLeft: Int,
    val deaths: Int,
    val timeSeconds: Float,
    val stars: Int,
)
