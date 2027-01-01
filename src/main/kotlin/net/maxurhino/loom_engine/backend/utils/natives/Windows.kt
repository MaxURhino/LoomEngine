package net.maxurhino.loom_engine.backend.utils.natives

import org.joml.Vector3i
import org.lwjgl.glfw.GLFWNativeWin32
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.*
import java.lang.invoke.MethodHandle

object Windows {
    private val SET_ATTRIBUTE: MethodHandle = Linker.nativeLinker().downcallHandle(
        SymbolLookup.libraryLookup("dwmapi", Arena.global())
            .find("DwmSetWindowAttribute").orElseThrow(),
        FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, ADDRESS, JAVA_INT)
    )

    @JvmStatic
    fun getNativeHandle(glfwWindow: Long): Long {
        return GLFWNativeWin32.glfwGetWin32Window(glfwWindow)
    }

    @JvmStatic
    fun setDarkMode(window: Long, enable: Boolean) {
        val hwnd = getNativeHandle(window)

        val darkMode: Int = if (enable) 1 else 0

        if (DwmSetWindowAttribute(hwnd, 19, darkMode, Int.SIZE_BYTES) != 0) {
            DwmSetWindowAttribute(hwnd, 20, darkMode, Int.SIZE_BYTES)
        }
    }

    @JvmStatic
    fun setWindowBorderColor(window: Long, color: Vector3i, setHeader: Boolean = true, setBorder: Boolean = true) {
        val hwnd = getNativeHandle(window)

        val finalColor = RGB(color)

        if (setHeader) DwmSetWindowAttribute(hwnd, 35, finalColor, Int.SIZE_BYTES)
        if (setBorder) DwmSetWindowAttribute(hwnd, 34, finalColor, Int.SIZE_BYTES)
    }

    @JvmStatic
    fun setWindowTitleColor(window: Long, color: Vector3i) {
        val hwnd = getNativeHandle(window)
        val finalColor = RGB(color)
        DwmSetWindowAttribute(hwnd, 36, finalColor, Int.SIZE_BYTES)
    }

    private fun RGB(color: Vector3i): Int {
        return RGB(color.x, color.y, color.z)
    }

    private fun RGB(r: Int, g: Int, b: Int): Int {
        return r or (g shl 8) or (b shl 16)
    }

    private fun DwmSetWindowAttribute(hwnd: Long, attribute: Int, value: Int, size: Int): Int {
        try {
            val arena = Arena.ofConfined()
            val data = arena.allocateFrom(JAVA_INT, value)
            return SET_ATTRIBUTE.invokeExact(
                MemorySegment.ofAddress(hwnd), attribute, data, size) as Int
        } catch (t: Throwable) {
            throw RuntimeException(t)
        }
    }
}