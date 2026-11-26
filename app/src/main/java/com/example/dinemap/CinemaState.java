package com.example.dinemap;

import java.util.LinkedHashSet;
import java.util.Set;

final class CinemaState {
    final Auditorium room = new Auditorium();
    final Set<Auditorium.Seat> selected = new LinkedHashSet<>();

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
