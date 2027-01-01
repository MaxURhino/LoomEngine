package net.maxurhino.loom_engine.backend.utils

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.viewport.FitViewport
import com.badlogic.gdx.utils.viewport.Viewport
import org.joml.Vector2f
import kotlin.math.exp

class InterpolatedCamera(@JvmField val initialWidth: Float, @JvmField val initialHeight: Float): OrthographicCamera(initialWidth, initialHeight) {
    /** The point to move towards, or null to stay still.  */
    @JvmField var camTarget: Vector2f? = null
    /** The zoom level to move towards, or null to stay. 2 is twice as big.  */
    @JvmField var targetZoom: Float? = null

    /** Higher values follow faster.  */
    @JvmField var speed: Float = 4f

    @JvmField val viewport: Viewport

    private var zoomLvl = 1f

    var zoomLevel: Float
        get() = zoomLvl
        set(level) {
            zoomLvl = level
            zoom = 1 / level
            update()
        }

    init {
        position.set(initialWidth / 2f, initialHeight / 2f, 0f)
        update()
        this.viewport = FitViewport(initialWidth, initialHeight, this)
    }

    constructor(width: Int, height: Int): this(width.toFloat(), height.toFloat())

    fun update(delta: Float) {
        val alpha = 1 - exp(-speed * delta)

        if (camTarget != null) {
            position.x += (camTarget!!.x - position.x) * alpha
            position.y += (camTarget!!.y - position.y) * alpha
        }
        if (targetZoom != null) {
            zoomLvl += (targetZoom!! - zoomLvl) * alpha
            zoom = 1 / zoomLvl
        }
        update()
    }

    /** Jumps to the targets without interpolating. */
    fun snapToTarget() {
        if (camTarget != null) position.set(camTarget!!.x, camTarget!!.y, 0f)
        if (targetZoom != null) {
            zoomLevel = targetZoom!!
            zoom = 1 / zoomLevel
        }
        update()
    }

    fun draw(batch: Batch, unit: () -> Unit) {
        viewport.apply()
        batch.projectionMatrix = combined

        batch.begin()

        unit()

        batch.end()
    }
}