package com.redbounce.quest.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the core physics and rules on small hand-made test levels. */
class GameEngineTest {

    private fun engineFor(vararg rows: String) =
        GameEngine(0, 0, LevelDef("Test", Theme.DAY, 1f, rows.toList()))

    private fun GameEngine.run(seconds: Float) {
        var t = 0f
        while (t < seconds) {
            update(1f / 60f)
            t += 1f / 60f
        }
    }

    private val flat = arrayOf(
        "                              ",
        "                              ",
        "                              ",
        "                              ",
        "                              ",
        "  P                        E  ",
        "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBB",
    )

    @Test
    fun ballRestsOnTheGround() {
        val e = engineFor(*flat)
        e.run(1f)
        assertTrue(e.player.onGround)
        assertEquals(6f, e.player.bottom, 0.01f)
    }

    @Test
    fun fullJumpIsAboutTwoAndAHalfTilesHigh() {
        val e = engineFor(*flat)
        e.run(0.5f)
        e.input.registerJumpPress()
        e.input.keyJump = true
        var highest = e.player.bottom
        repeat(120) {
            e.update(1f / 120f)
            highest = minOf(highest, e.player.bottom)
        }
        val height = 6f - highest
        assertTrue("jump height was $height", height in 2.4f..2.8f)
    }

    @Test
    fun releasingJumpEarlyGivesASmallerHop() {
        val e = engineFor(*flat)
        e.run(0.5f)
        e.input.registerJumpPress()
        e.input.keyJump = true
        e.update(1f / 60f)
        e.input.keyJump = false
        var highest = e.player.bottom
        repeat(120) {
            e.update(1f / 120f)
            highest = minOf(highest, e.player.bottom)
        }
        assertTrue("short hop was ${6f - highest}", 6f - highest < 1.5f)
    }

    @Test
    fun rollingRightMovesTheBallAndWallsStopIt() {
        val e = engineFor(
            "          ",
            "          ",
            " P    B   ",
            "BBBBBBBBBB",
        )
        e.input.keyRight = true
        e.run(3f)
        assertTrue("ball should stop at the wall, x=${e.player.x}", e.player.right <= 6.001f)
        assertTrue(e.player.x > 5f)
    }

    @Test
    fun spikesCostALifeAndTheBallRespawns() {
        val e = engineFor(
            "            ",
            "            ",
            " P   ^      ",
            "BBBBBBBBBBBB",
        )
        e.input.keyRight = true
        e.run(1.5f)
        assertEquals(Tuning.START_LIVES - 1, e.lives)
        e.input.keyRight = false
        e.run(Tuning.DEATH_DURATION + 0.2f)
        assertEquals(GameState.PLAYING, e.state)
        assertEquals(1.5f, e.player.x, 0.2f)
    }

    @Test
    fun fallingIntoAPitThreeTimesIsGameOver() {
        val e = engineFor(
            "        ",
            " P      ",
            "BBB     ",
        )
        var gameOver = false
        repeat(3) {
            e.input.keyRight = true
            e.run(2.5f)
            e.drainEvents { if (it == GameEvent.GameOver) gameOver = true }
        }
        assertEquals(0, e.lives)
        assertEquals(GameState.GAME_OVER, e.state)
        assertTrue(gameOver)
    }

    @Test
    fun coinsAddScoreAndRingsOpenTheExit() {
        val e = engineFor(
            "                ",
            "                ",
            " P o o R    E   ",
            "BBBBBBBBBBBBBBBB",
        )
        assertTrue(!e.exitOpen)
        e.input.keyRight = true
        e.run(1.2f)
        assertEquals(2, e.coinsCollected)
        assertEquals(1, e.ringsCollected)
        assertTrue(e.exitOpen)
        assertEquals(2 * Tuning.SCORE_COIN + Tuning.SCORE_RING, e.score)

        var result: LevelResult? = null
        e.run(3f)
        e.drainEvents { if (it is GameEvent.LevelComplete) result = it.result }
        assertEquals(GameState.COMPLETE, e.state)
        val r = result!!
        assertEquals(3, r.stars)   // all coins, no deaths
        assertTrue(r.bonus >= Tuning.SCORE_ALL_COINS)
    }

    @Test
    fun closedExitCannotBeEntered() {
        val e = engineFor(
            "                ",
            "            R   ",
            " P    E         ",
            "BBBBBBBBBBBBBBBB",
        )
        e.input.keyRight = true
        e.run(1.5f)
        assertEquals(GameState.PLAYING, e.state)
    }

    @Test
    fun springLaunchesHigh() {
        val e = engineFor(
            "      ",
            "      ",
            "      ",
            "      ",
            "      ",
            "      ",
            "      ",
            " PJ   ",
            "BBBBBB",
        )
        e.input.keyRight = true
        var highest = e.player.bottom
        repeat(240) {
            e.update(1f / 120f)
            highest = minOf(highest, e.player.bottom)
        }
        val height = 8f - highest
        assertTrue("spring height was $height", height > 5f)
    }

    @Test
    fun movingPlatformCarriesTheBall() {
        val e = engineFor(
            "            ",
            "            ",
            "     =      ",
            "            ",
            "            ",
        )
        // Drop the ball onto the platform.
        e.player.x = e.level.platforms[0].x + 1f
        e.player.y = 1f
        e.run(0.4f)
        assertTrue(e.player.onGround)
        val offset = e.player.x - e.level.platforms[0].x
        e.run(1.5f)
        assertEquals(offset, e.player.x - e.level.platforms[0].x, 0.05f)
        assertEquals(e.level.platforms[0].y, e.player.bottom, 0.02f)
    }

    @Test
    fun allLevelsCanBeCompleted() {
        for (i in Levels.all.indices) {
            val report = LevelChecker.check(i)
            assertTrue(report.toString(), report.ok)
        }
    }
}

class LevelLayoutTest {

    private fun boxHitsSolid(level: Level, box: FloatArray): Boolean {
        val c0 = kotlin.math.floor(box[0] + 0.01f).toInt()
        val c1 = kotlin.math.floor(box[2] - 0.01f).toInt()
        val r0 = kotlin.math.floor(box[1] + 0.01f).toInt()
        val r1 = kotlin.math.floor(box[3] - 0.01f).toInt()
        for (r in r0..r1) for (c in c0..c1) if (level.isSolid(c, r)) return true
        return false
    }

    @Test
    fun movingThingsStayInOpenSpace() {
        for ((i, def) in Levels.all.withIndex()) {
            val level = Level(def)
            for (e in level.spikeBalls) {
                assertTrue("Level ${i + 1}: spike ball path ${e.extent().toList()} hits bricks",
                    !boxHitsSolid(level, e.extent()))
            }
            for (p in level.platforms) {
                assertTrue("Level ${i + 1}: platform path ${p.extent().toList()} hits bricks",
                    !boxHitsSolid(level, p.extent()))
            }
        }
    }

    @Test
    fun startAndCheckpointsAreSafe() {
        for ((i, def) in Levels.all.withIndex()) {
            val level = Level(def)
            val safeSpots = listOf(level.spawnX to level.spawnY) +
                level.checkpoints.map { it.respawnX to it.respawnY }
            for ((x, y) in safeSpots) {
                for (e in level.spikeBalls) {
                    val b = e.extent()
                    val dx = maxOf(b[0] - x, 0f, x - b[2])
                    val dy = maxOf(b[1] - y, 0f, y - b[3])
                    assertTrue("Level ${i + 1}: spike ball too close to a start point at $x,$y",
                        dx * dx + dy * dy > 1.5f * 1.5f)
                }
            }
        }
    }
}
