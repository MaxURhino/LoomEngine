package net.maxurhino.loom_engine.game.elements

import net.maxurhino.loom_engine.backend.SpriteGroup
import net.maxurhino.loom_engine.backend.animation.AnimatedSprite
import net.maxurhino.loom_engine.backend.utils.Paths
import net.maxurhino.loom_engine.backend.utils.extensions.*
import org.joml.Vector2f

class Stage : SpriteGroup() {
    val characters = arrayListOf<Character>()
    val contents = hashMapOf<String, AnimatedSprite>()

    init {
        addElements()
        addCharacters()
    }

    fun addElements() {
        val stageBack = AnimatedSprite()
        stageBack.name = "stageBack"
        stageBack.loadGraphic(Paths.image("gameplay/stages/mainStage/stage-back"))
        stageBack.zIndex = 10
        stageBack.setPositionIY(-600f, -200f)
        stageBack.scrollFactor.set(0.9f)
        contents[stageBack.name!!] = stageBack

        val stageFront = AnimatedSprite()
        stageFront.name = "stageFront"
        stageFront.loadGraphic(Paths.image("gameplay/stages/mainStage/stage-front"))
        stageFront.zIndex = 20
        stageFront.setPositionIY(-650f, 600f)
        stageFront.scrollFactor.set(0.9f)
        stageFront.setScale(1.1f)
        contents[stageFront.name!!] = stageFront

        val stageCurtains = AnimatedSprite()
        stageCurtains.name = "stageCurtains"
        stageCurtains.loadGraphic(Paths.image("gameplay/stages/mainStage/stage-curtains"))
        stageCurtains.zIndex = 30
        stageCurtains.setPositionIY(-500f, -300f)
        stageCurtains.scrollFactor.set(1.3f)
        stageCurtains.setScale(0.9f)
        contents[stageCurtains.name!!] = stageCurtains

        for (e in contents.values) {
            add(e)
        }
    }

    fun addCharacters() {
        val bf = Character("bf", true)
        bf.setPositionIY(989.5f, 885f)
        bf.zIndex = 300
        bf.cameraOffsets += Vector2f(-100f, -100f)
        characters.add(bf)

        for (c in characters) {
            add(c)
        }
    }
}