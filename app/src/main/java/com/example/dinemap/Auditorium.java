package com.example.dinemap;

import java.util.ArrayList;
import java.util.List;

final class Auditorium {
    enum Type {
        STANDARD("Thường", 80_000, 1), VIP("VIP", 110_000, 1), COUPLE("Đôi", 180_000, 2);

        final String label;
        final int price;
        final int capacity;

        Type(String label, int price, int capacity) {
            this.label = label;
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

    static final class Area {
        final int index;
        final Type type;
        final float left, top, right, bottom;
        final int firstRow, lastRow;

        Area(int index, Type type, float left, float top, float right, float bottom,
             int firstRow, int lastRow) {
            this.index = index;
            this.type = type;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.firstRow = firstRow;
            this.lastRow = lastRow;
        }

        float centerX() {
            return (left + right) / 2;
        }

        float centerY() {
            return (top + bottom) / 2;
        }
    }

    static final class Seat {
        final int index;
        final String id;
        final Type type;
        final Status status;
        final float x, y, width;
        final int row;
        final Area area;

        Seat(int index, String id, Type type, Status status, float x, float y,
             float width, int row, Area area) {
            this.index = index;
            this.id = id;
            this.type = type;
            this.status = status;
            this.x = x;
            this.y = y;
            this.width = width;
            this.row = row;
            this.area = area;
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
    final List<Area> areas;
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
        float[] blockStarts = new float[BLOCKS.length];
        float right = MARGIN;
        for (int block = 0; block < BLOCKS.length; block++) {
            blockStarts[block] = right;
            right += BLOCKS[block] * PITCH;
            if (block < aisleCenters.length) {
                aisleCenters[block] = right + AISLE / 2;
                right += AISLE;
            }
        }
        width = right + MARGIN;

        List<Seat> generated = new ArrayList<>();
        List<Area> generatedAreas = new ArrayList<>();
        int row = 0;
        float y = ROW_START;
        for (Type type : Type.values()) {
            zoneY[type.ordinal()] = y;
            int rowCount = rowsPerType[type.ordinal()];
            int firstArea = generatedAreas.size();
            for (int block = 0; block < BLOCKS.length; block++) {
                float start = blockStarts[block];
                generatedAreas.add(new Area(generatedAreas.size(), type, start, y - 6,
                        start + BLOCKS[block] * PITCH, y + (rowCount - 1) * ROW_PITCH + SEAT_DEPTH + 7,
                        row, row + rowCount - 1));
            }
            for (int inZone = 0; inZone < rowCount; inZone++, row++) {
                rowLabels[row] = String.valueOf((char) ('A' + row));
                rowY[row] = y;
                int column = 1;
                for (int block = 0; block < BLOCKS.length; block++) {
                    for (int slot = 0; slot < BLOCKS[block]; slot += type.capacity) {
                        int index = generated.size();
                        Status status = index % 17 == 9
                                ? Status.LOCKED : index % 7 == 4 ? Status.BOOKED : Status.AVAILABLE;
                        generated.add(new Seat(index, rowLabels[row] + (column < 10 ? "0" : "") + column,
                                type, status, blockStarts[block] + slot * PITCH + 5, y,
                                type.capacity * PITCH - 10, row, generatedAreas.get(firstArea + block)));
                        column++;
                    }
                }
                y += ROW_PITCH;
            }
            y += ZONE_GAP;
        }
        height = rowY[totalRows - 1] + SEAT_DEPTH + 40;
        seats = List.copyOf(generated);
        areas = List.copyOf(generatedAreas);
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
