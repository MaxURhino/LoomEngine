package net.maxurhino.loom_engine.backend.animation.atlases;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Null;
import com.badlogic.gdx.utils.XmlReader;

public abstract class Atlas implements Disposable {
    protected final float[] vertices = new float[20];

    protected float scaleX = 1, scaleY = 1;
    protected float rotation = 0;

    public void setScale(float scale) {
        setScale(scale, scale);
    }

    public float getRotation() {
        return rotation;
    }

    public void setRotation(float rotation) {
        this.rotation = rotation;
    }

    public void setScale(float scaleX, float scaleY) {
        this.scaleX = scaleX;
        this.scaleY = scaleY;
    }

    public Atlas(FileHandle file) {}

    public static final class Detector {
        public enum Type { SPARROW, ANIMATE, UNKNOWN }

        private Detector() {}

        /**
         * Accepts an Animate folder, a Sparrow .xml file,
         * or a path without an extension such as "characters/bf".
         */
        public static Type detect(FileHandle path) {
            if (path.child("Animation.json").exists() && path.child("spritemap.json").exists()
                    || path.child("Animation.json").exists() && path.child("spritemap1.json").exists())
                return Type.ANIMATE;

            FileHandle xml = path.extension().equalsIgnoreCase("xml") ? path : path.sibling(path.name() + ".xml");
            return isSparrow(xml) ? Type.SPARROW : Type.UNKNOWN;
        }

        public static Atlas loadAtlas(FileHandle path) {
            Type type = detect(path);
            return switch (type) {
                case SPARROW -> new SparrowAtlas(path);
                case ANIMATE -> new AnimateAtlas(path);
                default -> {
                    System.err.println("Type not implemented yet. Path: \"" + path + "\"");
                    yield null;
                }
            };
        }

        // Checks the content, since not every .xml file is an atlas
        private static boolean isSparrow(FileHandle xml) {
            if (!xml.exists() || xml.isDirectory()) return false;

            try {
                XmlReader.Element root = new XmlReader().parse(xml.readString("UTF-8").replace("\uFEFF", ""));
                return root.getName().equals("TextureAtlas")
                        && root.hasAttribute("imagePath")
                        && root.getChildByName("SubTexture") != null;
            } catch (RuntimeException e) {
                return false;
            }
        }
    }

    /** Total frames in this animation. */
    public abstract int length(String animThing);

    /** Frame rate used when an animation doesn't set its own. */
    public abstract float frameRate();

    /** Draws one frame. The frame must be between 0 and length - 1. */
    public abstract void drawFrame(Batch batch, String animThing, int frame, float x, float y);

    /** Frames actually played, taking indices into account. */
    public final int playLength(String animThing, @Null int[] indices) {
        return indices != null ? indices.length : length(animThing);
    }

    /** Length in seconds. */
    public final float duration(String animThing, @Null int[] indices, @Null Float fps) {
        return playLength(animThing, indices) / (fps == null ? frameRate() : fps);
    }

    /** The frame to show at this time, or -1 if there's nothing to show. */
    public final int frameAt(String animThing, @Null int[] indices, float time, @Null Float fps, boolean loop) {
        int count = playLength(animThing, indices);
        if (count == 0 || length(animThing) == 0) return -1;

        int step = Math.max(0, (int) (time * (fps == null ? frameRate() : fps)));
        step = loop ? step % count : Math.min(step, count - 1);

        int frame = indices != null ? indices[step] : step;
        return Math.clamp(frame, 0, length(animThing) - 1);
    }

    public final void draw(Batch batch, String animThing, @Null int[] indices, float time,
                           @Null Float fps, float x, float y, boolean loop) {
        int frame = frameAt(animThing, indices, time, fps, loop);
        if (frame >= 0) drawFrame(batch, animThing, frame, x, y);
    }
}
