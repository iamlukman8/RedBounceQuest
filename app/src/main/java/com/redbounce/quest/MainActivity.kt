package com.redbounce.quest

import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.redbounce.quest.audio.SoundManager
import com.redbounce.quest.data.SaveData
import com.redbounce.quest.ui.GameApp
import com.redbounce.quest.ui.KeyboardRouter

/** The only Activity: full-screen, landscape, hosts the Compose UI. */
class MainActivity : ComponentActivity() {

    private lateinit var sound: SoundManager
    private lateinit var save: SaveData

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // Draw behind the camera notch too; the HUD keeps clear of it with insets.
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        save = SaveData(this)
        sound = SoundManager(applicationContext).apply {
            soundEnabled = save.soundOn
            musicEnabled = save.musicOn
            load()
        }

        setContent {
            GameApp(sound = sound, save = save)
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onResume() {
        super.onResume()
        sound.onAppResumed()
    }

    override fun onPause() {
        sound.onAppPaused()
        super.onPause()
    }

    override fun onDestroy() {
        sound.release()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        KeyboardRouter.handle(event) || super.dispatchKeyEvent(event)
}
