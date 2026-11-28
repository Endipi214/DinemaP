package com.example.dinemap;

final class MapViewport {
    static final float MAX_ZOOM = 12f;
    private float fitLeft, fitTop, fitRight, fitBottom;
    private float contentLeft, contentTop, contentRight, contentBottom;
    private float width, height, minScale;
    float scale = 1;
    float left, top;

    MapViewport(float worldWidth, float worldHeight) {
        setFitBounds(0, 0, worldWidth, worldHeight);
    }

    void setFitBounds(float left, float top, float right, float bottom) {
        fitLeft = left;
        fitTop = top;
        fitRight = right;
        fitBottom = bottom;
        setContentBounds(left, top, right, bottom);
    }

    void setContentBounds(float left, float top, float right, float bottom) {
        contentLeft = left;
        contentTop = top;
        contentRight = right;
        contentBottom = bottom;
    }

    void resize(float width, float height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        float x = minScale == 0 ? fitCenterX() : worldX(this.width / 2);
        float y = minScale == 0 ? fitCenterY() : worldY(this.height / 2);
        float zoom = minScale == 0 ? 1 : scale / minScale;
        this.width = width;
        this.height = height;
        minScale = Math.min(width / (fitRight - fitLeft), height / (fitBottom - fitTop)) * 0.96f;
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

    float fitCenterX() {
        return (fitLeft + fitRight) / 2;
    }

    float fitCenterY() {
        return (fitTop + fitBottom) / 2;
    }

    float limitScale(float requestedScale) {
        return clamp(requestedScale, minScale, minScale * MAX_ZOOM);
    }

    void placeAt(float x, float y, float screenX, float screenY, float scale) {
        position(scale, screenX - x * scale, screenY - y * scale);
    }

    void pan(float dx, float dy) {
        position(scale, left + dx, top + dy);
    }

    void center(float x, float y, float requestedScale) {
        placeAt(x, y, width / 2, height / 2, limitScale(requestedScale));
    }

    void position(float scale, float left, float top) {
        this.scale = scale;
        this.left = bound(left + contentLeft * scale, width, (contentRight - contentLeft) * scale)
                - contentLeft * scale;
        this.top = bound(top + contentTop * scale, height, (contentBottom - contentTop) * scale)
                - contentTop * scale;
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
