package net.maxurhino.loom_engine.backend.animation.atlases;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.*;

/** Renders an Adobe Animate texture atlas folder (Animation.json + spritemap*.json/png). */
public final class AnimateAtlas extends Atlas {
    private record Piece(Texture texture, int x, int y, int w, int h, boolean rotated) {}

    /** symbol == null means the element is a bitmap piece. */
    private record Element(Piece piece, String symbol, Affine2 matrix, int firstFrame, String loop) {}

    private record Frame(int start, int duration, List<Element> elements) {}

    private record Timeline(List<List<Frame>> layers, int length) {}

    /** A section of a timeline. */
    private record Clip(Timeline timeline, int start, int length) {}

    private static final int MAX_DEPTH = 64;

    private final Map<String, Piece> pieces = new HashMap<>();
    private final Map<String, Timeline> symbols = new HashMap<>();
    private final Map<String, Clip> labels = new HashMap<>();
    private final List<Texture> textures = new ArrayList<>();
    private final Timeline main;
    private final float frameRate;

    public AnimateAtlas(FileHandle folder) {
        super(folder);
        loadSpritemap(folder, "spritemap");
        for (int i = 1; folder.child("spritemap" + i + ".json").exists(); i++)
            loadSpritemap(folder, "spritemap" + i);

        JsonValue root = read(folder.child("Animation.json"));

        JsonValue dictionary = get(root, "SD", "SYMBOL_DICTIONARY");
        if (dictionary != null) {
            for (JsonValue s : get(dictionary, "S", "Symbols"))
                symbols.put(get(s, "SN", "SYMBOL_name").asString(), timeline(get(s, "TL", "TIMELINE")));
        }

        JsonValue mainTimeline = get(get(root, "AN", "ANIMATION"), "TL", "TIMELINE");
        main = timeline(mainTimeline);
        loadLabels(mainTimeline);

        JsonValue meta = get(root, "MD", "metadata");
        frameRate = meta == null ? 24 : get(meta, "FRT", "framerate").asFloat();
    }

    public Set<String> symbolNames() {
        return Collections.unmodifiableSet(symbols.keySet());
    }

    public Set<String> labelNames() {
        return Collections.unmodifiableSet(labels.keySet());
    }

    @Override
    public int length(String name) {
        return find(name).length();
    }

    @Override
    public float frameRate() {
        return frameRate;
    }

    /**
     * Draws between batch.begin() and batch.end().
     * (x, y) is the registration point, in libGDX's y-up coordinates.
     */
    @Override
    public void drawFrame(Batch batch, String name, int frame, float x, float y) {
        Clip clip = find(name);
        // Animate is y-down, so flip once at the root
        Affine2 world = new Affine2().setToTranslation(x, y).scale(scaleX, -scaleY);
        drawTimeline(batch, clip.timeline(), clip.start() + frame, world, 0);
    }

    /** Looks for a frame label first, then a symbol. Null means the whole main timeline. */
    private Clip find(String name) {
        if (name == null) return new Clip(main, 0, main.length());

        Clip label = labels.get(name);
        if (label != null) return label;

        Timeline symbol = symbols.get(name);
        if (symbol != null) return new Clip(symbol, 0, symbol.length());

        throw new IllegalArgumentException("Unknown label or symbol: " + name);
    }

    private void drawTimeline(Batch batch, Timeline timeline, int frame, Affine2 parent, int depth) {
        if (depth > MAX_DEPTH) return;

        // The first layer is the top one, so draw from last to first
        for (int i = timeline.layers().size() - 1; i >= 0; i--) {
            for (Frame key : timeline.layers().get(i)) {
                if (frame < key.start() || frame >= key.start() + key.duration()) continue;

                for (Element e : key.elements()) {
                    Affine2 world = new Affine2(parent).mul(e.matrix());

                    if (e.symbol() == null) {
                        drawPiece(batch, e.piece(), world);
                        continue;
                    }

                    Timeline child = symbols.get(e.symbol());
                    if (child == null || child.length() == 0) continue;

                    int childFrame = childFrame(e, frame - key.start(), child.length());
                    drawTimeline(batch, child, childFrame, world, depth + 1);
                }
                break;
            }
        }
    }

    private static int childFrame(Element e, int elapsed, int length) {
        return switch (e.loop()) {
            case "LP", "loop" -> (e.firstFrame() + elapsed) % length;
            case "PO", "playonce" -> Math.min(e.firstFrame() + elapsed, length - 1);
            default -> Math.min(e.firstFrame(), length - 1); // single frame and movie clips
        };
    }

    private void drawPiece(Batch batch, Piece p, Affine2 m) {
        float color = batch.getPackedColor();

        for (int i = 0; i < 4; i++) {
            // Corners inside the atlas: (0,0), (0,h), (w,h), (w,0)
            int u = i >= 2 ? p.w() : 0;
            int v = i == 1 || i == 2 ? p.h() : 0;

            // Rotated pieces are stored turned 90 degrees clockwise
            float localX = p.rotated() ? v : u;
            float localY = p.rotated() ? p.w() - u : v;

            int o = i * 5;
            vertices[o] = m.m00 * localX + m.m01 * localY + m.m02;
            vertices[o + 1] = m.m10 * localX + m.m11 * localY + m.m12;
            vertices[o + 2] = color;
            vertices[o + 3] = (p.x() + u) / (float) p.texture().getWidth();
            vertices[o + 4] = (p.y() + v) / (float) p.texture().getHeight();
        }

        batch.draw(p.texture(), vertices, 0, vertices.length);
    }

    private void loadSpritemap(FileHandle folder, String name) {
        FileHandle json = folder.child(name + ".json");
        if (!json.exists()) return;

        Texture texture = new Texture(folder.child(name + ".png"));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        textures.add(texture);

        for (JsonValue entry : read(json).get("ATLAS").get("SPRITES")) {
            JsonValue s = entry.get("SPRITE");
            pieces.put(s.getString("name"), new Piece(texture,
                    s.getInt("x"), s.getInt("y"), s.getInt("w"), s.getInt("h"),
                    s.getBoolean("rotated", false)));
        }
    }

    /** Named frames on the main timeline, such as "Idle". */
    private void loadLabels(JsonValue json) {
        for (JsonValue layer : get(json, "L", "LAYERS")) {
            for (JsonValue f : get(layer, "FR", "Frames")) {
                JsonValue label = get(f, "N", "name");
                if (label == null) continue;

                labels.put(label.asString(), new Clip(main,
                        get(f, "I", "index").asInt(),
                        get(f, "DU", "duration").asInt()));
            }
        }
    }

    private Timeline timeline(JsonValue json) {
        List<List<Frame>> layers = new ArrayList<>();
        int length = 0;

        for (JsonValue layer : get(json, "L", "LAYERS")) {
            List<Frame> frames = new ArrayList<>();
            // Masks aren't supported: hide the mask shape instead of drawing it
            JsonValue type = get(layer, "LT", "Layer_type");
            boolean mask = type != null && (type.asString().equals("Clp") || type.asString().equals("Clipper"));

            for (JsonValue f : get(layer, "FR", "Frames")) {
                int start = get(f, "I", "index").asInt();
                int duration = get(f, "DU", "duration").asInt();
                length = Math.max(length, start + duration);
                if (mask) continue;

                List<Element> elements = new ArrayList<>();
                for (JsonValue e : get(f, "E", "elements")) {
                    Element element = element(e);
                    if (element != null) elements.add(element);
                }
                frames.add(new Frame(start, duration, elements));
            }
            layers.add(frames);
        }
        return new Timeline(layers, length);
    }

    private Element element(JsonValue json) {
        JsonValue instance = get(json, "SI", "SYMBOL_Instance");
        if (instance != null) {
            JsonValue type = get(instance, "ST", "symbolType");
            boolean clip = type != null && (type.asString().equals("MC") || type.asString().equals("movieclip"));
            JsonValue first = get(instance, "FF", "firstFrame");
            JsonValue loop = get(instance, "LP", "loop");

            return new Element(null, get(instance, "SN", "SYMBOL_name").asString(), matrix(instance),
                    clip || first == null ? 0 : first.asInt(),
                    clip || loop == null ? "SF" : loop.asString());
        }

        JsonValue bitmap = get(json, "ASI", "ATLAS_SPRITE_instance");
        if (bitmap == null) return null;

        Piece piece = pieces.get(get(bitmap, "N", "name").asString());
        return piece == null ? null : new Element(piece, null, matrix(bitmap), 0, "SF");
    }

    private static Affine2 matrix(JsonValue json) {
        Affine2 m = new Affine2();
        JsonValue m3d = get(json, "M3D", "Matrix3D");
        JsonValue mx = get(json, "MX", "Matrix");

        if (m3d != null && m3d.isArray()) {
            float[] a = m3d.asFloatArray();
            set(m, a[0], a[1], a[4], a[5], a[12], a[13]);
        } else if (m3d != null) {
            set(m, m3d.getFloat("m00"), m3d.getFloat("m01"), m3d.getFloat("m10"),
                    m3d.getFloat("m11"), m3d.getFloat("m30"), m3d.getFloat("m31"));
        } else if (mx != null) {
            float[] a = mx.asFloatArray();
            set(m, a[0], a[1], a[2], a[3], a[4], a[5]);
        } else {
            JsonValue position = get(json, "POS", "Position");
            if (position != null) m.setToTranslation(position.getFloat("x"), position.getFloat("y"));
        }
        return m;
    }

    // Flash order: x' = a*x + c*y + tx, y' = b*x + d*y + ty
    private static void set(Affine2 m, float a, float b, float c, float d, float tx, float ty) {
        m.m00 = a;
        m.m10 = b;
        m.m01 = c;
        m.m11 = d;
        m.m02 = tx;
        m.m12 = ty;
    }

    /** Animate writes short or long key names depending on the export settings. */
    private static JsonValue get(JsonValue json, String shortName, String longName) {
        JsonValue value = json.get(shortName);
        return value != null ? value : json.get(longName);
    }

    private static JsonValue read(FileHandle file) {
        // Animate often adds a byte order mark, which the parser rejects
        return new JsonReader().parse(file.readString("UTF-8").replace("\uFEFF", ""));
    }

    @Override
    public void dispose() {
        textures.forEach(Texture::dispose);
    }
}