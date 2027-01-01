package net.maxurhino.loom_engine.backend.animation;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Null;
import net.maxurhino.loom_engine.backend.utils.InterpolatedCamera;
import net.maxurhino.loom_engine.backend.animation.atlases.Atlas;
import org.joml.Vector2f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class AnimatedSprite extends Sprite implements Disposable {
    public Animation animation;
    public String name;

    public AnimatedSprite() {
        this.animation = new Animation();
    }

    @Override
    public void setScale(float scaleXY) {
        super.setScale(scaleXY);
        animation.atlas.setScale(scaleXY);
    }

    @Override
    public void setScale(float scaleX, float scaleY) {
        super.setScale(scaleX, scaleY);
        animation.atlas.setScale(scaleX, scaleY);
    }

    /** Call once per frame with Gdx.graphics.getDeltaTime(). */
    public void update(float delta) {
        animation.time += delta;
    }

    public final Vector2f scrollFactor = new Vector2f(1, 1);

    public void draw(Batch batch, InterpolatedCamera camera) {
        if (animation.atlas == null || animation.curAnim == null) return;

        float x = getX();
        float y = getY();

        if (!scrollFactor.equals(1, 1)) {
            x += (camera.position.x - camera.initialWidth  / 2) * (1 - scrollFactor.x);
            y += (camera.position.y - camera.initialHeight / 2) * (1 - scrollFactor.y);
        }

        drawAt(batch, x, y);
    }

    protected void drawAt(Batch batch, float x, float y) {
        Animation.AnimData a = animation.animations.get(animation.curAnim);
        animation.atlas.draw(batch, a.frames().prefix(), a.frames().indices(),
                animation.time, a.fps(),
                x + a.offset.x, y + a.offset.y,
                a.loops()
        );
    }

    public static class Animation {
        /** indices == null means every frame of the prefix, in order. */
        public record PrefixIndices(String prefix, @Null int[] indices) {
            public PrefixIndices(String prefix) {
                this(prefix, (int[]) null);
            }

            /** indices is a comma-separated list such as "0, 1, 2, 3". */
            public PrefixIndices(String prefix, String indices) {
                this(prefix, Arrays.stream(indices.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .mapToInt(Integer::parseInt)
                        .toArray());
            }
        }

        public record AnimData(PrefixIndices frames, @Null Float fps, @Null Boolean loop, Vector2f offset) {
            public boolean loops() {
                return loop != null && loop;
            }
        }

        public Map<String, AnimData> animations = new HashMap<>();
        public float time;
        public String curAnim;

        public Atlas atlas;

        public void loadAtlas(FileHandle atlas) {
            this.atlas = Atlas.Detector.loadAtlas(atlas);
        }

        public void addByPrefix(String name, String prefix) {
            addByPrefix(name, prefix, null, null);
        }

        public void addByPrefix(String name, String prefix, @Null Float fps) {
            addByPrefix(name, prefix, fps, null);
        }

        public void addByPrefix(String name, String prefix, @Null Float fps, @Null Boolean loop) {
            addByPrefix(name, prefix, fps, loop, new Vector2f());
        }

        public void addByPrefix(String name, String prefix, @Null Float fps, @Null Boolean loop, Vector2f offset) {
            animations.put(name, new AnimData(new PrefixIndices(prefix), fps, loop, offset));
        }

        /** indices is a comma-separated list such as "0, 1, 2, 3". */
        public void addByNameAndIndices(String name, String prefix, String indices,
                                        @Null Float fps, @Null Boolean loop) {
            addByNameAndIndices(name, prefix, indices, fps, loop, new Vector2f());
        }

        public void addByNameAndIndices(String name, String prefix, String indices,
                                        @Null Float fps, @Null Boolean loop, Vector2f offset) {
            animations.put(name, new AnimData(new PrefixIndices(prefix, indices), fps, loop, offset));
        }

        public void play(String name) {
            play(name, true);
        }

        /** With force = false, an animation that's still playing isn't restarted. */
        public void play(String name, boolean force) {
            if (!animations.containsKey(name))
                throw new IllegalArgumentException("Unknown animation: " + name);
            if (!force && name.equals(curAnim) && !isFinished()) return;

            curAnim = name;
            time = 0;
        }

        public void stop() {
            curAnim = null;
        }

        /** Looping animations never finish. */
        public boolean isFinished() {
            if (atlas == null || curAnim == null) return false;
            AnimData a = animations.get(curAnim);
            return !a.loops() && time >= atlas.duration(a.frames().prefix(), a.frames().indices(), a.fps());
        }
    }

    @Override
    public void dispose() {
        if (this.animation.atlas != null) this.animation.atlas.dispose();
    }
}