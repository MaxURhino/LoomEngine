package net.maxurhino.loom_engine.game

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.utils.viewport.FitViewport
import net.maxurhino.loom_engine.Main
import net.maxurhino.loom_engine.backend.utils.Flags
import net.maxurhino.loom_engine.backend.InterpolatedCamera
import net.maxurhino.loom_engine.backend.utils.addAllListOf
import net.maxurhino.loom_engine.backend.utils.interfaces.Updatable

abstract class State : ScreenAdapter, Updatable {
    @JvmField protected var viewport = FitViewport(Flags.GAME_WIDTH.toFloat(), Flags.GAME_HEIGHT.toFloat())
    @JvmField protected val font: BitmapFont

    @JvmField protected val game: Main
    @JvmField protected var batch: SpriteBatch

    @JvmField protected var centerCam = true

    @JvmField protected val cameras = addAllListOf<InterpolatedCamera>()

    constructor(game: Main) {
        this.game = game
        this.batch = game.batch
        this.font = game.font
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, centerCam)

        cameras.forEach { it.viewport.update(width, height, false) }
    }

    override fun render(delta: Float) {
        update(delta)

        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        viewport.apply()
        batch.projectionMatrix = viewport.camera.combined
    }


    override fun update(delta: Float) = cameras.forEach { it.update(delta) }

    override fun dispose() {
        super.dispose()
    }
}