package com.redbounce.quest.data

import android.content.Context

/** Stores progress and settings on the device (no account, works offline). */
class SaveData(context: Context) {

    private val prefs = context.getSharedPreferences("red_bounce_quest", Context.MODE_PRIVATE)

    /** How many levels can be played (1 = only the first). */
    var unlockedLevels: Int
        get() = prefs.getInt(KEY_UNLOCKED, 1)
        set(value) = prefs.edit().putInt(KEY_UNLOCKED, value).apply()

    var highScore: Int
        get() = prefs.getInt(KEY_HIGH_SCORE, 0)
        set(value) = prefs.edit().putInt(KEY_HIGH_SCORE, value).apply()

    var soundOn: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    var musicOn: Boolean
        get() = prefs.getBoolean(KEY_MUSIC, true)
        set(value) = prefs.edit().putBoolean(KEY_MUSIC, value).apply()

    /** Best star rating (0-3) earned on a level. */
    fun stars(levelIndex: Int): Int = prefs.getInt("stars_$levelIndex", 0)

    /** Records a finished level. Returns true if this run set a new high score. */
    fun recordLevelComplete(levelIndex: Int, stars: Int, totalScore: Int, levelCount: Int): Boolean {
        val editor = prefs.edit()
        if (stars > stars(levelIndex)) editor.putInt("stars_$levelIndex", stars)
        val unlock = (levelIndex + 2).coerceAtMost(levelCount)
        if (unlock > unlockedLevels) editor.putInt(KEY_UNLOCKED, unlock)
        val newHigh = totalScore > highScore
        if (newHigh) editor.putInt(KEY_HIGH_SCORE, totalScore)
        editor.apply()
        return newHigh
    }

    /** Records the score of a run that ended in game over. Returns true if it is a new high score. */
    fun recordScore(totalScore: Int): Boolean {
        if (totalScore <= highScore) return false
        highScore = totalScore
        return true
    }

    private companion object {
        const val KEY_UNLOCKED = "unlocked_levels"
        const val KEY_HIGH_SCORE = "high_score"
        const val KEY_SOUND = "sound_on"
        const val KEY_MUSIC = "music_on"
    }
}
