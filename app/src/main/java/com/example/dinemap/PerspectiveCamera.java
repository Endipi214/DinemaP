package com.example.dinemap;

final class PerspectiveCamera {
    private final float centerX;
    private final float centerY;
    private float pitchSin, pitchCos, yawSin, yawCos, distance;
    private float pivotX, pivotY;
    private boolean fromSeat;
    private float eyeX, eyeY, eyeZ, forwardX, forwardY, rightX, rightY;
    private float focal, imageX, imageY, viewHeight;
    private static final float NEAR = 8;
    private static final float MIN_PITCH = (float) Math.toRadians(-32);
    private static final float MAX_PITCH = (float) Math.toRadians(43);
    private float aimYaw, aimPitch;
    private float sideSlope, upperSlope, lowerSlope, sideRadius, upperRadius, lowerRadius;

    PerspectiveCamera(float centerX, float centerY) {
        this.centerX = centerX;
        this.centerY = centerY;
        setMapView(0, centerX, centerY);
    }

    void setMapView(float front, float focusX, float focusY) {
        fromSeat = false;
        pivotX = focusX;
        pivotY = focusY;
        float pitch = 0.36f + 0.64f * front;
        float yaw = -(float) Math.PI * front;
        pitchSin = (float) Math.sin(pitch);
        pitchCos = (float) Math.cos(pitch);
        yawSin = (float) Math.sin(yaw);
        yawCos = (float) Math.cos(yaw);
        distance = 2_900f - 1_600f * front;
    }

    void setSeatView(float x, float y, float z, float width, float height) {
        fromSeat = true;
        eyeX = x;
        eyeY = y;
        eyeZ = z;
        float targetX = centerX - x, targetY = CinemaModels.SCREEN_CENTER_Y - y;
        float targetZ = CinemaModels.SCREEN_CENTER_Z - z;
        aimYaw = (float) Math.atan2(targetX, -targetY);
        aimPitch = (float) Math.atan2(targetZ, Math.hypot(targetX, targetY));
        focal = Math.max(width * 0.58f, height * 0.56f);
        imageX = width / 2;
        viewHeight = height;
        sideSlope = imageX / focal;
        sideRadius = (float) Math.hypot(1, sideSlope);
        look(0, 0);
    }

    float clampLookPitch(float offset) {
        float upper = Math.max(MAX_PITCH, aimPitch);
        return Math.max(MIN_PITCH - aimPitch, Math.min(upper - aimPitch, offset));
    }

    void look(float yawOffset, float pitchOffset) {
        float yaw = aimYaw + yawOffset;
        float pitch = aimPitch + clampLookPitch(pitchOffset);
        float sinYaw = (float) Math.sin(yaw), cosYaw = (float) Math.cos(yaw);
        forwardX = sinYaw;
        forwardY = -cosYaw;
        rightX = cosYaw;
        rightY = sinYaw;
        // Shift the vertical frame while keeping the projection level and object sizes constant.
        imageY = viewHeight * 0.41f + focal * (float) Math.tan(pitch);
        upperSlope = imageY / focal;
        lowerSlope = (viewHeight - imageY) / focal;
        upperRadius = (float) Math.hypot(1, upperSlope);
        lowerRadius = (float) Math.hypot(1, lowerSlope);
    }

    boolean couldSeeChair(float x, float y, float z, float radius) {
        float dx = x - eyeX, dy = y - eyeY;
        float depth = seatDepth(x, y);
        float lateral = rightX * dx + rightY * dy;
        float vertical = eyeZ - z;
        return depth + radius >= NEAR && Math.abs(lateral) <= depth * sideSlope + radius * sideRadius
                && vertical >= -depth * upperSlope - radius * upperRadius
                && vertical <= depth * lowerSlope + radius * lowerRadius;
    }

    float project(float x, float y, float z, float[] screen, int offset) {
        if (fromSeat) {
            float dx = x - eyeX, dy = y - eyeY;
            float depth = seatDepth(x, y);
            if (depth < NEAR - 0.01f) {
                return Float.NaN;
            }
            float perspective = focal / depth;
            screen[offset] = imageX + (rightX * dx + rightY * dy) * perspective;
            screen[offset + 1] = imageY + (eyeZ - z) * perspective;
            return -depth;
        }
        float lateral = yawCos * (x - pivotX) - yawSin * (y - pivotY);
        float forward = yawSin * (x - pivotX) + yawCos * (y - pivotY);
        float depth = pitchSin * forward + pitchCos * z;
        float perspective = distance / (distance - depth);
        screen[offset] = centerX + lateral * perspective;
        screen[offset + 1] = centerY + (pitchCos * forward - pitchSin * z) * perspective;
        return depth;
    }

    float nearDistance(float x, float y, float z) {
        return fromSeat ? seatDepth(x, y) - NEAR : 1;
    }

    private float seatDepth(float x, float y) {
        return forwardX * (x - eyeX) + forwardY * (y - eyeY);
    }

    void unproject(float x, float y, float z, float[] world) {
        float screenY = y - centerY;
        float forward = (screenY * (distance - pitchCos * z) + distance * pitchSin * z)
                / (distance * pitchCos + screenY * pitchSin);
        float lateral = (x - centerX) * (distance - pitchSin * forward - pitchCos * z) / distance;
        world[0] = pivotX + yawCos * lateral + yawSin * forward;
        world[1] = pivotY - yawSin * lateral + yawCos * forward;
    }
}
