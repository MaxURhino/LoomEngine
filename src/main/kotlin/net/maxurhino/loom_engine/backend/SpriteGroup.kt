package net.maxurhino.loom_engine.backend

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Disposable
import net.maxurhino.loom_engine.backend.animation.AnimatedSprite
import net.maxurhino.loom_engine.backend.utils.interfaces.Drawable

open class SpriteGroup : ArrayList<AnimatedSprite>(), Drawable, Disposable {
    var position: Vector2 = Vector2()

    override fun draw(batch: Batch, camera: InterpolatedCamera) {
        sortedBy { it.zIndex }.forEach { it.draw(batch, camera, position) }
    }

    override fun update(delta: Float) {
        forEach { it.update(delta) }
    }

    override fun dispose() {
        forEach { it.dispose() }
    }
}