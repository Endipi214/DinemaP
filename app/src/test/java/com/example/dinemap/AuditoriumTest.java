package com.example.dinemap;

import org.junit.Test;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class AuditoriumTest {
    private final Auditorium room = new Auditorium();

    @Test
    public void generatedSeatsUseUniqueIdsAndFitTheRubric() {
        Set<String> ids = new HashSet<>();
        int capacity = 0;
        for (Auditorium.Seat seat : room.seats) {
            assertTrue(ids.add(seat.id));
            assertSame(seat, room.hit(seat.centerX(), seat.centerY()));
            capacity += seat.type.capacity;
        }
        assertTrue(ids.size() >= 150 && ids.size() <= 250);
        assertTrue(capacity > ids.size());
        assertEquals(3, room.aisleCenters.length + 1);
        assertNull(room.hit(room.aisleCenters[0], room.rowY[0] + 10));
    }

    @Test
    public void areasCoverAllNineTypeAndBlockCombinations() {
        assertEquals(9, room.areas.size());
        int[] counts = new int[room.areas.size()];
        for (Auditorium.Seat seat : room.seats) {
            assertEquals(seat.type.ordinal(), seat.area.index / Auditorium.BLOCKS.length);
            assertTrue(seat.x >= seat.area.left && seat.x + seat.width <= seat.area.right);
            assertTrue(seat.y >= seat.area.top && seat.y + Auditorium.SEAT_DEPTH <= seat.area.bottom);
            counts[seat.area.index]++;
        }
        org.junit.Assert.assertArrayEquals(new int[]{24, 48, 24, 12, 24, 12, 4, 8, 4}, counts);
    }
}
