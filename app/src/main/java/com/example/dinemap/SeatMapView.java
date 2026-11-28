package com.example.dinemap;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.customview.widget.ExploreByTouchHelper;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class SeatMapView extends View {
    private final Auditorium room;
    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface bold = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final CinemaState state;
    private final CinemaScene scene;
    private final MapViewport viewport;
    private final GestureDetector gestures;
    private final ScaleGestureDetector scaling;
    private final SeatAccessibility accessibility;
    private final float[] anchor = new float[3];
    private final float[] projected = new float[2];
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));
    private Consumer<Auditorium.Seat> onSeatTap;
    private Consumer<Auditorium.Area> onAreaTap;
    private ValueAnimator cameraAnimation;
    private float front, cameraX, cameraY;
    private Auditorium.Seat focusedSeat;
    private Auditorium.Seat inspectedSeat;
    private String inspectedTitle;
    private String inspectedPrice;
    private boolean multiTouch;

    SeatMapView(Context context, CinemaState state) {
        super(context);
        this.state = state;
        room = state.room;
        cameraX = room.width / 2;
        cameraY = room.height / 2;
        viewport = new MapViewport(room.width, room.height);
        scene = new CinemaScene(state);
        scene.fit(viewport);
        density = getResources().getDisplayMetrics().density;
        setContentDescription(context.getString(R.string.map_description));
        accessibility = new SeatAccessibility();
        ViewCompat.setAccessibilityDelegate(this, accessibility);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent event) {
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent first, MotionEvent current, float dx, float dy) {
                if (!multiTouch) {
                    if (state.viewer == null) {
                        viewport.pan(-dx, -dy);
                        invalidate();
                    } else {
                        float radiansPerPixel = 1.9f / Math.min(getWidth(), getHeight());
                        turn(dx * radiansPerPixel, -dy * radiansPerPixel);
                    }
                }
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent event) {
                if (!multiTouch && state.viewer == null) {
                    float x = event.getX(), y = event.getY();
                    if (state.area == null && onAreaTap != null) {
                        Auditorium.Area area = scene.hitArea(viewport.worldX(x), viewport.worldY(y));
                        if (area != null) {
                            performClick();
                            onAreaTap.accept(area);
                        }
                        return true;
                    }
                    Auditorium.Seat seat = hit(x, y);
                    if (canPick(seat) && onSeatTap != null) {
                        performClick();
                        onSeatTap.accept(seat);
                        showDetails(state.isSelected(seat) ? seat : null);
                    } else {
                        showDetails(null);
                    }
                }
                return true;
            }
        });
        gestures.setOnDoubleTapListener(null);
        gestures.setIsLongpressEnabled(false);
        scaling = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            private float lastX, lastY;

            @Override
            public boolean onScaleBegin(ScaleGestureDetector detector) {
                lastX = detector.getFocusX();
                lastY = detector.getFocusY();
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float x = detector.getFocusX();
                float y = detector.getFocusY();
                zoom(lastX, lastY, x, y, detector.getScaleFactor());
                lastX = x;
                lastY = y;
                invalidate();
                return true;
            }
        });
        scaling.setQuickScaleEnabled(false);
    }

    private void zoom(float oldX, float oldY, float newX, float newY, float factor) {
        float x = viewport.worldX(oldX);
        float y = viewport.worldY(oldY);
        scene.unprojectAnchor(x, y, anchor);
        float scale = viewport.limitScale(viewport.scale * factor);
        setPose(scale);
        scene.project(anchor[0], anchor[1], anchor[2], projected);
        if (Float.isFinite(projected[0]) && Float.isFinite(projected[1])) {
            viewport.placeAt(projected[0], projected[1], newX, newY, scale);
        } else {
            viewport.placeAt(x, y, newX, newY, scale);
        }
    }

    private Auditorium.Seat hit(float x, float y) {
        return scene.hit(viewport.worldX(x), viewport.worldY(y));
    }

    private boolean canPick(Auditorium.Seat seat) {
        return seat != null && state.area != null && seat.area == state.area && state.matches(seat);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        boolean firstLayout = oldWidth <= 0 || oldHeight <= 0;
        if (state.viewer == null || firstLayout) {
            viewport.resize(width, height);
        }
        if (firstLayout) {
            navigate(null, false);
        }
        if (state.viewer != null && width > 0 && height > 0) {
            scene.fromSeat(state.viewer, width, height);
        }
    }

    void reset() {
        if (state.viewer != null) {
            scene.resetLook();
            postInvalidateOnAnimation();
            return;
        }
        focusedSeat = null;
        showDetails(null);
        navigate(null, true);
    }

    void focusSeat(Auditorium.Seat seat) {
        focusedSeat = seat;
        showDetails(seat);
        navigate(seat, true);
    }

    void updateViewer() {
        if (state.viewer != null && movingCamera()) {
            navigate(null, false);
        }
        cancelCameraAnimation();
        if (state.viewer == null) {
            if (viewport.fitScale() > 0) {
                setPose(viewport.scale);
            }
            setContentDescription(getContext().getString(R.string.map_description));
        } else {
            if (getWidth() > 0 && getHeight() > 0) {
                scene.fromSeat(state.viewer, getWidth(), getHeight());
            }
            setContentDescription(getContext().getString(R.string.seat_view_title, state.viewer.id));
        }
        accessibility.invalidateRoot();
        invalidate();
    }

    void refreshSeats() {
        if (focusedSeat != null && !state.isSelected(focusedSeat)) {
            focusedSeat = null;
        }
        if (inspectedSeat != null && !state.isSelected(inspectedSeat)) {
            showDetails(null);
        }
        accessibility.invalidateRoot();
        invalidate();
    }

    private void showDetails(Auditorium.Seat seat) {
        inspectedSeat = seat;
        if (seat != null) {
            inspectedTitle = seat.id + " · Ghế " + seat.type.label;
            inspectedPrice = currency.format(seat.type.price);
        }
        invalidate();
    }

    private void setPose(float scale) {
        scene.map(scale / viewport.fitScale(), front, cameraX, cameraY, viewport);
    }

    private void navigate(Auditorium.Seat seat, boolean animate) {
        if (viewport.fitScale() <= 0) {
            return;
        }
        cancelCameraAnimation();
        float startRatio = viewport.scale / viewport.fitScale();
        float startX = viewport.worldX(getWidth() / 2f), startY = viewport.worldY(getHeight() / 2f);
        float startFront = front, startCameraX = cameraX, startCameraY = cameraY;
        Auditorium.Area area = state.area;
        float endFront = area == null ? 0 : 1;
        float endCameraX = area == null ? room.width / 2 : area.centerX();
        float endCameraY = area == null ? room.height / 2 : area.centerY();
        float endX = viewport.fitCenterX(), endY = viewport.fitCenterY(), endRatio = 1;
        scene.map(area == null ? 1 : 2.8f, endFront, endCameraX, endCameraY, viewport);
        if (area != null) {
            CinemaScene.Bounds bounds = scene.seatGroupBounds(area);
            float scale = Math.min(getWidth() / ((bounds.right - bounds.left) * 1.09f),
                    getHeight() / ((bounds.bottom - bounds.top) * 1.19f));
            endRatio = viewport.limitScale(scale) / viewport.fitScale();
            endX = (bounds.left + bounds.right) / 2;
            endY = (bounds.top + bounds.bottom) / 2;
            if (seat != null) {
                float[] marker = scene.chair(seat).marker;
                endX = marker[0];
                endY = marker[1];
                endRatio = Math.max(endRatio, Math.min(6, startRatio));
            }
        }
        final float targetRatio = endRatio, targetX = endX, targetY = endY;
        if (!animate) {
            front = endFront;
            cameraX = endCameraX;
            cameraY = endCameraY;
            setPose(targetRatio * viewport.fitScale());
            viewport.center(targetX, targetY, targetRatio * viewport.fitScale());
            return;
        }
        setPose(viewport.scale);
        cameraAnimation = ValueAnimator.ofFloat(0, 1);
        cameraAnimation.setDuration(680);
        cameraAnimation.addUpdateListener(animation -> {
            float progress = animation.getAnimatedFraction();
            front = startFront + (endFront - startFront) * progress;
            cameraX = startCameraX + (endCameraX - startCameraX) * progress;
            cameraY = startCameraY + (endCameraY - startCameraY) * progress;
            float animatedScale = viewport.fitScale() * startRatio
                    * (float) Math.pow(targetRatio / startRatio, progress);
            setPose(animatedScale);
            viewport.center(startX + (targetX - startX) * progress, startY + (targetY - startY) * progress,
                    animatedScale);
            if (progress == 1f) {
                accessibility.invalidateRoot();
            }
            invalidate();
        });
        cameraAnimation.start();
    }

    private void cancelCameraAnimation() {
        if (cameraAnimation != null) {
            cameraAnimation.cancel();
            cameraAnimation = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelCameraAnimation();
        super.onDetachedFromWindow();
    }

    void setOnSeatTap(Consumer<Auditorium.Seat> listener) {
        onSeatTap = listener;
    }

    void setOnAreaTap(Consumer<Auditorium.Area> listener) {
        onAreaTap = listener;
    }

    private boolean movingCamera() {
        return cameraAnimation != null && cameraAnimation.isRunning();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (movingCamera()) {
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (focusedSeat != null) {
                focusedSeat = null;
                invalidate();
            }
            multiTouch = false;
        } else if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) {
            multiTouch = true;
        }
        if (state.viewer == null) {
            scaling.onTouchEvent(event);
        }
        gestures.onTouchEvent(event);
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent event) {
        return accessibility.dispatchHoverEvent(event) || super.dispatchHoverEvent(event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (state.viewer != null && event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    turn(-0.16f, 0);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    turn(0.16f, 0);
                    return true;
                case KeyEvent.KEYCODE_DPAD_UP:
                    turn(0, 0.16f);
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    turn(0, -0.16f);
                    return true;
                default:
                    break;
            }
        }
        return accessibility.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
    }

    private void turn(float yaw, float pitch) {
        scene.moveLook(yaw, pitch);
        postInvalidateOnAnimation();
    }

    @Override
    protected void onFocusChanged(boolean focused, int direction, Rect previous) {
        super.onFocusChanged(focused, direction, previous);
        if (accessibility != null) {
            accessibility.onFocusChanged(focused, direction, previous);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Palette.BACKGROUND);
        if (state.viewer != null) {
            if (getWidth() > 0 && getHeight() > 0) {
                scene.drawSeatView(canvas, state.viewer, getWidth(), getHeight());
            }
            return;
        }
        canvas.save();
        canvas.translate(viewport.left, viewport.top);
        canvas.scale(viewport.scale, viewport.scale);
        scene.draw(canvas, viewport.worldX(0), viewport.worldY(0), viewport.worldX(getWidth()),
                viewport.worldY(getHeight()), viewport.scale / density, focusedSeat,
                accessibility.getKeyboardFocusedVirtualViewId());
        canvas.restore();
        drawDetails(canvas);
    }

    private void drawDetails(Canvas canvas) {
        if (inspectedSeat == null || viewport.scale < viewport.fitScale() * 1.25f) {
            return;
        }
        CinemaScene.ProjectedMesh chair = scene.chair(inspectedSeat);
        float x = viewport.screenX(chair.marker[0]);
        float top = viewport.screenY(chair.top);
        float bottom = viewport.screenY(chair.bottom);
        if (x < 0 || x > getWidth() || bottom < 0 || top > getHeight()) {
            return;
        }
        float width = 139 * density;
        float height = 52 * density;
        float left = Math.max(6 * density, Math.min(x - width / 2, getWidth() - width - 6 * density));
        boolean above = top > height + 12 * density;
        float y = above ? top - height - 9 * density : bottom + 9 * density;
        y = Math.max(6 * density, Math.min(y, getHeight() - height - 6 * density));
        paint.setColor(0xFFAD7D4C);
        paint.setStrokeWidth(density);
        float edge = above ? y + height : y;
        canvas.drawLine(x, edge, x, above ? top : bottom, paint);
        paint.setColor(0xFF161929);
        canvas.drawRoundRect(left, y, left + width, y + height, 11 * density, 11 * density, paint);
        paint.setColor(0xFFAD7D4C);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        canvas.drawRoundRect(left, y, left + width, y + height, 11 * density, 11 * density, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(bold);
        paint.setTextSize(13 * density);
        paint.setColor(Palette.TEXT);
        canvas.drawText(inspectedTitle, left + 11 * density, y + 20 * density, paint);
        paint.setTextSize(12 * density);
        paint.setColor(Palette.SELECTED);
        canvas.drawText(inspectedPrice, left + 11 * density, y + 38 * density, paint);
    }

    private final class SeatAccessibility extends ExploreByTouchHelper {
        SeatAccessibility() {
            super(SeatMapView.this);
        }

        @Override
        protected void onPopulateNodeForHost(@NonNull AccessibilityNodeInfoCompat node) {
            if (state.area == null) {
                node.setCollectionInfo(AccessibilityNodeInfoCompat.CollectionInfoCompat.obtain(
                        Auditorium.Type.values().length, Auditorium.BLOCKS.length, false));
            }
        }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            if (state.viewer != null || movingCamera()) {
                return INVALID_ID;
            }
            if (state.area == null) {
                Auditorium.Area area = scene.hitArea(viewport.worldX(x), viewport.worldY(y));
                return area == null ? INVALID_ID : room.seats.size() + area.index;
            }
            Auditorium.Seat seat = hit(x, y);
            return canPick(seat) ? seat.index : INVALID_ID;
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            if (state.viewer != null || movingCamera()) {
                return;
            }
            if (state.area == null) {
                for (Auditorium.Area area : room.areas) {
                    ids.add(room.seats.size() + area.index);
                }
                return;
            }
            for (Auditorium.Seat seat : room.seats) {
                if (canPick(seat) && scene.chair(seat).intersects(viewport.worldX(0), viewport.worldY(0),
                        viewport.worldX(getWidth()), viewport.worldY(getHeight()))) {
                    ids.add(seat.index);
                }
            }
        }

        @Override
        protected void onPopulateNodeForVirtualView(int id, @NonNull AccessibilityNodeInfoCompat node) {
            if (id >= room.seats.size()) {
                Auditorium.Area area = room.areas.get(id - room.seats.size());
                node.setText(area.type.label);
                node.setClassName("android.widget.Button");
                node.setCollectionItemInfo(AccessibilityNodeInfoCompat.CollectionItemInfoCompat.obtain(
                        area.type.ordinal(), 1, area.index % Auditorium.BLOCKS.length, 1, false));
                node.setBoundsInParent(screenBounds(scene.areaBounds(area)));
                if (state.area == null && state.viewer == null) {
                    node.setClickable(true);
                    node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
                }
                return;
            }
            Auditorium.Seat seat = room.seats.get(id);
            boolean selected = state.isSelected(seat);
            node.setText(seat.id + " · " + seat.type.label);
            node.setStateDescription(selected ? "Đang chọn" : seat.status.label);
            node.setBoundsInParent(screenBounds(scene.chair(seat)));
            if (seat.status == Auditorium.Status.AVAILABLE && canPick(seat) && state.viewer == null) {
                node.setClassName("android.widget.CompoundButton");
                node.setCheckable(true);
                node.setChecked(selected);
                node.setClickable(true);
                node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
            }
        }

        @Override
        protected boolean onPerformActionForVirtualView(int id, int action, android.os.Bundle arguments) {
            if (action != AccessibilityNodeInfoCompat.ACTION_CLICK || state.viewer != null || movingCamera()) {
                return false;
            }
            if (id >= room.seats.size()) {
                if (state.area == null && onAreaTap != null) {
                    onAreaTap.accept(room.areas.get(id - room.seats.size()));
                    return true;
                }
                return false;
            }
            Auditorium.Seat seat = room.seats.get(id);
            if (onSeatTap != null && canPick(seat) && seat.status == Auditorium.Status.AVAILABLE) {
                onSeatTap.accept(seat);
                showDetails(state.isSelected(seat) ? seat : null);
                return true;
            }
            return false;
        }

        @Override
        protected void onVirtualViewKeyboardFocusChanged(int id, boolean focused) {
            invalidate();
        }
    }

    private Rect screenBounds(CinemaScene.Bounds bounds) {
        return new Rect((int) viewport.screenX(bounds.left), (int) viewport.screenY(bounds.top),
                (int) Math.ceil(viewport.screenX(bounds.right)), (int) Math.ceil(viewport.screenY(bounds.bottom)));
    }
}
