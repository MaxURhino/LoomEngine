package net.maxurhino.loom_engine.game

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import net.maxurhino.loom_engine.Main
import net.maxurhino.loom_engine.backend.utils.Flags
import net.maxurhino.loom_engine.backend.InterpolatedCamera
import net.maxurhino.loom_engine.game.elements.Stage

import net.maxurhino.loom_engine.backend.utils.extensions.*

class PlayState(game: Main) : State(game) {
    val camGame: InterpolatedCamera = InterpolatedCamera(Flags.GAME_WIDTH, Flags.GAME_HEIGHT)
    val camHUD: InterpolatedCamera = InterpolatedCamera(Flags.GAME_WIDTH, Flags.GAME_HEIGHT)

    val stage: Stage = Stage()

    init {
        this.centerCam = false

        this.cameras.addAll(this.camGame, this.camHUD)

        this.camGame.position.set(
            this.stage.characters[0].position + this.stage.characters[0].cameraOffsets.invertY().toGdx(),
            0f
        )
        this.camGame.zoomLevel = 1.1f
        this.camGame.snapToTarget()
    }

    override fun update(delta: Float) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.close()
            return
        }

        super.update(delta)

        this.stage.update(delta)
    }

    override fun render(delta: Float) {
        super.render(delta)

        camGame.draw(batch) {
            this.stage.draw(batch, camGame)
        }

        camHUD.draw(batch) {}
    }

    override fun dispose() {
        super.dispose()

        this.stage.dispose()
    }
}