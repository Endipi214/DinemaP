package com.example.dinemap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

final class SeatMapView extends View {
    private static final Auditorium.Type[] TYPES = Auditorium.Type.values();
    private final Auditorium room;
    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path screen = new Path();
    private final Typeface bold = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private float scale = 1f;
    private float left;
    private float top;

    SeatMapView(Context context, Auditorium room) {
        super(context);
        this.room = room;
        density = getResources().getDisplayMetrics().density;
        float center = room.width / 2;
        screen.moveTo(room.width * 0.19f, Auditorium.SCREEN_TOP + 12);
        screen.quadTo(center, Auditorium.SCREEN_TOP - 9, room.width * 0.81f, Auditorium.SCREEN_TOP + 12);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        scale = Math.min(width / room.width, height / room.height) * 0.96f;
        left = (width - room.width * scale) / 2;
        top = (height - room.height * scale) / 2;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Palette.BACKGROUND);
        canvas.save();
        canvas.translate(left, top);
        canvas.scale(scale, scale);
        drawRoom(canvas);
        for (Auditorium.Seat seat : room.seats) {
            drawSeat(canvas, seat);
        }
        canvas.restore();
    }

    private void drawRoom(Canvas canvas) {
        paint.setColor(Palette.PANEL);
        canvas.drawRoundRect(4, 4, room.width - 4, room.height - 4, 23, 23, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        paint.setColor(Palette.BORDER);
        canvas.drawRoundRect(4, 4, room.width - 4, room.height - 4, 23, 23, paint);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(16);
        paint.setColor(0x304EA8E8);
        canvas.drawPath(screen, paint);
        paint.setStrokeWidth(5);
        paint.setColor(0xFFADDBFF);
        canvas.drawPath(screen, paint);
        paint.setStyle(Paint.Style.FILL);
        label(canvas, "MÀN CHIẾU", room.width / 2, 65, 23, Palette.TEXT);

        for (float aisle : room.aisleCenters) {
            paint.setColor(0xFF202C3E);
            canvas.drawRoundRect(aisle - 12, 111, aisle + 12, room.height - 33, 12, 12, paint);
            paint.setColor(0xFFB28254);
            for (int row = 0; row < room.rowY.length; row++) {
                canvas.drawCircle(aisle, room.rowY[row] + 12, 2.3f, paint);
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
        paint.setColor(Palette.seatColor(seat.status, false));
        canvas.drawRoundRect(seat.x, seat.y, right, bottom, 6, 6, paint);
        paint.setColor(0x660B1019);
        paint.setStrokeWidth(3);
        canvas.drawLine(seat.x + 5, bottom - 4, right - 5, bottom - 4, paint);
        if (seat.type == Auditorium.Type.VIP) {
            paint.setColor(Palette.SELECTED);
            canvas.drawLine(seat.x + 6, seat.y + 3, right - 6, seat.y + 3, paint);
        } else if (seat.type == Auditorium.Type.COUPLE) {
            canvas.drawLine(seat.centerX(), seat.y + 5, seat.centerX(), bottom - 7, paint);
        }

        float x = seat.centerX();
        float y = seat.centerY() - 1;
        paint.setColor(Palette.BACKGROUND);
        if (seat.status == Auditorium.Status.BOOKED) {
            canvas.drawLine(x - 4, y, x + 4, y, paint);
        } else if (seat.status == Auditorium.Status.LOCKED) {
            canvas.drawLine(x - 4, y - 4, x + 4, y + 4, paint);
            canvas.drawLine(x + 4, y - 4, x - 4, y + 4, paint);
        } else if (scale * Auditorium.PITCH / density >= 26f) {
            label(canvas, seat.id, x, y + 4, 11, Palette.BACKGROUND);
        }
    }

    private void label(Canvas canvas, String text, float x, float baseline, float size, int color) {
        paint.setTypeface(bold);
        paint.setTextSize(size);
        paint.setColor(color);
        canvas.drawText(text, x, baseline, paint);
    }
}
