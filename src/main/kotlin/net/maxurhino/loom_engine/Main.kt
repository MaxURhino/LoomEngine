package net.maxurhino.loom_engine

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.utils.viewport.ScreenViewport
import net.maxurhino.loom_engine.game.PlayState

class Main : Game() {
    private val infoViewport = ScreenViewport()
    lateinit var batch: SpriteBatch
    lateinit var font: BitmapFont

    override fun create() {
        batch = SpriteBatch()
        font = BitmapFont()
        setScreen(PlayState(this))
    }

    fun close() {
        Gdx.app.exit()
    }

    override fun resize(width: Int, height: Int) {
        super.resize(width, height)
        infoViewport.update(width, height, true)
    }

    override fun render() {
        super.render()

        infoViewport.apply()
        batch.projectionMatrix = infoViewport.camera.combined

        batch.begin()
        font.draw(batch, "FPS ${Gdx.graphics.framesPerSecond}", 10f, infoViewport.worldHeight - 10f)
        batch.end()
    }

    override fun dispose() {
        super.dispose()
        screen?.dispose()
        batch.dispose()
        font.dispose()
    }
}