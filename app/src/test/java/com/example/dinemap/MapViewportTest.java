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
        map.placeAt(x, y, 216, 179, map.limitScale(map.scale * 2));
        assertEquals(x, map.worldX(216), TOLERANCE);
        assertEquals(y, map.worldY(179), TOLERANCE);
        map.placeAt(x, y, 216, 179, map.limitScale(map.scale * 100));
        assertEquals(map.fitScale() * MapViewport.MAX_ZOOM, map.scale, TOLERANCE);
        map.placeAt(x, y, 216, 179, map.limitScale(map.scale * 0.001f));
        assertEquals(map.fitScale(), map.scale, TOLERANCE);
    }

    @Test
    public void perspectiveKeepsTheSamePointWhenPinchTiltsTheCamera() {
        PerspectiveCamera camera = new PerspectiveCamera(382, 300);
        float[] screen = new float[2];
        float[] world = new float[2];
        float height = 29;
        camera.project(250, 380, height, screen, 0);
        camera.unproject(screen[0], screen[1], height, world);
        assertEquals(250, world[0], TOLERANCE);
        assertEquals(380, world[1], TOLERANCE);

        camera.setMapView(1, 210, 375);
        camera.project(world[0], world[1], height, screen, 0);
        float raisedY = screen[1];
        camera.unproject(screen[0], screen[1], height, world);
        assertEquals(250, world[0], TOLERANCE);
        assertEquals(380, world[1], TOLERANCE);
        camera.project(world[0], world[1], 0, screen, 0);
        assertTrue(screen[1] > raisedY);
    }

    @Test
    public void seatViewAimsAtScreenAndRejectsPointsBehindTheViewer() {
        PerspectiveCamera camera = new PerspectiveCamera(382, 300);
        float[] image = new float[2];
        camera.setSeatView(145, 395, 62, 400, 600);
        camera.project(382, CinemaModels.SCREEN_CENTER_Y, CinemaModels.SCREEN_CENTER_Z, image, 0);
        assertEquals(200, image[0], TOLERANCE);
        assertEquals(246, image[1], TOLERANCE);
        assertTrue(Float.isNaN(camera.project(145, 435, 62, image, 0)));
    }

    @Test
    public void seatLookTurnsBothWaysAndClampsVerticalMotion() {
        PerspectiveCamera camera = new PerspectiveCamera(382, 300);
        float[] image = new float[2];
        camera.setSeatView(382, 395, 62, 400, 600);
        camera.look(0.25f, 0);
        camera.project(382, CinemaModels.SCREEN_CENTER_Y, CinemaModels.SCREEN_CENTER_Z, image, 0);
        assertTrue(image[0] < 200);
        camera.look(-0.25f, 0);
        camera.project(382, CinemaModels.SCREEN_CENTER_Y, CinemaModels.SCREEN_CENTER_Z, image, 0);
        assertTrue(image[0] > 200);

        float pitch = camera.clampLookPitch(30);
        camera.look(0, pitch);
        camera.project(382, CinemaModels.SCREEN_CENTER_Y, CinemaModels.SCREEN_CENTER_Z, image, 0);
        assertTrue(image[1] > 246);
        assertEquals(pitch, camera.clampLookPitch(pitch), TOLERANCE);
    }

    @Test
    public void verticalLookDoesNotResizeNearbyChairsAndKeepsGroundInTheFrustum() {
        Auditorium room = new Auditorium();
        for (String id : new String[]{"J03", "K02"}) {
            Auditorium.Seat seat = room.seats.stream().filter(value -> value.id.equals(id)).findFirst().get();
            PerspectiveCamera camera = new PerspectiveCamera(room.width / 2, room.height / 2);
            float floor = CinemaModels.floorHeight(seat.row);
            float eyeX = seat.centerX(), eyeY = seat.y + 10, eyeZ = floor + 37;
            camera.setSeatView(eyeX, eyeY, eyeZ, 430, 900);
            float[] straight = new float[4];
            float[] tilted = new float[4];
            camera.project(eyeX - 10, eyeY - 45, floor + 4, straight, 0);
            camera.project(eyeX + 10, eyeY - 48, floor + 30, straight, 2);
            for (float pitch : new float[]{camera.clampLookPitch(-10), camera.clampLookPitch(10)}) {
                camera.look(0, pitch);
                camera.project(eyeX - 10, eyeY - 45, floor + 4, tilted, 0);
                camera.project(eyeX + 10, eyeY - 48, floor + 30, tilted, 2);
                assertEquals(straight[0], tilted[0], TOLERANCE);
                assertEquals(straight[2], tilted[2], TOLERANCE);
                assertEquals(straight[3] - straight[1], tilted[3] - tilted[1], TOLERANCE);
                assertEquals(pitch > 0, tilted[1] > straight[1]);
                assertTrue(Float.isFinite(camera.project(eyeX + 10, eyeY - 24, floor, tilted, 0)));
            }
            assertTrue(Float.isNaN(camera.project(eyeX, eyeY - 2, floor, tilted, 0)));
        }
    }

    @Test
    public void hitTestingAfterZoomAndPanPreservesSeatEdgesAndAisles() {
        Auditorium room = new Auditorium();
        MapViewport map = new MapViewport(room.width, room.height);
        map.resize(390, 310);
        map.placeAt(map.worldX(190), map.worldY(155), 190, 155, map.limitScale(map.scale * 2.5f));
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
