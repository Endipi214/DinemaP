package com.example.dinemap;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.util.Arrays;
import java.util.Comparator;

final class CinemaScene {
    private final CinemaState state;
    private final PerspectiveCamera camera;
    private final ProjectedMesh venue;
    private final ProjectedMesh interior;
    private final ProjectedMesh seatFloor;
    private final ProjectedMesh seatStage;
    private final ProjectedMesh[] seats;
    private final ProjectedMesh[] seatsBackToFront;
    private final ProjectedArea[] areas;
    private final Bounds[] groups;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[] point = new float[2];
    private final float[] triangles;
    private final int[] triangleColors;
    private final Shader ambience;
    private Shader seatAmbience;
    private float appliedZoom = -1, appliedFront, appliedX, appliedY;
    private boolean seatProjection, lookDirty;

    CinemaScene(CinemaState state) {
        this.state = state;
        Auditorium room = state.room;
        camera = new PerspectiveCamera(room.width / 2, room.height / 2);
        CinemaModels.Face[] roomModel = CinemaModels.auditorium(room);
        venue = new ProjectedMesh(roomModel, null);
        interior = new ProjectedMesh(CinemaModels.interior(room), null);
        seatFloor = new ProjectedMesh(CinemaModels.seatFloor(room), null);
        seatStage = new ProjectedMesh(Arrays.stream(roomModel).filter(face -> face.layer >= CinemaModels.SCREEN_WALL)
                .toArray(CinemaModels.Face[]::new), null);
        seats = new ProjectedMesh[room.seats.size()];
        Auditorium.Type[] types = Auditorium.Type.values();
        CinemaModels.Face[][] models = new CinemaModels.Face[types.length][];
        int vertexCapacity = 0;
        for (Auditorium.Type type : types) {
            CinemaModels.Face[] model = CinemaModels.seat(type);
            models[type.ordinal()] = model;
            int vertices = 0;
            for (CinemaModels.Face face : model) {
                vertices += (face.vertices.length / 3 - 1) * 3;
            }
            vertexCapacity = Math.max(vertexCapacity, vertices);
        }
        triangles = new float[vertexCapacity * 2];
        triangleColors = new int[vertexCapacity];
        for (Auditorium.Seat seat : room.seats) {
            seats[seat.index] = new ProjectedMesh(models[seat.type.ordinal()], seat);
        }
        seatsBackToFront = seats.clone();
        areas = new ProjectedArea[room.areas.size()];
        groups = new Bounds[areas.length];
        for (Auditorium.Area area : room.areas) {
            areas[area.index] = new ProjectedArea(area);
            groups[area.index] = new Bounds();
        }
        ambience = new RadialGradient(room.width / 2, room.height * 0.46f, room.width * 0.72f,
                0xFF292236, 0x000B1019, Shader.TileMode.CLAMP);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setStrokeCap(Paint.Cap.ROUND);
        setMap(1, 0, room.width / 2, room.height / 2);
    }

    void fit(MapViewport viewport) {
        viewport.setFitBounds(venue.left - 8, venue.top - 8, venue.right + 8, venue.bottom + 8);
    }

    void map(float ratio, float front, float x, float y, MapViewport viewport) {
        setMap(ratio, front, x, y);
        if (front == 1 && state.area != null) {
            Bounds group = seatGroupBounds(state.area);
            float horizontal = (group.right - group.left) * 0.16f;
            float vertical = (group.bottom - group.top) * 0.30f;
            viewport.setContentBounds(group.left - horizontal, group.top - vertical,
                    group.right + horizontal, group.bottom + vertical);
        } else {
            viewport.setContentBounds(venue.left, venue.top, venue.right, venue.bottom);
        }
    }

    private void setMap(float zoom, float front, float x, float y) {
        boolean ready = appliedZoom >= 0 && !seatProjection;
        appliedZoom = zoom;
        if (ready && appliedFront == front && appliedX == x && appliedY == y) {
            return;
        }
        seatProjection = false;
        appliedFront = front;
        appliedX = x;
        appliedY = y;
        camera.setMapView(front, x, y);
        for (Bounds group : groups) {
            group.clear();
        }
        projectRoom();
        for (ProjectedMesh chair : seats) {
            Bounds group = groups[chair.seat.area.index];
            group.include(chair.left, chair.top);
            group.include(chair.right, chair.bottom);
        }
        for (ProjectedArea area : areas) {
            area.project(camera);
        }
    }

    void fromSeat(Auditorium.Seat seat, int width, int height) {
        seatProjection = true;
        camera.setSeatView(seat.centerX(), seat.y + 10, CinemaModels.floorHeight(seat.row) + 37, width, height);
        seatAmbience = new RadialGradient(width / 2f, height * 0.41f, Math.max(width, height) * 0.62f,
                0xFF29324D, 0xFF0B1019, Shader.TileMode.CLAMP);
        lookDirty = true;
    }

    void moveLook(float horizontal, float vertical) {
        state.lookYaw = (float) Math.IEEEremainder(state.lookYaw + horizontal, 2 * Math.PI);
        state.lookPitch = camera.clampLookPitch(state.lookPitch + vertical);
        lookDirty = true;
    }

    void resetLook() {
        state.lookYaw = 0;
        state.lookPitch = 0;
        lookDirty = true;
    }

    private void projectRoom() {
        if (!seatProjection) {
            venue.project(camera);
        }
        for (ProjectedMesh chair : seats) {
            Auditorium.Seat seat = chair.seat;
            if (seatProjection && (seat == state.viewer || !camera.couldSeeChair(seat.centerX(), seat.centerY(),
                    CinemaModels.floorHeight(seat.row) + 16, chair.radius))) {
                chair.clear();
                chair.visibleCount = 0;
                chair.depth = Float.NEGATIVE_INFINITY;
            } else {
                chair.project(camera);
            }
        }
        Arrays.sort(seatsBackToFront, ProjectedMesh.BACK_TO_FRONT);
    }

    static float seatAnchorHeight(Auditorium.Seat seat) {
        return CinemaModels.floorHeight(seat.row) + (seat.type == Auditorium.Type.STANDARD ? 11 : 13);
    }

    void project(float x, float y, float z, float[] screen) {
        camera.project(x, y, z, screen, 0);
    }

    void unprojectAnchor(float x, float y, float[] world) {
        camera.unproject(x, y, 0, world);
        camera.unproject(x, y, 1, point);
        float slopeX = point[0] - world[0];
        float slopeY = point[1] - world[1];
        for (int i = seatsBackToFront.length - 1; i >= 0; i--) {
            ProjectedMesh chair = seatsBackToFront[i];
            ProjectedFace face = chair.faceAt(x, y);
            if (face != null) {
                Auditorium.Seat seat = chair.seat;
                world[2] = face.rayHeight(world[0] - seat.x, world[1] - seat.y,
                        CinemaModels.floorHeight(seat.row), slopeX, slopeY);
                camera.unproject(x, y, world[2], world);
                return;
            }
        }
        ProjectedFace floor = venue.faceAt(x, y);
        world[2] = floor == null ? 0 : floor.rayHeight(world[0], world[1], 0, slopeX, slopeY);
        camera.unproject(x, y, world[2], world);
    }

    ProjectedMesh chair(Auditorium.Seat seat) {
        return seats[seat.index];
    }

    Bounds areaBounds(Auditorium.Area area) {
        return areas[area.index];
    }

    Bounds seatGroupBounds(Auditorium.Area area) {
        return groups[area.index];
    }

    Auditorium.Area hitArea(float x, float y) {
        for (ProjectedArea area : areas) {
            if (area.intersects(x, y, x, y) && inside(area.xy, area.xy.length, x, y)) {
                return area.area;
            }
        }
        return null;
    }

    Auditorium.Seat hit(float x, float y) {
        for (int index = seatsBackToFront.length - 1; index >= 0; index--) {
            ProjectedMesh mesh = seatsBackToFront[index];
            if (state.area != null && mesh.seat.area != state.area) {
                continue;
            }
            if (mesh.faceAt(x, y) != null || mesh.containsChairCenter(x, y)) {
                return mesh.seat;
            }
        }
        return null;
    }

    void draw(Canvas canvas, float left, float top, float right, float bottom,
              float pixelsPerUnit, Auditorium.Seat focused, int keyboardFocus) {
        Auditorium room = state.room;
        paint.setColor(Palette.TEXT);
        paint.setShader(ambience);
        canvas.drawRect(left, top, right, bottom, paint);
        paint.setShader(null);
        drawMesh(canvas, venue, 0, 1, left, top, right, bottom);
        if (state.area != null) {
            drawChairs(canvas, left, top, right, bottom, pixelsPerUnit, focused, keyboardFocus, false);
        }
        drawChairs(canvas, left, top, right, bottom, pixelsPerUnit, focused, keyboardFocus, true);
        if (state.area == null) {
            drawSign(canvas, "MÀN CHIẾU", room.width / 2,
                    CinemaModels.SCREEN_CENTER_Y, CinemaModels.SCREEN_CENTER_Z, 16, 0xFFD8E9FF);
            drawAreas(canvas, pixelsPerUnit, keyboardFocus);
        } else if (appliedZoom < 3.5f) {
            for (int row = 0; row < room.rowY.length; row++) {
                float y = room.rowY[row] + 13;
                float z = CinemaModels.floorHeight(row) + 1;
                drawSign(canvas, room.rowLabels[row], 31, y, z, 12, 0xFFE7CDBF);
                drawSign(canvas, room.rowLabels[row], room.width - 31, y, z, 12, 0xFFE7CDBF);
            }
        }
    }

    private void drawChairs(Canvas canvas, float left, float top, float right, float bottom, float pixelsPerUnit,
                            Auditorium.Seat focused, int keyboardFocus, boolean activeLayer) {
        for (ProjectedMesh mesh : seatsBackToFront) {
            Auditorium.Seat seat = mesh.seat;
            boolean active = state.area == null || seat.area == state.area;
            if (active != activeLayer || !mesh.intersects(left, top, right, bottom)) {
                continue;
            }
            boolean selected = state.isSelected(seat);
            boolean dimmed = !state.matches(seat) || !active;
            float light = dimmed ? 0.32f : 1;
            int material = Palette.seatColor(seat.status, selected);
            if (seat.status == Auditorium.Status.AVAILABLE && !selected) {
                if (seat.type == Auditorium.Type.VIP) {
                    material = 0xFF729FB8;
                } else if (seat.type == Auditorium.Type.COUPLE) {
                    material = 0xFF7BA8AE;
                }
            }
            drawChair(canvas, mesh, material, light, left, top, right, bottom);
            drawSeatLabel(canvas, mesh, selected, pixelsPerUnit, light);
            if ((focused == seat && dimmed) || keyboardFocus == seat.index) {
                drawFocus(canvas, mesh, pixelsPerUnit);
            }
        }
    }

    private void drawAreas(Canvas canvas, float pixelsPerUnit, int keyboardFocus) {
        paint.setStyle(Paint.Style.STROKE);
        for (ProjectedArea area : areas) {
            outline(area.xy, area.xy.length);
            paint.setColor(Palette.areaColor(area.area.type));
            paint.setStrokeWidth((keyboardFocus == seats.length + area.area.index ? 3f : 1.8f) / pixelsPerUnit);
            canvas.drawPath(path, paint);
        }
        paint.setStyle(Paint.Style.FILL);

        int blocks = Auditorium.BLOCKS.length;
        float labelSize = Math.min(28f, 11f / pixelsPerUnit);
        for (int index = blocks / 2; index < areas.length; index += blocks) {
            ProjectedArea area = areas[index];
            float[] corners = area.xy;
            drawBadge(canvas, area.area.type.label, (corners[0] + corners[2]) / 2,
                    (corners[1] + corners[3]) / 2, labelSize, Palette.areaColor(area.area.type));
        }
    }

    void drawSeatView(Canvas canvas, Auditorium.Seat viewer, int width, int height) {
        if (lookDirty) {
            camera.look(state.lookYaw, state.lookPitch);
            projectRoom();
            interior.project(camera);
            seatFloor.project(camera);
            seatStage.project(camera);
            lookDirty = false;
        }
        paint.setColor(Palette.TEXT);
        paint.setShader(seatAmbience);
        canvas.drawRect(0, 0, width, height, paint);
        paint.setShader(null);
        drawMesh(canvas, interior, 0, 1, 0, 0, width, height);
        paint.setAntiAlias(false);
        drawMesh(canvas, seatFloor, 0, 1, 0, 0, width, height);
        paint.setAntiAlias(true);
        drawMesh(canvas, seatStage, 0, 0.88f, 0, 0, width, height);
        for (ProjectedMesh mesh : seatsBackToFront) {
            if (mesh.seat != viewer && mesh.intersects(0, 0, width, height)) {
                int color = mesh.seat.type == Auditorium.Type.STANDARD ? 0xFF465F79 : 0xFF614657;
                drawChair(canvas, mesh, color, 0.88f, 0, 0, width, height);
            }
        }
        drawSign(canvas, "MÀN CHIẾU", state.room.width / 2,
                CinemaModels.SCREEN_CENTER_Y, CinemaModels.SCREEN_CENTER_Z,
                Math.min(width, height) * 0.026f, 0xFFD8E9FF);
    }

    private void drawSign(Canvas canvas, String text, float x, float y, float z, float size, int color) {
        if (Float.isFinite(camera.project(x, y, z, point, 0))) {
            drawBadge(canvas, text, point[0], point[1], size, color);
        }
    }

    private void drawBadge(Canvas canvas, String text, float x, float y, float size, int color) {
        paint.setColor(Palette.BACKGROUND);
        paint.setTextSize(size);
        float halfWidth = paint.measureText(text) / 2 + size * 0.4f;
        canvas.drawRoundRect(x - halfWidth, y - size * 0.77f, x + halfWidth, y + size * 0.6f,
                size * 0.32f, size * 0.32f, paint);
        paint.setColor(color);
        canvas.drawText(text, x, y + size * 0.27f, paint);
    }

    private void drawMesh(Canvas canvas, ProjectedMesh mesh, int cover, float light,
                          float left, float top, float right, float bottom) {
        for (int index = 0; index < mesh.visibleCount; index++) {
            ProjectedFace face = mesh.visible[index];
            if (face.source.layer >= CinemaModels.SCREEN_WALL && state.area != null && state.viewer == null) {
                continue;
            }
            if (!face.intersects(left, top, right, bottom)) {
                continue;
            }
            int material = face.source.material == CinemaModels.UPHOLSTERY ? cover : face.source.material;
            paint.setColor(shade(material, face.source.light * light));
            outline(face.xy, face.coordinates);
            canvas.drawPath(path, paint);
        }
    }

    private void drawChair(Canvas canvas, ProjectedMesh chair, int cover, float light,
                           float left, float top, float right, float bottom) {
        int vertexCount = 0;
        for (int i = 0; i < chair.visibleCount; i++) {
            ProjectedFace face = chair.visible[i];
            if (!face.intersects(left, top, right, bottom)) {
                continue;
            }
            int color = face.source.material == CinemaModels.UPHOLSTERY ? cover : face.source.material;
            float brightness = face.source.light * light;
            int firstColor = face.color(0, color, brightness);
            int previousColor = face.color(1, color, brightness);
            for (int p = 4; p < face.coordinates; p += 2) {
                int nextColor = face.color(p / 2, color, brightness);
                addVertex(vertexCount++, face.xy, 0, firstColor);
                addVertex(vertexCount++, face.xy, p - 2, previousColor);
                addVertex(vertexCount++, face.xy, p, nextColor);
                previousColor = nextColor;
            }
        }
        if (vertexCount > 0) {
            paint.setColor(0xFFFFFFFF);
            canvas.drawVertices(Canvas.VertexMode.TRIANGLES, vertexCount * 2, triangles, 0,
                    null, 0, triangleColors, 0, null, 0, 0, paint);
        }
    }

    private void addVertex(int vertex, float[] xy, int source, int color) {
        triangles[vertex * 2] = xy[source];
        triangles[vertex * 2 + 1] = xy[source + 1];
        triangleColors[vertex] = color;
    }

    private void outline(float[] xy, int count) {
        path.rewind();
        path.moveTo(xy[0], xy[1]);
        for (int vertex = 2; vertex < count; vertex += 2) {
            path.lineTo(xy[vertex], xy[vertex + 1]);
        }
        path.close();
    }

    private void drawSeatLabel(Canvas canvas, ProjectedMesh mesh, boolean selected, float pixelsPerUnit,
                               float light) {
        Auditorium.Seat seat = mesh.seat;
        if (light < 1) {
            return;
        }
        float size = Math.min(4f, 8f / pixelsPerUnit);
        paint.setColor(0xFF0C121E);
        paint.setStrokeWidth(size * 0.5f);
        if (seat.type.capacity == 1) {
            drawSeatMark(canvas, seat, selected, mesh.marker[0], mesh.marker[1], size, pixelsPerUnit);
            return;
        }
        // Raise the marks slightly so the row in front does not cover the wider seat's cushions.
        float height = seatAnchorHeight(seat) + 5;
        float cushionWidth = seat.width / seat.type.capacity;
        for (int index = 0; index < seat.type.capacity; index++) {
            float x = seat.x + (index + 0.5f) * cushionWidth;
            camera.project(x, seat.y + 11, height, point, 0);
            drawSeatMark(canvas, seat, selected, point[0], point[1], size, pixelsPerUnit);
        }
    }

    private void drawSeatMark(Canvas canvas, Auditorium.Seat seat, boolean selected, float x, float y,
                              float size, float pixelsPerUnit) {
        if (selected) {
            canvas.drawLine(x - size, y, x - size * 0.28f, y + size * 0.65f, paint);
            canvas.drawLine(x - size * 0.28f, y + size * 0.65f, x + size, y - size * 0.75f, paint);
        } else if (seat.status == Auditorium.Status.BOOKED) {
            canvas.drawLine(x - size * 0.65f, y, x + size * 0.65f, y, paint);
        } else if (seat.status == Auditorium.Status.LOCKED) {
            canvas.drawLine(x - size * 0.62f, y - size * 0.55f, x + size * 0.62f, y + size * 0.55f, paint);
            canvas.drawLine(x - size * 0.62f, y + size * 0.55f, x + size * 0.62f, y - size * 0.55f, paint);
        } else if (pixelsPerUnit > 1.05f) {
            paint.setTextSize(Math.min(8, 16f / pixelsPerUnit));
            canvas.drawText(seat.id, x, y + paint.getTextSize() * 0.34f, paint);
        }
    }

    private void drawFocus(Canvas canvas, ProjectedMesh mesh, float pixelsPerUnit) {
        float inset = Math.min(3, 2f / pixelsPerUnit);
        paint.setColor(0xFFFFD99E);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(inset);
        canvas.drawRoundRect(mesh.left - inset, mesh.top - inset, mesh.right + inset,
                mesh.bottom + inset, 5, 5, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static int shade(int color, float light) {
        int red = Math.min(255, Math.round(((color >> 16) & 255) * light));
        int green = Math.min(255, Math.round(((color >> 8) & 255) * light));
        int blue = Math.min(255, Math.round((color & 255) * light));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    static class Bounds {
        float left, top, right, bottom;

        void clear() {
            left = Float.POSITIVE_INFINITY;
            top = Float.POSITIVE_INFINITY;
            right = Float.NEGATIVE_INFINITY;
            bottom = Float.NEGATIVE_INFINITY;
        }

        void include(float x, float y) {
            left = Math.min(left, x);
            top = Math.min(top, y);
            right = Math.max(right, x);
            bottom = Math.max(bottom, y);
        }

        boolean intersects(float left, float top, float right, float bottom) {
            return this.right > left && this.bottom > top && this.left < right && this.top < bottom;
        }
    }

    private static final class ProjectedArea extends Bounds {
        final Auditorium.Area area;
        final float[] xy = new float[8];

        ProjectedArea(Auditorium.Area area) {
            this.area = area;
        }

        void project(PerspectiveCamera camera) {
            float front = CinemaModels.floorHeight(area.firstRow) + 15;
            float back = CinemaModels.floorHeight(area.lastRow) + 15;
            camera.project(area.left, area.top, front, xy, 0);
            camera.project(area.right, area.top, front, xy, 2);
            camera.project(area.right, area.bottom, back, xy, 4);
            camera.project(area.left, area.bottom, back, xy, 6);
            clear();
            for (int i = 0; i < xy.length; i += 2) {
                include(xy[i], xy[i + 1]);
            }
        }
    }

    private static boolean inside(float[] xy, int count, float x, float y) {
        for (int i = 0, previous = count - 2; i < count; previous = i, i += 2) {
            float side = (xy[i] - xy[previous]) * (y - xy[previous + 1])
                    - (xy[i + 1] - xy[previous + 1]) * (x - xy[previous]);
            if (side < -0.01f) {
                return false;
            }
        }
        return true;
    }

    static final class ProjectedMesh extends Bounds {
        private static final Comparator<ProjectedMesh> BACK_TO_FRONT = Comparator.comparingDouble(mesh -> mesh.depth);
        private final ProjectedFace[] faces;
        private final ProjectedFace[] visible;
        private final Auditorium.Seat seat;
        final float[] marker = new float[2];
        final float radius;
        private float depth;
        private int visibleCount;

        ProjectedMesh(CinemaModels.Face[] model, Auditorium.Seat seat) {
            this.seat = seat;
            radius = seat == null ? 0 : (float) Math.hypot(seat.width / 2, 24);
            faces = new ProjectedFace[model.length];
            visible = new ProjectedFace[model.length];
            for (int i = 0; i < model.length; i++) {
                faces[i] = new ProjectedFace(model[i]);
            }
        }

        void project(PerspectiveCamera camera) {
            clear();
            visibleCount = 0;
            float x = seat == null ? 0 : seat.x;
            float y = seat == null ? 0 : seat.y;
            float z = seat == null ? 0 : CinemaModels.floorHeight(seat.row);
            for (ProjectedFace face : faces) {
                if (face.project(camera, x, y, z)) {
                    include(face.left, face.top);
                    include(face.right, face.bottom);
                    visible[visibleCount++] = face;
                }
            }
            if (seat != null) {
                depth = camera.project(seat.centerX(), seat.y + 9, seatAnchorHeight(seat), marker, 0);
            }
            Arrays.sort(visible, 0, visibleCount, ProjectedFace.BACK_TO_FRONT);
        }

        ProjectedFace faceAt(float x, float y) {
            if (x < left || x > right || y < top || y > bottom) {
                return null;
            }
            for (int i = visibleCount - 1; i >= 0; i--) {
                if (visible[i].contains(x, y)) {
                    return visible[i];
                }
            }
            return null;
        }

        boolean containsChairCenter(float x, float y) {
            // Include the usable space between the cushion and backrest, inside the armrests.
            float insetX = (right - left) * 0.22f;
            float insetY = (bottom - top) * 0.18f;
            return x > left + insetX && x < right - insetX && y > top + insetY && y < bottom - insetY;
        }
    }

    private static final class ProjectedFace extends Bounds {
        // shortcut: layered painter order is tuned for the room camera path; use a depth buffer for free orbit.
        private static final Comparator<ProjectedFace> BACK_TO_FRONT = Comparator
                .comparingInt((ProjectedFace face) -> face.source.layer)
                .thenComparingDouble(face -> face.depth);
        final CinemaModels.Face source;
        final float[] xy;
        private final float[] tones;
        private final float nx, ny, nz;
        private float depth;
        private int coordinates;

        ProjectedFace(CinemaModels.Face source) {
            this.source = source;
            xy = new float[(source.vertices.length / 3 + 1) * 2];
            tones = source.vertexLight == null ? null : new float[xy.length / 2];
            float[] vertex = source.vertices;
            float ax = vertex[3] - vertex[0], ay = vertex[4] - vertex[1], az = vertex[5] - vertex[2];
            float bx = vertex[6] - vertex[0], by = vertex[7] - vertex[1], bz = vertex[8] - vertex[2];
            nx = ay * bz - az * by;
            ny = az * bx - ax * bz;
            nz = ax * by - ay * bx;
        }

        float rayHeight(float x, float y, float floor, float slopeX, float slopeY) {
            float[] vertex = source.vertices;
            return (nx * (vertex[0] - x) + ny * (vertex[1] - y) + nz * (vertex[2] + floor))
                    / (nx * slopeX + ny * slopeY + nz);
        }

        boolean project(PerspectiveCamera camera, float x, float y, float z) {
            clear();
            coordinates = 0;
            float depthSum = 0;
            float[] vertices = source.vertices;
            int last = vertices.length - 3;
            float px = x + vertices[last], py = y + vertices[last + 1], pz = z + vertices[last + 2];
            float previousTone = tones == null ? 1 : source.vertexLight[last / 3];
            float previous = camera.nearDistance(px, py, pz);
            for (int i = 0; i < vertices.length; i += 3) {
                float vx = x + vertices[i], vy = y + vertices[i + 1], vz = z + vertices[i + 2];
                float tone = tones == null ? 1 : source.vertexLight[i / 3];
                float current = camera.nearDistance(vx, vy, vz);
                if ((previous < 0) != (current < 0)) {
                    float t = previous / (previous - current);
                    depthSum += add(camera, px + (vx - px) * t, py + (vy - py) * t, pz + (vz - pz) * t,
                            previousTone + (tone - previousTone) * t);
                }
                if (current >= 0) {
                    depthSum += add(camera, vx, vy, vz, tone);
                }
                previous = current;
                previousTone = tone;
                px = vx;
                py = vy;
                pz = vz;
            }
            if (coordinates < 6 || !Float.isFinite(depthSum)) {
                return false;
            }
            depth = depthSum / (coordinates / 2);
            float area = 0;
            for (int i = 0, lastVertex = coordinates - 2; i < coordinates; lastVertex = i, i += 2) {
                area += (xy[lastVertex] - xy[i]) * (xy[lastVertex + 1] + xy[i + 1]);
            }
            return area > 0.01f;
        }

        private float add(PerspectiveCamera camera, float x, float y, float z, float tone) {
            float depth = camera.project(x, y, z, xy, coordinates);
            include(xy[coordinates], xy[coordinates + 1]);
            if (tones != null) {
                tones[coordinates / 2] = tone;
            }
            coordinates += 2;
            return depth;
        }

        int color(int vertex, int material, float brightness) {
            return shade(material, brightness * (tones == null ? 1 : tones[vertex]));
        }

        boolean contains(float x, float y) {
            if (x < left || x > right || y < top || y > bottom) {
                return false;
            }
            return inside(xy, coordinates, x, y);
        }
    }
}
