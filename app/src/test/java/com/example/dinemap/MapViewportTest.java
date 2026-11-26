package com.example.dinemap;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class MapViewportTest {
    private static final float TOLERANCE = 0.001f;

    @Test
    public void movingPinchFocusKeepsTheSameWorldPoint() {
        MapViewport map = new MapViewport(700, 510);
        map.resize(400, 340);
        float x = map.worldX(198);
        float y = map.worldY(160);
        map.zoom(198, 160, 216, 179, 2);
        assertEquals(x, map.worldX(216), TOLERANCE);
        assertEquals(y, map.worldY(179), TOLERANCE);
        map.zoom(216, 179, 216, 179, 100);
        assertEquals(map.fitScale() * 4.5f, map.scale, TOLERANCE);
        map.zoom(216, 179, 216, 179, 0.001f);
        assertEquals(map.fitScale(), map.scale, TOLERANCE);
    }

    @Test
    public void hitTestingAfterZoomAndPanPreservesSeatEdgesAndAisles() {
        Auditorium room = new Auditorium();
        MapViewport map = new MapViewport(room.width, room.height);
        map.resize(390, 310);
        map.zoom(190, 155, 190, 155, 2.5f);
        map.pan(-32, 15);
        Auditorium.Seat seat = room.seats.get(74);
        float edge = seat.x + seat.width - 0.1f;
        assertSame(seat, room.hit(map.worldX(map.screenX(edge)),
                map.worldY(map.screenY(seat.centerY()))));
        assertNull(room.hit(map.worldX(map.screenX(edge + 0.5f)), seat.centerY()));
        assertNull(room.hit(map.worldX(map.screenX(room.aisleCenters[1])), seat.centerY()));

        map.pan(100_000, -100_000);
        assertTrue(map.left < 390 && map.screenX(room.width) > 0);
        assertTrue(map.top < 310 && map.screenY(room.height) > 0);
    }
}
