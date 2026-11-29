package com.redbounce.quest.game

import kotlin.math.PI

/** Colour mood of a level's sky. */
enum class Theme { DAY, AFTERNOON, SUNSET, NIGHT }

/**
 * A level as written in [Levels]: a list of text rows where every character is one tile.
 * Rows may have different lengths; short rows are padded with empty space.
 */
class LevelDef(
    val name: String,
    val theme: Theme,
    val enemySpeed: Float = 1f,     // multiplies how fast spike balls and platforms move
    val map: List<String>,
)

/**
 * The parsed, playable form of a [LevelDef].
 *
 * Map legend:
 * ```
 *  ' '  empty sky            B  red brick (solid)       D  brown brick (solid)
 *  '#'  stone block (solid)  b  dark back wall (decor)  ^  floor spike   v  ceiling spike
 *  P    player start         o  coin                    R  golden ring (collect all!)
 *  C    checkpoint flag      E  exit door               J  spring / jump pad
 *  M    spike ball (moves left-right)                   N  spike ball (moves up-down)
 *  =    moving platform (left-right, 2 tiles wide)      |  moving platform (up-down)
 * ```
 */
class Level(val def: LevelDef) {
    val rows: Int = def.map.size
    val cols: Int = def.map.maxOf { it.length }
    private val tiles = Array(rows * cols) { Tile.EMPTY }

    var spawnX = 1.5f
        private set
    var spawnY = 1.5f
        private set

    val coins = ArrayList<Coin>()
    val rings = ArrayList<Ring>()
    val checkpoints = ArrayList<Checkpoint>()
    val springs = ArrayList<Spring>()
    val spikeBalls = ArrayList<SpikeBall>()
    val platforms = ArrayList<MovingPlatform>()
    var exit: ExitDoor? = null
        private set

    /** Cells that show the dark underground wall behind them (purely visual). */
    private val backWall = BooleanArray(rows * cols)

    init {
        val speed = def.enemySpeed
        for (row in 0 until rows) {
            val line = def.map[row]
            for (col in 0 until cols) {
                val ch = if (col < line.length) line[col] else ' '
                val cx = col + 0.5f
                val cy = row + 0.5f
                // Neighbouring platforms swing in opposite directions so they meet in the middle.
                val platformPhase = if (platforms.size % 2 == 0) 0f else PI.toFloat()
                // Spike balls are staggered so they never all move in step.
                val enemyPhase = spikeBalls.size * 1.3f
                val tile = when (ch) {
                    'B' -> Tile.RED_BRICK
                    'D' -> Tile.BROWN_BRICK
                    '#' -> Tile.STONE
                    'b' -> Tile.BACK_WALL
                    '^' -> Tile.SPIKE_UP
                    'v' -> Tile.SPIKE_DOWN
                    else -> Tile.EMPTY
                }
                tiles[row * cols + col] = tile
                when (ch) {
                    'P' -> { spawnX = cx; spawnY = row + 1f - Tuning.PLAYER_RADIUS - 0.01f }
                    'o' -> coins += Coin(cx, cy)
                    'R' -> rings += Ring(cx, cy)
                    'C' -> checkpoints += Checkpoint(col, row)
                    'E' -> exit = ExitDoor(col, row)
                    'J' -> springs += Spring(col, row)
                    'M' -> spikeBalls += SpikeBall(cx, cy, Axis.HORIZONTAL,
                        Tuning.ENEMY_H_AMPLITUDE, Tuning.ENEMY_SPEED * speed, enemyPhase)
                    'N' -> spikeBalls += SpikeBall(cx, cy, Axis.VERTICAL,
                        Tuning.ENEMY_V_AMPLITUDE, Tuning.ENEMY_SPEED * speed, enemyPhase)
                    '=' -> platforms += MovingPlatform(col.toFloat(), row.toFloat(), Axis.HORIZONTAL,
                        Tuning.PLATFORM_H_AMPLITUDE, Tuning.PLATFORM_SPEED * speed, platformPhase)
                    '|' -> platforms += MovingPlatform(col.toFloat(), row.toFloat(), Axis.VERTICAL,
                        Tuning.PLATFORM_V_AMPLITUDE, Tuning.PLATFORM_SPEED * speed, platformPhase)
                }
            }
        }
        computeBackWall()
    }

    /** Coins, spikes etc. placed inside a cave should have the cave wall behind them, not sky. */
    private fun computeBackWall() {
        for (i in tiles.indices) backWall[i] = tiles[i] == Tile.BACK_WALL
        repeat(4) {
            for (row in 0 until rows) {
                val line = def.map[row]
                for (col in 0 until cols) {
                    val i = row * cols + col
                    if (backWall[i] || tiles[i].solid) continue
                    val ch = if (col < line.length) line[col] else ' '
                    if (ch == ' ') continue
                    if (hasBackWall(col - 1, row) || hasBackWall(col + 1, row) ||
                        hasBackWall(col, row - 1) || hasBackWall(col, row + 1)
                    ) backWall[i] = true
                }
            }
        }
    }

    fun hasBackWall(col: Int, row: Int): Boolean =
        col in 0 until cols && row in 0 until rows && backWall[row * cols + col]

    /** Tile at a grid position. Outside the left/right edges counts as a wall, above and below as empty. */
    fun tileAt(col: Int, row: Int): Tile {
        if (col < 0 || col >= cols) return Tile.STONE
        if (row < 0 || row >= rows) return Tile.EMPTY
        return tiles[row * cols + col]
    }

    fun isSolid(col: Int, row: Int): Boolean = tileAt(col, row).solid
}
