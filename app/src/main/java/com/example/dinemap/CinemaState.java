package com.example.dinemap;

import java.util.LinkedHashSet;
import java.util.Set;

final class CinemaState {
    final Auditorium room = new Auditorium();
    final Set<Auditorium.Seat> selected = new LinkedHashSet<>();
    Auditorium.Type typeFilter;
    Auditorium.Status statusFilter;
    Auditorium.Area area;
    Auditorium.Seat previewSeat;
    Auditorium.Seat viewer;
    float lookYaw;
    float lookPitch;
    boolean multipleSeats;

    boolean matches(Auditorium.Seat seat) {
        return (typeFilter == null || seat.type == typeFilter)
                && (statusFilter == null || seat.status == statusFilter);
    }

    int matchCount() {
        int count = 0;
        for (Auditorium.Seat seat : room.seats) {
            if ((area == null || seat.area == area) && matches(seat)) {
                count++;
            }
        }
        return count;
    }

    String filterLabel() {
        if (typeFilter == null) {
            return statusFilter == null ? "" : statusFilter.label;
        }
        return statusFilter == null ? "Ghế " + typeFilter.label
                : "Ghế " + typeFilter.label + " · " + statusFilter.label;
    }

    boolean toggle(Auditorium.Seat seat) {
        if (seat.status != Auditorium.Status.AVAILABLE) {
            return false;
        }
        if (!selected.remove(seat)) {
            if (!multipleSeats) {
                selected.clear();
            }
            selected.add(seat);
        }
        return true;
    }

    void setMultipleSeats(boolean enabled) {
        multipleSeats = enabled;
        if (!enabled && selected.size() > 1) {
            Auditorium.Seat latest = null;
            for (Auditorium.Seat seat : selected) {
                latest = seat;
            }
            selected.clear();
            selected.add(latest);
        }
    }

    boolean isSelected(Auditorium.Seat seat) {
        return selected.contains(seat);
    }
}
