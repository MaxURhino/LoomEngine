package net.maxurhino.loom_engine.launchers

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter
import net.maxurhino.loom_engine.Main
import net.maxurhino.loom_engine.backend.utils.Flags
import net.maxurhino.loom_engine.backend.utils.NativeAPI

fun main() {
    val config = Lwjgl3ApplicationConfiguration()

    config.setTitle("Friday Night Funkin' - Loom Engine")
    config.setWindowedMode(Flags.GAME_WIDTH, Flags.GAME_HEIGHT)
    config.useVsync(true)
    config.setForegroundFPS(240)
    config.setWindowListener(object : Lwjgl3WindowAdapter() {
        override fun created(window: Lwjgl3Window) {
            NativeAPI.setDarkMode(window.windowHandle, true)
        }
    })

    Lwjgl3Application(Main(), config)
}