package net.maxurhino.loom_engine.backend.utils;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.Null;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import org.joml.Vector2f;

public class InterpolatedCamera extends OrthographicCamera {
    /** The point to move towards, or null to stay still. */
    @Null public Vector2f camTarget;
    /** The zoom level to move towards, or null to stay. 2 is twice as big. */
    @Null public Float targetZoom;

    /** Higher values follow faster. */
    public float speed = 4;

    public Viewport viewport;

    public float initialWidth, initialHeight;

    private float zoomLevel = 1;

    public InterpolatedCamera(float width, float height) {
        super(width, height);
        this.initialWidth = width;
        this.initialHeight = height;
        position.set(width / 2f, height / 2f, 0);
        update();
        this.viewport = new FitViewport(width, height, this);
    }

    public float getZoomLevel() {
        return zoomLevel;
    }

    /** Sets the zoom instantly. Must be above 0. */
    public void setZoomLevel(float level) {
        zoomLevel = level;
        zoom = 1 / level;
        update();
    }

    public void update(float delta) {
        float alpha = 1 - (float) Math.exp(-speed * delta);

        if (camTarget != null) {
            position.x += (camTarget.x - position.x) * alpha;
            position.y += (camTarget.y - position.y) * alpha;
        }
        if (targetZoom != null) {
            zoomLevel += (targetZoom - zoomLevel) * alpha;
            zoom = 1 / zoomLevel;
        }
        update();
    }

    /** Jumps to the targets without interpolating. */
    public void snapToTarget() {
        if (camTarget != null) position.set(camTarget.x, camTarget.y, 0);
        if (targetZoom != null) {
            zoomLevel = targetZoom;
            zoom = 1 / zoomLevel;
        }
        update();
    }
}