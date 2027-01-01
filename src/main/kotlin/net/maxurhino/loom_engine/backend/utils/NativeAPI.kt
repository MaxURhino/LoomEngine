package net.maxurhino.loom_engine.backend.utils

import net.maxurhino.loom_engine.backend.utils.natives.*
import org.joml.Vector3i
import org.lwjgl.system.Platform
import java.awt.Color

object NativeAPI {
    @JvmStatic
    fun setDarkMode(window: Long, enable: Boolean) {
        when (Platform.get()) {
            Platform.WINDOWS -> Windows.setDarkMode(window, enable)
            Platform.MACOSX -> TODO()
            Platform.LINUX -> Linux.setDarkMode(window, enable)
            Platform.FREEBSD -> TODO()
        }
    }

    private fun toVec(color: Color): Vector3i {
        return Vector3i(color.red, color.green, color.blue)
    }

    @JvmStatic
    fun setWindowBorderColor(window: Long, color: Color, setHeader: Boolean = true, setBorder: Boolean = true) {
        val col = toVec(color)
        when (Platform.get()) {
            Platform.WINDOWS -> Windows.setWindowBorderColor(window, col, setHeader, setBorder)
            Platform.MACOSX -> TODO()
            Platform.LINUX -> Linux.setWindowBorderColor(window, col, setHeader, setBorder)
            Platform.FREEBSD -> TODO()
        }
    }
}