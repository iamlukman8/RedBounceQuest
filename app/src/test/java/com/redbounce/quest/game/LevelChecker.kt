package com.redbounce.quest.game

import kotlin.math.abs
import kotlin.math.floor

/**
 * Proves a level can be finished by actually playing it with the real physics.
 *
 * Starting from 'P', it tries many moves (roll, short hop, full jump, run-up jump, jump-then-steer)
 * from every spot the ball can stand on, and records where the ball lands and what it picks up.
 * Spike balls are removed and moving platforms are replaced by a row of still platforms covering
 * their whole path ("you can always wait for the platform"), so the result is about the level's
 * layout, not about timing.
 */
object LevelChecker {

    data class Spot(val col: Int, val row: Int)

    class Report(
        val levelIndex: Int,
        val reachedExit: Boolean,
        val missingRings: List<Spot>,
        val missingCoins: List<Spot>,
        val stuckSpots: List<Spot>,
        val spotsVisited: Int,
    ) {
        val ok: Boolean get() = reachedExit && missingRings.isEmpty() && stuckSpots.isEmpty()

        override fun toString(): String = buildString {
            append("Level ${levelIndex + 1} '${Levels.all[levelIndex].name}': ")
            append(if (ok) "OK" else "PROBLEM")
            append(" (spots=$spotsVisited, exit=${if (reachedExit) "reachable" else "UNREACHABLE"}")
            if (missingRings.isNotEmpty()) append(", unreachable rings=$missingRings")
            if (stuckSpots.isNotEmpty()) append(", spots with no way out=$stuckSpots")
            if (missingCoins.isNotEmpty()) append(", unreachable coins=$missingCoins")
            append(")")
        }
    }

    private class Move(val dir: Int, val jumpHold: Float, val runUp: Boolean, val steerDelay: Float)

    private val moves: List<Move> = buildList {
        for (dir in -1..1) {
            for (runUp in listOf(false, true)) {
                if (dir == 0 && runUp) continue
                add(Move(dir, -1f, runUp, 0f))     // roll (or roll off a ledge)
                add(Move(dir, 0.06f, runUp, 0f))   // tiny hop
                add(Move(dir, 0.16f, runUp, 0f))   // medium jump
                add(Move(dir, 10f, runUp, 0f))     // full jump
            }
        }
        for (dir in listOf(-1, 1)) {
            add(Move(dir, 10f, false, 0.2f))       // jump straight up, then steer
            add(Move(dir, 10f, false, 0.4f))
            add(Move(dir, 10f, false, 0.6f))
        }
    }

    private class Outcome(val landing: Spot?, val landingX: Float, val touchedExit: Boolean)

    fun check(levelIndex: Int): Report {
        val proto = Level(Levels.all[levelIndex])
        val exit = proto.exit ?: error("Level ${levelIndex + 1} has no exit 'E'")
        val ringsFound = BooleanArray(proto.rings.size)
        val coinsFound = BooleanArray(proto.coins.size)
        var reachedExit = false

        val start = Spot(floor(proto.spawnX).toInt(), floor(proto.spawnY).toInt())
        val startX = HashMap<Spot, Float>()
        val edges = HashMap<Spot, MutableSet<Spot>>()
        val exitSpots = HashSet<Spot>()
        startX[start] = proto.spawnX
        val queue = ArrayDeque<Spot>()
        queue.addLast(start)

        while (queue.isNotEmpty()) {
            val spot = queue.removeFirst()
            val out = edges.getOrPut(spot) { HashSet() }
            for (move in moves) {
                val o = simulate(levelIndex, startX.getValue(spot), spot.row, move, ringsFound, coinsFound)
                if (o.touchedExit) {
                    reachedExit = true
                    exitSpots += spot
                }
                val landing = o.landing ?: continue
                if (landing != spot) out += landing
                if (landing !in startX) {
                    startX[landing] = o.landingX
                    queue.addLast(landing)
                }
            }
        }

        // Spots from which the exit can never be reached again (the player would be stuck alive).
        val canFinish = HashSet<Spot>(exitSpots)
        var changed = true
        while (changed) {
            changed = false
            for ((from, targets) in edges) {
                if (from !in canFinish && targets.any { it in canFinish }) {
                    canFinish += from
                    changed = true
                }
            }
        }
        val stuck = if (reachedExit) edges.keys.filter { it !in canFinish } else emptyList()

        return Report(
            levelIndex = levelIndex,
            reachedExit = reachedExit,
            missingRings = proto.rings.indices.filter { !ringsFound[it] }
                .map { Spot(floor(proto.rings[it].x).toInt(), floor(proto.rings[it].y).toInt()) },
            missingCoins = proto.coins.indices.filter { !coinsFound[it] }
                .map { Spot(floor(proto.coins[it].x).toInt(), floor(proto.coins[it].y).toInt()) },
            stuckSpots = stuck.sortedWith(compareBy({ it.col }, { it.row })),
            spotsVisited = edges.size,
        )
    }

    private fun simulate(
        levelIndex: Int, x: Float, row: Int, move: Move,
        ringsFound: BooleanArray, coinsFound: BooleanArray,
    ): Outcome {
        val engine = GameEngine(levelIndex)
        freezeMovingThings(engine.level)
        val p = engine.player
        val door = engine.level.exit!!
        p.x = x
        p.y = row + 1f - p.radius - 0.01f
        p.vx = if (move.runUp) move.dir * Tuning.MAX_RUN_SPEED else 0f
        p.onGround = true
        val startSpot = Spot(floor(p.x).toInt(), floor(p.y).toInt())

        if (move.jumpHold >= 0f) {
            engine.input.registerJumpPress()
            engine.input.keyJump = true
        }
        val dt = 1f / 120f
        var t = 0f
        var touchedExit = false
        while (t < 3f) {
            val steering = t >= move.steerDelay
            engine.input.keyLeft = steering && move.dir < 0
            engine.input.keyRight = steering && move.dir > 0
            if (t >= move.jumpHold) engine.input.keyJump = false
            engine.update(dt)
            t += dt

            for (i in ringsFound.indices) if (engine.level.rings[i].collected) ringsFound[i] = true
            for (i in coinsFound.indices) if (engine.level.coins[i].collected) coinsFound[i] = true
            if (abs(door.centerX - p.x) < 0.5f && abs(door.centerY - p.y) < 0.7f) touchedExit = true

            if (engine.state != GameState.PLAYING) {
                return Outcome(null, 0f, touchedExit || engine.state == GameState.EXITING)
            }
            if (t > 0.05f && p.onGround && p.vy == 0f) {
                val here = Spot(floor(p.x).toInt(), floor(p.y).toInt())
                val isRoll = move.jumpHold < 0f
                if (!isRoll || here != startSpot) return Outcome(here, p.x, touchedExit)
            }
        }
        return Outcome(null, 0f, touchedExit)
    }

    private fun freezeMovingThings(level: Level) {
        level.spikeBalls.clear()
        val original = ArrayList(level.platforms)
        level.platforms.clear()
        for (pl in original) {
            val e = pl.extent()
            if (pl.axis == Axis.HORIZONTAL) {
                var px = e[0]
                while (px <= e[2] - pl.width + 0.01f) {
                    level.platforms += MovingPlatform(px, e[1], Axis.HORIZONTAL, 0f, 0f, 0f)
                    px += 0.5f
                }
            } else {
                var py = e[1]
                while (py <= e[3] - pl.thickness + 0.01f) {
                    level.platforms += MovingPlatform(e[0], py, Axis.VERTICAL, 0f, 0f, 0f)
                    py += 1f
                }
            }
        }
    }
}
