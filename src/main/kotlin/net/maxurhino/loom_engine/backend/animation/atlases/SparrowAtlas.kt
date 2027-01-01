package net.maxurhino.loom_engine.backend.animation.atlases

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.XmlReader

/** A Sparrow / Starling XML sprite sheet, as used by Friday Night Funkin'. */
class SparrowAtlas(xml: FileHandle) : Atlas(xml) {
    /** frameX and frameY are zero or negative on trimmed frames. */
    data class Frame(
        val name: String, val x: Int, val y: Int, val width: Int, val height: Int,
        val frameX: Int, val frameY: Int, val frameWidth: Int, val frameHeight: Int, val rotated: Boolean
    )

    private val texture: Texture
    private val frames = LinkedHashMap<String, Frame>()
    private val animations = HashMap<String, List<Frame>>()

    init {
        // Strip the byte order mark some exporters add
        val root = XmlReader().parse(xml.readString("UTF-8").replace("\uFEFF", ""))

        texture = Texture(xml.sibling(root.getAttribute("imagePath")))
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)

        for (e in root.getChildrenByName("SubTexture")) {
            val name = e.getAttribute("name")
            val width = e.getIntAttribute("width")
            val height = e.getIntAttribute("height")
            val rotated = e.getBooleanAttribute("rotated", false)

            frames[name] = Frame(
                name,
                e.getIntAttribute("x"), e.getIntAttribute("y"), width, height,
                e.getIntAttribute("frameX", 0), e.getIntAttribute("frameY", 0),
                e.getIntAttribute("frameWidth", if (rotated) height else width),
                e.getIntAttribute("frameHeight", if (rotated) width else height),
                rotated
            )
        }
    }

    /** All frames named prefix + number, in order. For example "BF idle dance". */
    fun animation(prefix: String): List<Frame> = animations.getOrPut(prefix) {
        val number = Regex("\\d{1,9}")
        val found = frames.values
            .filter { it.name.startsWith(prefix) && number.matches(it.name.substring(prefix.length)) }
            .sortedBy { it.name.substring(prefix.length).toInt() }

        require(found.isNotEmpty()) { "No animation: $prefix" }
        found
    }

    override fun length(animThing: String): Int = animation(animThing).size

    override fun frameRate(): Float = 30f

    override fun drawFrame(batch: Batch, animThing: String, frame: Int, x: Float, y: Float) {
        draw(batch, animation(animThing)[frame], x, y)
    }

    /** (x, y) is the top-left corner of the untrimmed frame, in y-up coordinates. */
    fun draw(batch: Batch, f: Frame, x: Float, y: Float) {
        val color = batch.packedColor
        val left = x - f.frameX * scaleX
        val top = y + f.frameY * scaleY

        for (i in 0 until 4) {
            // Corners inside the atlas
            val u = if (i >= 2) f.width else 0
            val v = if (i == 1 || i == 2) f.height else 0

            // Rotated frames are stored turned 90 degrees clockwise
            val localX = if (f.rotated) v else u
            val localY = if (f.rotated) f.width - u else v

            val o = i * 5
            vertices[o] = left + localX * scaleX
            vertices[o + 1] = top - localY * scaleY
            vertices[o + 2] = color
            vertices[o + 3] = (f.x + u) / texture.width.toFloat()
            vertices[o + 4] = (f.y + v) / texture.height.toFloat()
        }

        batch.draw(texture, vertices, 0, vertices.size)
    }

    override fun dispose() {
        texture.dispose()
    }
}