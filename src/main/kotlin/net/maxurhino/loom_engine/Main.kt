package net.maxurhino.loom_engine

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.utils.Scaling
import com.badlogic.gdx.utils.viewport.ScalingViewport
import net.maxurhino.loom_engine.backend.utils.Flags
import net.maxurhino.loom_engine.game.PlayState

class Main : Game() {
    private val infoViewport = ScalingViewport(Scaling.contain, Flags.GAME_WIDTH.toFloat(), Flags.GAME_HEIGHT.toFloat())
    lateinit var batch: SpriteBatch
    lateinit var font: BitmapFont

    override fun create() {
        this.batch = SpriteBatch()
        this.font = BitmapFont()
        setScreen(PlayState(this))
    }

    fun close() {
        Gdx.app.exit()
    }

    override fun resize(width: Int, height: Int) {
        super.resize(width, height)

        infoViewport.update(width, height)
    }

    override fun render() {
        super.render()

        infoViewport.apply()
        batch.projectionMatrix = infoViewport.camera.combined

        batch.begin()
        font.draw(batch, "FPS ${Gdx.graphics.framesPerSecond}", 10f, Flags.GAME_HEIGHT - 10f)
        batch.end()
    }

    override fun dispose() {
        super.dispose()
        if (screen != null) screen.dispose()
        batch.dispose()
        font.dispose()
    }
}