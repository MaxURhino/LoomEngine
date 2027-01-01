package net.maxurhino.loom_engine.game.elements

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.JsonReader
import com.badlogic.gdx.utils.JsonValue
import net.maxurhino.loom_engine.backend.animation.AnimatedSprite
import net.maxurhino.loom_engine.backend.utils.Paths
import net.maxurhino.loom_engine.backend.utils.enums.PlayAnimContext
import org.joml.Vector2f

open class Character(charName: String, var isPlayer: Boolean) : AnimatedSprite() {
    protected val characterData: JsonValue
    protected val offsets: Vector2f
    protected val cameraOffsets: Vector2f
    protected val charScale: Float
    protected val flipX: Boolean

    // Not named scaleX/scaleY, which would clash with Sprite's getters
    protected var baseScaleX = 1f
    protected var baseScaleY = 1f

    // Must be declared above init, because init calls dance()
    protected var lastAnimContext = PlayAnimContext.NONE

    init {
        val path = Paths.json("gameplay/characters/$charName/$charName")
        val text = Paths.toHandle(path).readString("UTF-8").replace("\uFEFF", "")
        characterData = JsonReader().parse(text)
        name = characterData.getString("name")

        val assetPath = path.resolve("../../../../").normalize()
            .resolve(characterData.getString("assetPath"))
        animation.loadAtlas(Paths.toHandle(assetPath))

        offsets = fromJsonArray(characterData.get("offsets"))
        cameraOffsets = fromJsonArray(characterData.get("cameraOffsets"))
        flipX = characterData.getBoolean("flipX", false)
        charScale = characterData.getFloat("scale", 1f)

        loadAnimations()
        dance()
        setScale(1f)
    }

    override fun setScale(scaleX: Float, scaleY: Float) {
        baseScaleX = scaleX
        baseScaleY = scaleY

        val direction = if (isPlayer xor flipX) -1 else 1
        val finalX = scaleX * charScale * direction
        val finalY = scaleY * charScale

        super.setScale(finalX, finalY)
        animation.atlas?.setScale(finalX, finalY) // the atlas does the actual drawing
    }

    override fun setScale(scaleXY: Float) = setScale(scaleXY, scaleXY)

    @JvmOverloads
    fun playAnim(name: String, context: PlayAnimContext = PlayAnimContext.NONE, force: Boolean = true) {
        lastAnimContext = context
        animation.play(name, force)
    }

    private fun loadAnimations() {
        for (json in characterData.get("animations")) {
            (val name1 = name, val prefix, val fps, val offsets1 = offsets, val looped) = AnimationData.load(json)
            animation.addByPrefix(name1, prefix, fps, looped, offsets1)
        }
    }

    override fun drawAt(batch: Batch, x: Float, y: Float) {
        super.drawAt(batch, x + offsets.x, y + offsets.y)
    }

    override fun update(delta: Float) {
        if (isPlayer) {
            val directions = listOf(
                "LEFT"  to Input.Keys.Z,
                "DOWN"  to Input.Keys.X,
                "UP"    to Input.Keys.M,
                "RIGHT" to Input.Keys.COMMA
            )
            for ([dir, key] in directions) {
                if (Gdx.input.isKeyJustPressed(key)) {
                    if (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)) {
                        playAnim("sing${dir}miss", PlayAnimContext.MISS)
                    } else {
                        playAnim("sing$dir", PlayAnimContext.SING)
                    }
                }
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE     )) playAnim("hey"   )
            if (Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)) playAnim("cheer" )
            if (Gdx.input.isKeyJustPressed(Input.Keys.R         )) playAnim("scared")
        }

        super.update(delta)

        if (animation.time > 0.5f) tryDance()
    }

    fun tryDance() {
        when (lastAnimContext) {
            // TODO: actually implement song and hit mechanics
            PlayAnimContext.SING, PlayAnimContext.MISS -> if (animation.time > 0.7f) dance()
            PlayAnimContext.DANCE -> dance()
            PlayAnimContext.LOCK -> if (animation.curAnim == null) dance()
            else -> if (animation.curAnim == null || animation.isFinished) dance()
        }
    }

    fun dance() = playAnim("idle", PlayAnimContext.DANCE, true)

    protected data class AnimationData(
        val name: String,
        val prefix: String,
        val fps: Float?,
        val offsets: Vector2f,
        val looped: Boolean
    ) {
        companion object {
            fun load(json: JsonValue) = AnimationData(
                name = json.getString("name"),
                prefix = json.getString("prefix"),
                fps = getFloatOrNull(json, "fps"),
                offsets = fromJsonArray(json.get("offsets")),
                looped = json.getBoolean("looped", false)
            )
        }
    }

    companion object {
        private fun fromJsonArray(json: JsonValue?) =
            if (json == null) Vector2f() else Vector2f(json.getFloat(0), json.getFloat(1))

        private fun getFloatOrNull(json: JsonValue, name: String): Float? =
            json.get(name)?.takeUnless { it.isNull }?.asFloat()
    }
}