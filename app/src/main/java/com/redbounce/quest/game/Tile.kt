package com.redbounce.quest.game

/** The static blocks a level is built from. */
enum class Tile(val solid: Boolean) {
    EMPTY(false),
    RED_BRICK(true),
    BROWN_BRICK(true),
    STONE(true),
    BACK_WALL(false),   // dark bricks drawn behind underground passages (not solid)
    SPIKE_UP(false),    // deadly, sits on the floor
    SPIKE_DOWN(false);  // deadly, hangs from a ceiling

    val isSpike: Boolean get() = this == SPIKE_UP || this == SPIKE_DOWN
}
