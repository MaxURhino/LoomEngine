package net.maxurhino.loom_engine.backend.utils.natives

import org.joml.Vector3i
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWNativeX11
import java.io.IOException
import java.lang.foreign.*
import java.lang.foreign.ValueLayout.*
import java.lang.invoke.MethodHandle
import java.nio.file.*

object Linux {
    @JvmStatic
    fun setDarkMode(glfwWindow: Long, dark: Boolean) {
        setStringProperty(glfwWindow, "_GTK_THEME_VARIANT", if (dark) "dark" else "light")
    }

    private data class TitleBar(
        val background: Vector3i?,
        val text: Vector3i?
    )

    private val TITLE_BARS = hashMapOf<Long, TitleBar>()

    // KWin only. It can't color the border independently, so setBorder alone does nothing
    @JvmStatic
    fun setWindowBorderColor(glfwWindow: Long, color: Vector3i, setHeader: Boolean, setBorder: Boolean) {
        if (setHeader) applyTitleBar(glfwWindow, TitleBar(Vector3i(color), TITLE_BARS.getOrDefault(glfwWindow, TitleBar(null, null)).text))
        if (setBorder) setX11BorderColor(glfwWindow, color)
    }

    private fun setX11BorderColor(glfwWindow: Long, color: Vector3i) {
        if (glfwGetPlatform() != GLFW_PLATFORM_X11) return

        val display = MemorySegment.ofAddress(GLFWNativeX11.glfwGetX11Display())
        val window = GLFWNativeX11.glfwGetX11Window(glfwWindow)
        if (display.address() == 0L || window == 0L) return

        // 0xAARRGGBB, assuming a TrueColor visual (note: not BGR like Windows)
        val pixel = (0xFF000000L
                or Math.clamp(color.x.toLong(), 0, 255).toLong() shl 16
                or Math.clamp(color.y.toLong(), 0, 255).toLong() shl 8
                or Math.clamp(color.z.toLong(), 0, 255).toLong())

        try {
            val set = X11.SET_BORDER.invokeExact(display, window, pixel) as Int
            val flushed = X11.FLUSH.invokeExact(display) as Int
        } catch (t: Throwable) {
            error("Could not set border color: $t")
        }
    }

    @JvmStatic
    fun setWindowTitleColor(glfwWindow: Long, color: Vector3i) {
        val old = TITLE_BARS.getOrDefault(glfwWindow, TitleBar(null, null))
        applyTitleBar(glfwWindow, TitleBar(old.background, Vector3i(color)))
    }

    private fun applyTitleBar(glfwWindow: Long, bar: TitleBar) {
        TITLE_BARS[glfwWindow] = bar
        if (glfwGetPlatform() != GLFW_PLATFORM_X11) return

        // Darg gray if only the text color has been set
        val back = bar.background ?: Vector3i(49, 54, 59)

        // Black or white for contrast if no text color has been set
        val text = bar.text ?: (
                if (0.299 * back.x + 0.587 * back.y + 0.114 * back.z > 140)
                    Vector3i(0, 0, 0) else Vector3i(255, 255, 255)
                )

        val scheme = $$"""
            [General]
            Name=LoomEngine
            
            [WM]
            activeBackground=$${rgb(back)}$s
            activeForeground=$${rgb(text)}$s
            inactiveBackground=$${rgb(back)}$s
            inactiveForeground=$${rgb(text)}$s
        """.trimIndent()

        try {
            val dir: Path = cacheDir().resolve("loom_engine")
            Files.createDirectories(dir)

            // Both colors go in the name, so any change gives KWin a new path
            val file: Path = dir.resolve("titlebar-${rgb(back).replace(',', '-')}" +
                    "_${rgb(text).replace(',', '-')}.colors")
            Files.writeString(file, scheme)

            setStringProperty(glfwWindow, "_KDE_NET_WM_COLOR_SCHEME", file.toAbsolutePath().toString())
        } catch (e: IOException) {
            error("Could not write color scheme: $e")
        }
    }

    private fun rgb(c: Vector3i): String {
        return Math.clamp(c.x.toLong(), 0, 255).toString() +
                "," + Math.clamp(c.y.toLong(), 0, 255) +
                "," + Math.clamp(c.z.toLong(), 0, 255)
    }

    private fun cacheDir(): Path {
        val xdg = System.getenv("XDG_CACHE_HOME")
        if (xdg != null && Path.of(xdg).isAbsolute) return Path.of(xdg)
        return Path.of(System.getProperty("user.home"), ".cache")
    }

    private fun setStringProperty(glfwWindow: Long, property: String, value: String) {
        if (glfwGetPlatform() != GLFW_PLATFORM_X11) return

        try {
            val arena = Arena.ofConfined()
            val display = MemorySegment.ofAddress(GLFWNativeX11.glfwGetX11Display())
            val window = GLFWNativeX11.glfwGetX11Window(glfwWindow)
            if (display.address() == 0L || window == 0L) return

            val propertyAtom = X11.INTERN_ATOM.invokeExact(display, arena.allocateFrom(property), 0)
            val typeAtom = X11.INTERN_ATOM.invokeExact(display, arena.allocateFrom("UTF8_STRING"), 0)

            val data = arena.allocateFrom(value) // UTF-8 plus a null terminator
            val length = Math.toIntExact(data.byteSize() - 1)

            val changed = X11.CHANGE_PROPERTY.invokeExact(display, window, propertyAtom, typeAtom,
                8, 0, data, length) as Int
            val flushed = X11.FLUSH.invokeExact(display) as Int
        } catch (t: Throwable) {
            error("Could not set window property $property: $t")
        }
    }

    private object X11 {
        private val LIB = SymbolLookup.libraryLookup("libX11.so.6", Arena.global())

        val INTERN_ATOM: MethodHandle = handle("XInternAtom",
            FunctionDescriptor.of(JAVA_LONG, ADDRESS, ADDRESS, JAVA_INT))
        val CHANGE_PROPERTY: MethodHandle = handle("XChangeProperty",
            FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_LONG, JAVA_LONG,
                JAVA_LONG, JAVA_INT, JAVA_INT, ADDRESS, JAVA_INT
            ))
        val FLUSH: MethodHandle = handle("XFlush",
            FunctionDescriptor.of(JAVA_INT, ADDRESS))
        val SET_BORDER: MethodHandle = handle("XSetWindowBorder",
            FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_LONG, JAVA_LONG))

        private fun handle(name: String, type: FunctionDescriptor): MethodHandle {
            return Linker.nativeLinker().downcallHandle(LIB.find(name).orElseThrow(), type)
        }
    }
}