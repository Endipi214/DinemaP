package com.example.dinemap;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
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
import java.util.List;
import java.util.function.Consumer;

final class SeatMapView extends View {
    private static final Auditorium.Type[] TYPES = Auditorium.Type.values();
    private final Auditorium room;
    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path screen = new Path();
    private final Shader roomLight;
    private final Typeface bold = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final CinemaState state;
    private final MapViewport viewport;
    private final GestureDetector gestures;
    private final ScaleGestureDetector scaling;
    private final SeatAccessibility accessibility;
    private Consumer<Auditorium.Seat> onSeatTap;
    private ValueAnimator cameraAnimation;
    private Auditorium.Seat focusedSeat;
    private boolean multiTouch;

    SeatMapView(Context context, CinemaState state) {
        super(context);
        this.state = state;
        room = state.room;
        roomLight = new LinearGradient(0, 0, 0, room.height, 0xFF223248,
                Palette.PANEL, Shader.TileMode.CLAMP);
        viewport = new MapViewport(room.width, room.height);
        density = getResources().getDisplayMetrics().density;
        setContentDescription("Sơ đồ ghế phòng chiếu");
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
                    viewport.pan(-dx, -dy);
                    invalidate();
                }
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent event) {
                if (!multiTouch && onSeatTap != null) {
                    Auditorium.Seat seat = room.hit(viewport.worldX(event.getX()),
                            viewport.worldY(event.getY()));
                    if (seat != null) {
                        performClick();
                        onSeatTap.accept(seat);
                    }
                }
                return true;
            }
        });
        gestures.setOnDoubleTapListener(null);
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
                viewport.zoom(lastX, lastY, x, y, detector.getScaleFactor());
                lastX = x;
                lastY = y;
                invalidate();
                return true;
            }
        });
        scaling.setQuickScaleEnabled(false);
        float center = room.width / 2;
        screen.moveTo(room.width * 0.19f, Auditorium.SCREEN_TOP + 12);
        screen.quadTo(center, Auditorium.SCREEN_TOP - 9, room.width * 0.81f, Auditorium.SCREEN_TOP + 12);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        cancelCameraAnimation();
        viewport.resize(width, height);
    }

    void reset() {
        focusedSeat = null;
        animateCamera(room.width / 2, room.height / 2, viewport.fitScale());
    }

    void focusSeat(Auditorium.Seat seat) {
        focusedSeat = seat;
        animateCamera(seat.centerX(), seat.centerY(), viewport.fitScale() * 3f);
    }

    void refreshSeats() {
        if (focusedSeat != null && !state.isSelected(focusedSeat)) {
            focusedSeat = null;
        }
        accessibility.invalidateRoot();
        invalidate();
    }

    private void animateCamera(float x, float y, float scale) {
        cancelCameraAnimation();
        float startScale = viewport.scale;
        float startLeft = viewport.left;
        float startTop = viewport.top;
        viewport.center(x, y, scale);
        float targetScale = viewport.scale;
        float targetLeft = viewport.left;
        float targetTop = viewport.top;
        viewport.position(startScale, startLeft, startTop);
        cameraAnimation = ValueAnimator.ofFloat(0, 1);
        cameraAnimation.setDuration(320);
        cameraAnimation.addUpdateListener(animation -> {
            float progress = animation.getAnimatedFraction();
            viewport.position(startScale + (targetScale - startScale) * progress,
                    startLeft + (targetLeft - startLeft) * progress,
                    startTop + (targetTop - startTop) * progress);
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

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            cancelCameraAnimation();
            if (focusedSeat != null) {
                focusedSeat = null;
                invalidate();
            }
            multiTouch = false;
        } else if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) {
            multiTouch = true;
        }
        scaling.onTouchEvent(event);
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
        return accessibility.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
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
        canvas.save();
        canvas.translate(viewport.left, viewport.top);
        canvas.scale(viewport.scale, viewport.scale);
        drawRoom(canvas);
        for (Auditorium.Seat seat : room.seats) {
            drawSeat(canvas, seat);
        }
        canvas.restore();
    }

    private void drawRoom(Canvas canvas) {
        paint.setColor(Palette.TEXT);
        paint.setShader(roomLight);
        canvas.drawRoundRect(4, 4, room.width - 4, room.height - 4, 28, 28, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        paint.setColor(Palette.BORDER);
        canvas.drawRoundRect(4, 4, room.width - 4, room.height - 4, 28, 28, paint);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(28);
        paint.setColor(0x184EA8E8);
        canvas.drawPath(screen, paint);
        paint.setStrokeWidth(14);
        paint.setColor(0x3D65BFFF);
        canvas.drawPath(screen, paint);
        paint.setStrokeWidth(4);
        paint.setColor(0xFFB9E4FF);
        canvas.drawPath(screen, paint);
        paint.setStyle(Paint.Style.FILL);
        label(canvas, "MÀN CHIẾU", room.width / 2, 65, 23, Palette.TEXT);

        for (float aisle : room.aisleCenters) {
            paint.setColor(0xFF111A29);
            canvas.drawRoundRect(aisle - 12, 111, aisle + 12, room.height - 33, 12, 12, paint);
            for (int row = 0; row < room.rowY.length; row++) {
                float y = room.rowY[row] + 12;
                paint.setColor(0x46FFC36A);
                canvas.drawRoundRect(aisle - 6, y - 3, aisle + 6, y + 3, 3, 3, paint);
                paint.setColor(0xFFE7A85D);
                canvas.drawRoundRect(aisle - 3, y - 1, aisle + 3, y + 1, 1, 1, paint);
            }
        }

        for (int row = 0; row < room.rowY.length; row++) {
            float y = room.rowY[row] + 20;
            label(canvas, room.rowLabels[row], 24, y, 17, Palette.MUTED);
            label(canvas, room.rowLabels[row], room.width - 24, y, 17, Palette.MUTED);
        }
        for (Auditorium.Type type : TYPES) {
            float y = room.zoneY[type.ordinal()] - 15;
            paint.setColor(Palette.BORDER);
            paint.setStrokeWidth(2);
            canvas.drawLine(55, y - 5, room.width / 2 - 85, y - 5, paint);
            canvas.drawLine(room.width / 2 + 85, y - 5, room.width - 55, y - 5, paint);
            label(canvas, type.zoneLabel, room.width / 2, y, 18, Palette.MUTED);
        }
    }

    private void drawSeat(Canvas canvas, Auditorium.Seat seat) {
        float right = seat.x + seat.width;
        float bottom = seat.y + Auditorium.SEAT_DEPTH;
        boolean selected = state.isSelected(seat);
        if (selected) {
            paint.setColor(0x50FFC36A);
            canvas.drawRoundRect(seat.x - 3, seat.y - 3, right + 3, bottom + 3, 8, 8, paint);
        }
        paint.setColor(Palette.seatColor(seat.status, selected));
        canvas.drawRoundRect(seat.x, seat.y, right, bottom, 7, 7, paint);
        paint.setColor(0x330B1019);
        canvas.drawRoundRect(seat.x + 2, bottom - 7, right - 2, bottom, 4, 4, paint);
        paint.setColor(0x4AFFFFFF);
        paint.setStrokeWidth(2);
        canvas.drawLine(seat.x + 6, seat.y + 3, right - 6, seat.y + 3, paint);
        if (seat.type == Auditorium.Type.VIP) {
            paint.setColor(0xD9342632);
            canvas.drawLine(seat.x + 4, seat.y + 7, seat.x + 4, bottom - 5, paint);
            canvas.drawLine(right - 4, seat.y + 7, right - 4, bottom - 5, paint);
        } else if (seat.type == Auditorium.Type.COUPLE) {
            paint.setColor(0x99324450);
            canvas.drawLine(seat.centerX(), seat.y + 5, seat.centerX(), bottom - 7, paint);
        }

        float x = seat.centerX();
        float y = seat.centerY() - 1;
        paint.setColor(Palette.BACKGROUND);
        paint.setStrokeWidth(2.5f);
        if (selected) {
            canvas.drawLine(x - 4, y, x - 1, y + 3, paint);
            canvas.drawLine(x - 1, y + 3, x + 5, y - 4, paint);
        } else if (seat.status == Auditorium.Status.BOOKED) {
            canvas.drawLine(x - 4, y, x + 4, y, paint);
        } else if (seat.status == Auditorium.Status.LOCKED) {
            canvas.drawLine(x - 4, y - 4, x + 4, y + 4, paint);
            canvas.drawLine(x + 4, y - 4, x - 4, y + 4, paint);
        } else if (viewport.scale * Auditorium.PITCH / density >= 26f) {
            label(canvas, seat.id, x, y + 4, 11, Palette.BACKGROUND);
        }
        if (!state.matches(seat)) {
            paint.setColor(0xBA151D2A);
            canvas.drawRoundRect(seat.x - 3, seat.y - 3, right + 3, bottom + 3, 8, 8, paint);
        }
        if (focusedSeat == seat || accessibility.getKeyboardFocusedVirtualViewId() == seat.index) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f);
            paint.setColor(Palette.TEXT);
            canvas.drawRoundRect(seat.x - 3, seat.y - 3, right + 3, bottom + 3, 8, 8, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private void label(Canvas canvas, String text, float x, float baseline, float size, int color) {
        paint.setTypeface(bold);
        paint.setTextSize(size);
        paint.setColor(color);
        canvas.drawText(text, x, baseline, paint);
    }

    private final class SeatAccessibility extends ExploreByTouchHelper {
        SeatAccessibility() {
            super(SeatMapView.this);
        }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            Auditorium.Seat seat = room.hit(viewport.worldX(x), viewport.worldY(y));
            return seat != null && state.matches(seat) ? seat.index : INVALID_ID;
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            for (Auditorium.Seat seat : room.seats) {
                if (state.matches(seat) && viewport.screenX(seat.x) < getWidth()
                        && viewport.screenX(seat.x + seat.width) > 0
                        && viewport.screenY(seat.y) < getHeight()
                        && viewport.screenY(seat.y + Auditorium.SEAT_DEPTH) > 0) {
                    ids.add(seat.index);
                }
            }
        }

        @Override
        protected void onPopulateNodeForVirtualView(int id, @NonNull AccessibilityNodeInfoCompat node) {
            Auditorium.Seat seat = room.seats.get(id);
            boolean selected = state.isSelected(seat);
            node.setText(seat.id + " · " + seat.type.label);
            node.setStateDescription(selected ? "Đang chọn" : seat.status.label);
            node.setBoundsInParent(new Rect((int) viewport.screenX(seat.x), (int) viewport.screenY(seat.y),
                    (int) Math.ceil(viewport.screenX(seat.x + seat.width)),
                    (int) Math.ceil(viewport.screenY(seat.y + Auditorium.SEAT_DEPTH))));
            if (seat.status == Auditorium.Status.AVAILABLE && state.matches(seat)) {
                node.setClassName("android.widget.CompoundButton");
                node.setCheckable(true);
                node.setChecked(selected);
                node.setClickable(true);
                node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
            }
        }

        @Override
        protected boolean onPerformActionForVirtualView(int id, int action, android.os.Bundle arguments) {
            Auditorium.Seat seat = room.seats.get(id);
            if (action == AccessibilityNodeInfoCompat.ACTION_CLICK && onSeatTap != null
                    && state.matches(seat) && seat.status == Auditorium.Status.AVAILABLE) {
                onSeatTap.accept(seat);
                return true;
            }
            return false;
        }

        @Override
        protected void onVirtualViewKeyboardFocusChanged(int id, boolean focused) {
            invalidate();
        }
    }
}
