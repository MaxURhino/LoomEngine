package net.maxurhino.loom_engine.backend.animation

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.utils.Disposable
import net.maxurhino.loom_engine.backend.animation.AnimatedSprite.Animation.AnimData
import net.maxurhino.loom_engine.backend.animation.atlases.Atlas
import net.maxurhino.loom_engine.backend.utils.InterpolatedCamera
import org.joml.Vector2f
import java.util.*

open class AnimatedSprite : Sprite(), Disposable {
    var animation: Animation
    var name: String? = null

    override fun setScale(scaleXY: Float) {
        super.setScale(scaleXY)
        animation.atlas!!.setScale(scaleXY)
    }

    override fun setScale(scaleX: Float, scaleY: Float) {
        super.setScale(scaleX, scaleY)
        animation.atlas!!.setScale(scaleX, scaleY)
    }

    /** Call once per frame with Gdx.graphics.getDeltaTime().  */
    open fun update(delta: Float) {
        animation.time += delta
    }

    val scrollFactor: Vector2f = Vector2f(1f, 1f)

    init {
        this.animation = Animation()
    }

    fun draw(batch: Batch, camera: InterpolatedCamera) {
        if (animation.atlas == null || animation.curAnim == null) return

        var x = getX()
        var y = getY()

        if (!scrollFactor.equals(1f, 1f)) {
            x += (camera.position.x - camera.initialWidth / 2) * (1 - scrollFactor.x)
            y += (camera.position.y - camera.initialHeight / 2) * (1 - scrollFactor.y)
        }

        drawAt(batch, x, y)
    }

    protected open fun drawAt(batch: Batch, x: Float, y: Float) {
        val a: AnimData = animation.animations[animation.curAnim]!!
        animation.atlas!!.draw(
            batch, a.frames!!.prefix!!, a.frames.indices,
            animation.time, a.fps,
            x + a.offset!!.x, y + a.offset.y,
            a.loops()
        )
    }

    class Animation {
        /** indices == null means every frame of the prefix, in order.  */
        @JvmRecord
        data class PrefixIndices(val prefix: String?, val indices: IntArray?) {
            constructor(prefix: String?) : this(prefix, null as IntArray?)

            /** indices is a comma-separated list such as "0, 1, 2, 3".  */
            constructor(prefix: String?, indices: String) : this(
                prefix,
                Arrays.stream<String>(indices.split(",".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray())
                    .map<String> { obj: String? -> obj!!.trim { it <= ' ' } }
                    .filter { s: String? -> !s!!.isEmpty() }
                    .mapToInt { s: String? -> s!!.toInt() }
                    .toArray())

            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (javaClass != other?.javaClass) return false

                other as PrefixIndices

                if (prefix != other.prefix) return false
                if (!indices.contentEquals(other.indices)) return false

                return true
            }

            override fun hashCode(): Int {
                var result = prefix.hashCode()
                result = 31 * result + (indices?.contentHashCode() ?: 0)
                return result
            }
        }

        @JvmRecord
        data class AnimData(val frames: PrefixIndices?, val fps: Float?, val loop: Boolean?, val offset: Vector2f?) {
            fun loops(): Boolean {
                return loop != null && loop
            }
        }

        var animations: MutableMap<String?, AnimData> = HashMap<String?, AnimData>()
        var time: Float = 0f
        var curAnim: String? = null

        var atlas: Atlas? = null

        fun loadAtlas(atlas: FileHandle) {
            this.atlas = Atlas.Detector.loadAtlas(atlas)
        }

        @JvmOverloads
        fun addByPrefix(
            name: String?,
            prefix: String?,
            fps: Float? = null,
            loop: Boolean? = null,
            offset: Vector2f? = Vector2f()
        ) {
            animations[name] = AnimData(PrefixIndices(prefix), fps, loop, offset)
        }

        /** indices is a comma-separated list such as "0, 1, 2, 3".  */
        @JvmOverloads
        fun addByNameAndIndices(
            name: String?, prefix: String?, indices: String,
            fps: Float?, loop: Boolean?, offset: Vector2f? = Vector2f()
        ) {
            animations[name] = AnimData(PrefixIndices(prefix, indices), fps, loop, offset)
        }

        /** With force = false, an animation that's still playing isn't restarted.  */
        @JvmOverloads
        fun play(name: String, force: Boolean = true) {
            require(animations.containsKey(name)) { "Unknown animation: $name" }
            if (!force && name == curAnim && !this.isFinished) return

            curAnim = name
            time = 0f
        }

        fun stop() {
            curAnim = null
        }

        val isFinished: Boolean
            /** Looping animations never finish.  */
            get() {
                if (atlas == null || curAnim == null) return false
                val a: AnimData = animations.get(curAnim)!!
                return !a.loops() && (time >= atlas!!.duration(a.frames!!.prefix!!, a.frames.indices, a.fps))
            }
    }

    override fun dispose() {
        if (this.animation.atlas != null) this.animation.atlas!!.dispose()
    }
}