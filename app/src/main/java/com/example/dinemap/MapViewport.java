package com.example.dinemap;

final class MapViewport {
    private final float worldWidth;
    private final float worldHeight;
    private float width, height, minScale;
    float scale = 1;
    float left, top;

    MapViewport(float worldWidth, float worldHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    void resize(float width, float height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        float x = minScale == 0 ? worldWidth / 2 : worldX(this.width / 2);
        float y = minScale == 0 ? worldHeight / 2 : worldY(this.height / 2);
        float zoom = minScale == 0 ? 1 : scale / minScale;
        this.width = width;
        this.height = height;
        minScale = Math.min(width / worldWidth, height / worldHeight) * 0.96f;
        center(x, y, zoom * minScale);
    }

    float worldX(float viewX) {
        return (viewX - left) / scale;
    }

    float worldY(float viewY) {
        return (viewY - top) / scale;
    }

    float screenX(float x) {
        return x * scale + left;
    }

    float screenY(float y) {
        return y * scale + top;
    }

    float fitScale() {
        return minScale;
    }

    void zoom(float oldX, float oldY, float newX, float newY, float factor) {
        float next = clamp(scale * factor, minScale, minScale * 4.5f);
        position(next, newX - worldX(oldX) * next, newY - worldY(oldY) * next);
    }

    void pan(float dx, float dy) {
        position(scale, left + dx, top + dy);
    }

    void center(float x, float y, float requestedScale) {
        float next = clamp(requestedScale, minScale, minScale * 4.5f);
        position(next, width / 2 - x * next, height / 2 - y * next);
    }

    void position(float scale, float left, float top) {
        this.scale = scale;
        this.left = bound(left, width, worldWidth * scale);
        this.top = bound(top, height, worldHeight * scale);
    }

    private static float bound(float offset, float viewport, float content) {
        float slack = Math.min(viewport, content) * 0.08f;
        return clamp(offset, Math.min(0, viewport - content) - slack,
                Math.max(0, viewport - content) + slack);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
