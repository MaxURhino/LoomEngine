package net.maxurhino.loom_engine.backend.utils

import com.badlogic.gdx.files.FileHandle
import net.maxurhino.loom_engine.Main
import java.nio.file.Path

object Paths {
    @JvmStatic
    fun getPath(path: String): Path {
        val url = Main::class.java.getResource(
            if (path.startsWith('/')) path else "/$path"
        )
        if (url == null) throw NullPointerException("Path \"$path\" doesn't exist in the resources.")
        try {
            return Path.of(url.toURI())
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }

    @JvmStatic
    fun json(path: String): Path = getPath("$path.json")

    @JvmStatic
    fun toHandle(path: Path): FileHandle = FileHandle(path.toFile())
}