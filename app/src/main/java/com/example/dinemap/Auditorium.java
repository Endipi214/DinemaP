package com.example.dinemap;

import java.util.ArrayList;
import java.util.List;

final class Auditorium {
    enum Type {
        STANDARD("Thường", 80_000, 1), VIP("VIP", 110_000, 1), COUPLE("Đôi", 180_000, 2);

        final String label;
        final String zoneLabel;
        final int price;
        final int capacity;

        Type(String label, int price, int capacity) {
            this.label = label;
            this.zoneLabel = "Khu " + label;
            this.price = price;
            this.capacity = capacity;
        }
    }

    enum Status {
        AVAILABLE("Còn trống"), BOOKED("Đã đặt"), LOCKED("Bị khóa");

        final String label;

        Status(String label) {
            this.label = label;
        }
    }

    static final int[] BLOCKS = {4, 8, 4};
    static final float PITCH = 38f;
    static final float AISLE = 40f;
    static final float MARGIN = 38f;
    static final float ROW_START = 119f;
    static final float ROW_PITCH = 40f;
    static final float ZONE_GAP = 22f;
    static final float SCREEN_TOP = 28f;

    static final class Seat {
        final int index;
        final String id;
        final Type type;
        final Status status;
        final float x, y, width;
        final int row;

        Seat(int index, String id, Type type, Status status, float x, float y,
             float width, int row) {
            this.index = index;
            this.id = id;
            this.type = type;
            this.status = status;
            this.x = x;
            this.y = y;
            this.width = width;
            this.row = row;
        }

        float centerX() {
            return x + width / 2;
        }

        float centerY() {
            return y + SEAT_DEPTH / 2;
        }
    }

    static final float SEAT_DEPTH = 27f;
    final List<Seat> seats;
    final float[] rowY;
    final float[] zoneY = new float[Type.values().length];
    final String[] rowLabels;
    final float[] aisleCenters = new float[BLOCKS.length - 1];
    final float width;
    final float height;

    Auditorium() {
        int[] rowsPerType = {6, 3, 2};
        int totalRows = 0;
        for (int count : rowsPerType) {
            totalRows += count;
        }
        rowY = new float[totalRows];
        rowLabels = new String[totalRows];
        float right = MARGIN;
        for (int block = 0; block < BLOCKS.length; block++) {
            right += BLOCKS[block] * PITCH;
            if (block < aisleCenters.length) {
                aisleCenters[block] = right + AISLE / 2;
                right += AISLE;
            }
        }
        width = right + MARGIN;

        List<Seat> generated = new ArrayList<>();
        int row = 0;
        float y = ROW_START;
        for (Type type : Type.values()) {
            zoneY[type.ordinal()] = y;
            for (int inZone = 0; inZone < rowsPerType[type.ordinal()]; inZone++, row++) {
                rowLabels[row] = String.valueOf((char) ('A' + row));
                rowY[row] = y;
                float blockX = MARGIN;
                int column = 1;
                for (int block : BLOCKS) {
                    for (int slot = 0; slot < block; slot += type.capacity) {
                        int index = generated.size();
                        Status status = index % 17 == 9 && type != Type.COUPLE
                                ? Status.LOCKED : index % 7 == 4 ? Status.BOOKED : Status.AVAILABLE;
                        generated.add(new Seat(index, rowLabels[row] + (column < 10 ? "0" : "") + column,
                                type, status, blockX + slot * PITCH + 5, y,
                                type.capacity * PITCH - 10, row));
                        column++;
                    }
                    blockX += block * PITCH + AISLE;
                }
                y += ROW_PITCH;
            }
            y += ZONE_GAP;
        }
        height = rowY[totalRows - 1] + SEAT_DEPTH + 40;
        seats = List.copyOf(generated);
    }

    Seat hit(float x, float y) {
        for (Seat seat : seats) {
            if (x >= seat.x && x <= seat.x + seat.width
                    && y >= seat.y && y <= seat.y + SEAT_DEPTH) {
                return seat;
            }
        }
        return null;
    }
}
