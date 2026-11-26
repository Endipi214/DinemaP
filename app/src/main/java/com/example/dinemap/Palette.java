package com.example.dinemap;

final class Palette {
    static final int BACKGROUND = 0xFF0B1019;
    static final int PANEL = 0xFF151D2A;
    static final int BORDER = 0xFF2B394C;
    static final int TEXT = 0xFFF2F4F7;
    static final int MUTED = 0xFFA8B6C9;
    static final int AVAILABLE = 0xFF60B6AA;
    static final int SELECTED = 0xFFFFC36A;
    static final int BOOKED = 0xFF9A5964;
    static final int LOCKED = 0xFF6A7688;

    private Palette() {}

    static int seatColor(Auditorium.Status status, boolean selected) {
        if (selected) {
            return SELECTED;
        }
        switch (status) {
            case BOOKED:
                return BOOKED;
            case LOCKED:
                return LOCKED;
            default:
                return AVAILABLE;
        }
    }
}
