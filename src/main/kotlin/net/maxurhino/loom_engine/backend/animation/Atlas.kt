package net.maxurhino.loom_engine.backend.animation

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.XmlReader
import net.maxurhino.loom_engine.backend.animation.atlases.*
import net.maxurhino.loom_engine.backend.utils.Flags
import kotlin.math.*

abstract class Atlas(file: FileHandle) : Disposable {
    @JvmField protected val vertices: FloatArray = FloatArray(20)

    @JvmField protected var scaleX: Float = 1f
    @JvmField protected var scaleY: Float = 1f
    @JvmField var rotation: Float = 0f

    open fun setScale(scale: Float) {
        setScale(scale, scale)
    }

    open fun setScale(scaleX: Float, scaleY: Float) {
        this.scaleX = scaleX
        this.scaleY = scaleY
    }

    open fun width(prefix: String?): Float = 0f
    open fun height(prefix: String?): Float = 0f

    object Detector {
        enum class Type { SPARROW, ANIMATE, UNKNOWN }

        /**
         * Accepts an Animate folder, a Sparrow .xml file,
         * or a path without an extension such as "characters/bf".
         */
        @JvmStatic
        fun detect(path: FileHandle): Type {
            if (path.child("Animation.json").exists() && path.child("spritemap.json").exists()
                || path.child("Animation.json").exists() && path.child("spritemap1.json").exists())
                return Type.ANIMATE

            val xml = if (path.extension().equals("xml", ignoreCase = true)) path else path.sibling(path.name() + ".xml")
            return if (isSparrow(xml)) Type.SPARROW else Type.UNKNOWN
        }

        @JvmStatic
        fun loadAtlas(path: FileHandle): Atlas? {
            val type = detect(path)
            return when (type) {
                Type.SPARROW -> SparrowAtlas(path)
                Type.ANIMATE -> AnimateAtlas(path)
                else -> {
                    error("Type not implemented yet. Path: \"$path\"")
                }
            }
        }

        private fun isSparrow(xml: FileHandle): Boolean {
            if (!xml.exists() || xml.isDirectory) return false

            if (xml.extension().lowercase() in Flags.IMAGE_EXTENSIONS) return true

            try {
                val root = XmlReader().parse(xml.readString("UTF-8").replace("\uFEFF", ""))
                return (root.name == "TextureAtlas"
                        && root.hasAttribute("imagePath")
                        && root.getChildByName("SubTexture") != null)
            } catch (e: RuntimeException) {
                return false
            }
        }
    }

    /** Total frames in this animation. */
    abstract fun length(animThing: String): Int

    /** Frame rate used when an animation doesn't set its own. */
    abstract fun frameRate(): Float

    /** Draws one frame. The frame must be between 0 and length - 1. */
    abstract fun drawFrame(batch: Batch, animThing: String, frame: Int, x: Float, y: Float)

    /** Frames actually played, taking indices into account. */
    fun playLength(animThing: String, indices: IntArray?): Int {
        return indices?.size ?: length(animThing)
    }

    /** Length in seconds. */
    fun duration(animThing: String, indices: IntArray?, fps: Float?): Float {
        return playLength(animThing, indices) / (fps ?: frameRate())
    }

    /** The frame to show at this time, or -1 if there's nothing to show. */
    fun frameAt(animThing: String, indices: IntArray?, time: Float, fps: Float?, loop: Boolean = false): Int {
        val count = playLength(animThing, indices)
        if (count == 0 || length(animThing) == 0) return -1

        var step = max(0, (time * (fps ?: frameRate())).toInt())
        step = if (loop) step % count else min(step, count - 1)

        val frame = if (indices != null) indices[step] else step
        return Math.clamp(frame.toLong(), 0, length(animThing) - 1)
    }

    fun draw(batch: Batch, animThing: String, indices: IntArray?, time: Float,
             fps: Float?, x: Float, y: Float, loop: Boolean = false) {
        val frame = frameAt(animThing, indices, time, fps, loop)
        if (frame >= 0) drawFrame(batch, animThing, frame, x, y)
    }
}