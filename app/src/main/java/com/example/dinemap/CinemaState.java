package com.example.dinemap;

import java.util.LinkedHashSet;
import java.util.Set;

final class CinemaState {
    final Auditorium room = new Auditorium();
    final Set<Auditorium.Seat> selected = new LinkedHashSet<>();
    Auditorium.Type typeFilter;
    Auditorium.Status statusFilter;

    boolean matches(Auditorium.Seat seat) {
        return (typeFilter == null || seat.type == typeFilter)
                && (statusFilter == null || seat.status == statusFilter);
    }

    int matchCount() {
        int count = 0;
        for (Auditorium.Seat seat : room.seats) {
            if (matches(seat)) {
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
        if (!selected.add(seat)) {
            selected.remove(seat);
        }
        return true;
    }

    boolean isSelected(Auditorium.Seat seat) {
        return selected.contains(seat);
    }
}
