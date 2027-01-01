package net.maxurhino.loom_engine.backend.animation.atlases

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Affine2
import com.badlogic.gdx.utils.JsonReader
import com.badlogic.gdx.utils.JsonValue
//import java.util.Collections

/** Renders an Adobe Animate texture atlas folder (Animation.json + spritemap*.json/png). */
class AnimateAtlas(folder: FileHandle) : Atlas(folder) {
    private data class Piece(
        val texture: Texture, val x: Int, val y: Int, val w: Int, val h: Int, val rotated: Boolean
    )

    /** symbol == null means the element is a bitmap piece. */
    private data class Element(
        val piece: Piece?, val symbol: String?, val matrix: Affine2, val firstFrame: Int, val loop: String
    )

    private data class Frame(val start: Int, val duration: Int, val elements: List<Element>)

    private data class Timeline(val layers: List<List<Frame>>, val length: Int)

    /** A section of a timeline. */
    private data class Clip(val timeline: Timeline, val start: Int, val length: Int)

    private val pieces = HashMap<String, Piece>()
    private val symbols = HashMap<String, Timeline>()
    private val labels = HashMap<String, Clip>()
    private val textures = ArrayList<Texture>()
    private val main: Timeline
    private val frameRate: Float

    init {
        loadSpritemap(folder, "spritemap")
        generateSequence(1) { it + 1 }
            .takeWhile { folder.child("spritemap$it.json").exists() }
            .forEach { loadSpritemap(folder, "spritemap$it") }

        val root = read(folder.child("Animation.json"))

        root.opt("SD", "SYMBOL_DICTIONARY")?.let { dictionary ->
            for (s in dictionary.req("S", "Symbols")) {
                symbols[s.req("SN", "SYMBOL_name").asString()] = timeline(s.req("TL", "TIMELINE"))
            }
        }

        val mainTimeline = root.req("AN", "ANIMATION").req("TL", "TIMELINE")
        main = timeline(mainTimeline)
        loadLabels(mainTimeline)

        val meta = root.opt("MD", "metadata")
        frameRate = meta?.req("FRT", "framerate")?.asFloat() ?: 24f
    }

    /*
    fun symbolNames(): Set<String> = Collections.unmodifiableSet(symbols.keys)

    fun labelNames(): Set<String> = Collections.unmodifiableSet(labels.keys)
     */

    override fun length(animThing: String): Int = find(animThing).length

    override fun frameRate(): Float = frameRate

    /**
     * Draws between batch.begin() and batch.end().
     * (x, y) is the registration point, in LibGDX's y-up coordinates.
     */
    override fun drawFrame(batch: Batch, animThing: String, frame: Int, x: Float, y: Float) {
        (val timeline, val start) = find(animThing)
        // Animate is y-down, so flip once at the root
        val world = Affine2().setToTranslation(x, y).scale(scaleX, -scaleY)
        drawTimeline(batch, timeline, start + frame, world, 0)
    }

    /** Looks for a frame label first, then a symbol. Null means the whole main timeline. */
    private fun find(name: String?): Clip {
        if (name == null) return Clip(main, 0, main.length)

        labels[name]?.let { return it }
        symbols[name]?.let { return Clip(it, 0, it.length) }

        throw IllegalArgumentException("Unknown label or symbol: $name")
    }

    private fun drawTimeline(batch: Batch, timeline: Timeline, frame: Int, parent: Affine2, depth: Int) {
        if (depth > MAX_DEPTH) return

        // The first layer is the top one, so draw from last to first
        for (i in timeline.layers.indices.reversed()) {
            (val start, val elements) = timeline.layers[i].firstOrNull { (val start, val duration) -> frame >= start && frame < start + duration }
                ?: continue

            for (e in elements) {
                val world = Affine2(parent).mul(e.matrix)

                if (e.symbol == null) {
                    drawPiece(batch, e.piece!!, world)
                    continue
                }

                val child = symbols[e.symbol]
                if (child == null || child.length == 0) continue

                val childFrame = childFrame(e, frame - start, child.length)
                drawTimeline(batch, child, childFrame, world, depth + 1)
            }
        }
    }

    private fun drawPiece(batch: Batch, p: Piece, m: Affine2) {
        val color = batch.packedColor

        for (i in 0 until 4) {
            // Corners inside the atlas: (0,0), (0,h), (w,h), (w,0)
            val u = if (i >= 2) p.w else 0
            val v = if (i == 1 || i == 2) p.h else 0

            // Rotated pieces are stored turned 90 degrees clockwise
            val localX = (if (p.rotated) v else u).toFloat()
            val localY = (if (p.rotated) p.w - u else v).toFloat()

            val o = i * 5
            vertices[o] = m.m00 * localX + m.m01 * localY + m.m02
            vertices[o + 1] = m.m10 * localX + m.m11 * localY + m.m12
            vertices[o + 2] = color
            vertices[o + 3] = (p.x + u) / p.texture.width.toFloat()
            vertices[o + 4] = (p.y + v) / p.texture.height.toFloat()
        }

        batch.draw(p.texture, vertices, 0, vertices.size)
    }

    private fun loadSpritemap(folder: FileHandle, name: String) {
        val json = folder.child("$name.json")
        if (!json.exists()) return

        val texture = Texture(folder.child("$name.png"))
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        textures.add(texture)

        for (entry in read(json).get("ATLAS").get("SPRITES")) {
            val s = entry.get("SPRITE")
            pieces[s.getString("name")] = Piece(
                texture,
                s.getInt("x"), s.getInt("y"), s.getInt("w"), s.getInt("h"),
                s.getBoolean("rotated", false)
            )
        }
    }

    /** Named frames on the main timeline, such as "Idle". */
    private fun loadLabels(json: JsonValue) {
        for (layer in json.req("L", "LAYERS")) {
            for (f in layer.req("FR", "Frames")) {
                val label = f.opt("N", "name") ?: continue

                labels[label.asString()] = Clip(
                    main,
                    f.req("I", "index").asInt(),
                    f.req("DU", "duration").asInt()
                )
            }
        }
    }

    private fun timeline(json: JsonValue): Timeline {
        val layers = ArrayList<List<Frame>>()
        var length = 0

        for (layer in json.req("L", "LAYERS")) {
            val frames = ArrayList<Frame>()
            // Masks aren't supported: hide the mask shape instead of drawing it
            val type = layer.opt("LT", "Layer_type")?.asString()
            val mask = type == "Clp" || type == "Clipper"

            for (f in layer.req("FR", "Frames")) {
                val start = f.req("I", "index").asInt()
                val duration = f.req("DU", "duration").asInt()
                length = maxOf(length, start + duration)
                if (mask) continue

                val elements = f.req("E", "elements").mapNotNull { element(it) }
                frames.add(Frame(start, duration, elements))
            }
            layers.add(frames)
        }
        return Timeline(layers, length)
    }

    private fun element(json: JsonValue): Element? {
        val instance = json.opt("SI", "SYMBOL_Instance")
        if (instance != null) {
            val type = instance.opt("ST", "symbolType")?.asString()
            val clip = type == "MC" || type == "movieclip"
            val first = instance.opt("FF", "firstFrame")
            val loop = instance.opt("LP", "loop")

            return Element(
                null,
                instance.req("SN", "SYMBOL_name").asString(),
                matrix(instance),
                if (clip || first == null) 0 else first.asInt(),
                if (clip || loop == null) "SF" else loop.asString()
            )
        }

        val bitmap = json.opt("ASI", "ATLAS_SPRITE_instance") ?: return null
        val piece = pieces[bitmap.req("N", "name").asString()] ?: return null
        return Element(piece, null, matrix(bitmap), 0, "SF")
    }

    override fun dispose() {
        textures.forEach { it.dispose() }
    }

    private companion object {
        const val MAX_DEPTH = 64

        fun childFrame(e: Element, elapsed: Int, length: Int): Int = when (e.loop) {
            "LP", "loop" -> (e.firstFrame + elapsed) % length
            "PO", "playonce" -> minOf(e.firstFrame + elapsed, length - 1)
            else -> minOf(e.firstFrame, length - 1) // single frame and movie clips
        }

        fun matrix(json: JsonValue): Affine2 {
            val m = Affine2()
            val m3d = json.opt("M3D", "Matrix3D")
            val mx = json.opt("MX", "Matrix")

            if (m3d != null && m3d.isArray) {
                val a = m3d.asFloatArray()
                set(m, a[0], a[1], a[4], a[5], a[12], a[13])
            } else if (m3d != null) {
                set(
                    m, m3d.getFloat("m00"), m3d.getFloat("m01"), m3d.getFloat("m10"),
                    m3d.getFloat("m11"), m3d.getFloat("m30"), m3d.getFloat("m31")
                )
            } else if (mx != null) {
                val a = mx.asFloatArray()
                set(m, a[0], a[1], a[2], a[3], a[4], a[5])
            } else {
                json.opt("POS", "Position")?.let { m.setToTranslation(it.getFloat("x"), it.getFloat("y")) }
            }
            return m
        }

        // Flash order: x' = a*x + c*y + tx, y' = b*x + d*y + ty
        fun set(m: Affine2, a: Float, b: Float, c: Float, d: Float, tx: Float, ty: Float) {
            m.m00 = a
            m.m10 = b
            m.m01 = c
            m.m11 = d
            m.m02 = tx
            m.m12 = ty
        }

        /** Animate writes short or long key names depending on the export settings. */
        fun JsonValue.opt(shortName: String, longName: String): JsonValue? =
            get(shortName) ?: get(longName)

        fun JsonValue.req(shortName: String, longName: String): JsonValue =
            requireNotNull(opt(shortName, longName)) { "Missing key: $shortName / $longName" }

        fun read(file: FileHandle): JsonValue =
            // Animate often adds a byte order mark, which the parser rejects
            JsonReader().parse(file.readString("UTF-8").replace("\uFEFF", ""))
    }
}