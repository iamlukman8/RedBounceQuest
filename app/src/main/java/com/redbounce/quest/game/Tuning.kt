package com.redbounce.quest.game

/**
 * All gameplay numbers live here so they are easy to tweak.
 *
 * Units: distances are measured in TILES (1 tile = one brick), time in SECONDS.
 * The y axis points DOWN, like the screen.
 */
object Tuning {
    // ---- Player body ----
    const val PLAYER_RADIUS = 0.38f

    // ---- Gravity & jumping ----
    const val GRAVITY = 32f              // tiles / s²
    const val MAX_FALL_SPEED = 18f       // terminal velocity
    const val JUMP_VELOCITY = 13f        // gives a jump about 2.6 tiles high
    const val JUMP_CUT_FACTOR = 0.45f    // releasing jump early makes a shorter hop
    const val SPRING_VELOCITY = 20f      // springs launch about 6 tiles high
    const val COYOTE_TIME = 0.10f        // can still jump shortly after rolling off a ledge
    const val JUMP_BUFFER_TIME = 0.13f   // a jump pressed just before landing still counts

    // ---- Running ----
    const val MAX_RUN_SPEED = 6.2f
    const val GROUND_ACCEL = 38f
    const val AIR_ACCEL = 24f
    const val TURN_BOOST = 1.8f          // extra grip when reversing direction
    const val GROUND_FRICTION = 26f
    const val AIR_DRAG = 5f

    // ---- Landing bounce (it's a ball!) ----
    const val BOUNCE_MIN_IMPACT = 13f    // only big falls bounce
    const val BOUNCE_RESTITUTION = 0.24f
    const val BOUNCE_JUMP_GRACE = 0.25f  // jumping is still allowed during the small bounce
    const val LAND_SOUND_MIN_IMPACT = 6f

    // ---- Lives, timers, scoring ----
    const val START_LIVES = 3
    const val DEATH_DURATION = 1.15f
    const val RESPAWN_INVULNERABILITY = 1.6f
    const val EXIT_DURATION = 0.95f

    const val SCORE_COIN = 10
    const val SCORE_RING = 50
    const val SCORE_CHECKPOINT = 25
    const val SCORE_PER_LIFE_LEFT = 100
    const val SCORE_ALL_COINS = 500

    // ---- Moving things ----
    const val ENEMY_H_AMPLITUDE = 2.5f
    const val ENEMY_V_AMPLITUDE = 2.0f
    const val ENEMY_SPEED = 1.7f         // radians / s of the back-and-forth motion
    const val ENEMY_RADIUS = 0.36f

    const val PLATFORM_WIDTH = 2f
    const val PLATFORM_THICKNESS = 0.45f
    const val PLATFORM_H_AMPLITUDE = 2.5f
    const val PLATFORM_V_AMPLITUDE = 2.0f
    const val PLATFORM_SPEED = 1.1f

    // ---- Simulation ----
    const val MAX_STEP = 1f / 120f       // physics runs in small steps for stability
    const val MAX_FRAME_DT = 0.1f        // ignore huge hiccups (e.g. after a pause)
}
