package com.example.dinemap;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CinemaStateTest {
    @Test
    public void filtersPreserveSelectionAndReportEmptyCombination() {
        CinemaState state = new CinemaState();
        Auditorium.Seat available = state.room.seats.get(0);
        assertTrue(state.toggle(available));
        state.typeFilter = Auditorium.Type.COUPLE;
        state.statusFilter = Auditorium.Status.LOCKED;
        state.area = available.area;
        assertEquals(0, state.matchCount());
        assertFalse(state.matches(available));
        assertTrue(state.isSelected(available));
        state.area = null;
        assertTrue(state.matchCount() > 0);
        state.typeFilter = null;
        state.statusFilter = null;
        assertTrue(state.toggle(available));
        assertFalse(state.isSelected(available));
        assertFalse(state.toggle(state.room.seats.get(4)));
    }

    @Test
    public void selectionModeReplacesOrKeepsSeatsAndPreservesTheLatestWhenReduced() {
        CinemaState state = new CinemaState();
        Auditorium.Seat first = state.room.seats.get(0);
        Auditorium.Seat second = state.room.seats.get(103);
        state.toggle(first);
        assertFalse(state.toggle(state.room.seats.get(4)));
        assertTrue(state.isSelected(first));

        state.toggle(second);
        assertFalse(state.isSelected(first));
        assertTrue(state.isSelected(second));

        state.setMultipleSeats(true);
        state.toggle(first);
        assertEquals(2, state.selected.size());
        state.setMultipleSeats(false);
        assertEquals(1, state.selected.size());
        assertTrue(state.isSelected(first));
        state.toggle(first);
        assertTrue(state.selected.isEmpty());
    }
}
