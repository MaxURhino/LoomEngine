package net.maxurhino.loom_engine.game

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import net.maxurhino.loom_engine.Main
import net.maxurhino.loom_engine.backend.utils.Flags
import net.maxurhino.loom_engine.backend.utils.InterpolatedCamera
import net.maxurhino.loom_engine.game.elements.Character

class PlayState(game: Main) : State(game) {
    private val characters = arrayListOf<Character>()

    private val camGame: InterpolatedCamera
    private val camHUD: InterpolatedCamera

    init {
        val bf = Character("bf", true)
        bf.setPosition(Flags.GAME_WIDTH / 2f, Flags.GAME_HEIGHT / 2f)
        characters.add(bf)

        this.camGame = InterpolatedCamera(Flags.GAME_WIDTH, Flags.GAME_HEIGHT)
        this.camHUD  = InterpolatedCamera(Flags.GAME_WIDTH, Flags.GAME_HEIGHT)

        this.centerCam = false

        this.cameras.addAll(this.camGame, this.camHUD)

        this.camGame.zoomLevel = 0.75f
        this.camGame.snapToTarget()
    }

    override fun update(delta: Float) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.close()
            return
        }

        super.update(delta)

        for (c in characters) {
            c.update(delta)
        }
    }

    override fun render(delta: Float) {
        super.render(delta)

        camGame.draw(batch) {
            for (c in characters) {
                c.draw(batch, camGame)
            }
        }

        camHUD.draw(batch) {}
    }

    override fun dispose() {
        super.dispose()

        for (c in characters) {
            c.dispose()
        }
    }
}