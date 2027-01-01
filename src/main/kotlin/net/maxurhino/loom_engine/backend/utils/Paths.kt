package net.maxurhino.loom_engine.backend.utils

import com.badlogic.gdx.files.FileHandle
import net.maxurhino.loom_engine.Main
import java.nio.file.Path

object Paths {
    private var useFakeResource = true

    @JvmStatic
    fun getPath(path: String): Path {
        val expandedPath = if (path.startsWith('/')) path else "/$path"
        if (useFakeResource) {
            return Path.of(".idea/resources-backup/resources$expandedPath")
        }
        val url = Main::class.java.getResource(expandedPath)
            ?: throw NullPointerException("Path \"$path\" doesn't exist in the resources.")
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