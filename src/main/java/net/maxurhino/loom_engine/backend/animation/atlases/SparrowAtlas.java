package net.maxurhino.loom_engine.backend.animation.atlases;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.XmlReader;

import java.util.*;

/** A Sparrow / Starling XML sprite sheet, as used by Friday Night Funkin'. */
public final class SparrowAtlas extends Atlas {
    /** frameX and frameY are zero or negative on trimmed frames. */
    public record Frame(String name, int x, int y, int width, int height,
                        int frameX, int frameY, int frameWidth, int frameHeight, boolean rotated) {}

    private final Texture texture;
    private final Map<String, Frame> frames = new LinkedHashMap<>();
    private final Map<String, List<Frame>> animations = new HashMap<>();

    public SparrowAtlas(FileHandle xml) {
        super(xml);
        // Strip the byte order mark some exporters add
        XmlReader.Element root = new XmlReader().parse(xml.readString("UTF-8").replace("\uFEFF", ""));

        texture = new Texture(xml.sibling(root.getAttribute("imagePath")));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        for (XmlReader.Element e : root.getChildrenByName("SubTexture")) {
            String name = e.getAttribute("name");
            int width = e.getIntAttribute("width");
            int height = e.getIntAttribute("height");
            boolean rotated = e.getBooleanAttribute("rotated", false);

            frames.put(name, new Frame(name,
                    e.getIntAttribute("x"), e.getIntAttribute("y"), width, height,
                    e.getIntAttribute("frameX", 0), e.getIntAttribute("frameY", 0),
                    e.getIntAttribute("frameWidth", rotated ? height : width),
                    e.getIntAttribute("frameHeight", rotated ? width : height),
                    rotated));
        }
    }

    /** All frames named prefix + number, in order. For example "BF idle dance". */
    public List<Frame> animation(String prefix) {
        return animations.computeIfAbsent(prefix, p -> {
            List<Frame> found = frames.values().stream()
                    .filter(f -> f.name().startsWith(p) && f.name().substring(p.length()).matches("\\d{1,9}"))
                    .sorted(Comparator.comparingInt((Frame f) -> Integer.parseInt(f.name().substring(p.length()))))
                    .toList();

            if (found.isEmpty()) throw new IllegalArgumentException("No animation: " + p);
            return found;
        });
    }

    @Override
    public int length(String prefix) {
        return animation(prefix).size();
    }

    @Override
    public float frameRate() {
        return 30;
    }

    @Override
    public void drawFrame(Batch batch, String prefix, int frame, float x, float y) {
        draw(batch, animation(prefix).get(frame), x, y);
    }


    /** (x, y) is the top-left corner of the untrimmed frame, in y-up coordinates. */
    public void draw(Batch batch, Frame f, float x, float y) {
        float color = batch.getPackedColor();
        float left = x - f.frameX() * scaleX;
        float top = y + f.frameY() * scaleY;

        for (int i = 0; i < 4; i++) {
            // Corners inside the atlas
            int u = i >= 2 ? f.width() : 0;
            int v = i == 1 || i == 2 ? f.height() : 0;

            // Rotated frames are stored turned 90 degrees clockwise
            int localX = f.rotated() ? v : u;
            int localY = f.rotated() ? f.width() - u : v;

            int o = i * 5;
            vertices[o] = left + localX * scaleX;
            vertices[o + 1] = top - localY * scaleY;
            vertices[o + 2] = color;
            vertices[o + 3] = (f.x() + u) / (float) texture.getWidth();
            vertices[o + 4] = (f.y() + v) / (float) texture.getHeight();
        }

        batch.draw(texture, vertices, 0, vertices.length);
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}