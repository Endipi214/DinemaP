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
        assertEquals(0, state.matchCount());
        assertFalse(state.matches(available));
        assertTrue(state.isSelected(available));
        state.typeFilter = null;
        state.statusFilter = null;
        assertTrue(state.toggle(available));
        assertFalse(state.isSelected(available));
        assertFalse(state.toggle(state.room.seats.get(4)));
    }
}
