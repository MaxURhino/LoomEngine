package net.maxurhino.loom_engine.backend.utils.interfaces

import com.badlogic.gdx.graphics.g2d.Batch
import net.maxurhino.loom_engine.backend.InterpolatedCamera

interface Drawable : Updatable {
    fun draw(batch: Batch, camera: InterpolatedCamera)
}