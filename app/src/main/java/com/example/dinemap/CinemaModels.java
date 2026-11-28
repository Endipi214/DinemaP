package com.example.dinemap;

import java.util.ArrayList;
import java.util.List;

final class CinemaModels {
    static final int UPHOLSTERY = 0;
    static final float SCREEN_CENTER_Y = 59;
    static final float SCREEN_CENTER_Z = 138;
    static final int SCREEN_WALL = 4;
    static final int SCREEN_SURFACE = 5;
    private static final float SCREEN_TOP = 248;
    private static final float SCREEN_BOTTOM = 28;
    private static final int FRAME = 0xFF27272E;
    private static final int ARM_CAP = 0xFF4D4C59;
    private static final int CUP_RIM = 0xFF948270;
    private static final int CUP_WELL = 0xFF14141A;

    static final class Face {
        final float[] vertices;
        final int material;
        final float light;
        final float[] vertexLight;
        final int layer;

        Face(int layer, int material, float light, float... vertices) {
            this(layer, material, light, null, vertices);
        }

        Face(int layer, int material, float light, float[] vertexLight, float... vertices) {
            this.layer = layer;
            this.vertices = vertices;
            this.material = material;
            this.light = light;
            this.vertexLight = vertexLight;
        }
    }

    private CinemaModels() {}

    static float floorHeight(int row) {
        return 3.5f * (row + 1);
    }

    static Face[] auditorium(Auditorium room) {
        List<Face> faces = new ArrayList<>();
        float w = room.width;
        float h = room.height;
        volume(faces, 0, 10, 35, w - 10, h - 10, -18, 0, 20, 0, 0xFF2E3248, 1);
        volume(faces, 1, 38, 46, w - 38, 112, 0, 3, 11, 0, 0xFF232C43, 1);
        volume(faces, 2, 102, 59, w - 102, 91, 3, 9, 11, 0, 0xFF394761, 1);
        for (int row = 0; row < room.rowY.length; row++) {
            float y = room.rowY[row];
            float next = row + 1 < room.rowY.length ? room.rowY[row + 1] - 7 : h - 18;
            float z = floorHeight(row);
            int carpet = y < room.zoneY[1] ? 0xFF242D44 : y < room.zoneY[2] ? 0xFF33283C : 0xFF342A41;
            volume(faces, 1, 37, y - 7, w - 37, next, 0, z, 0, 0, carpet, 1);
            for (float aisle : room.aisleCenters) {
                volume(faces, 2, aisle - 13, y - 7, aisle + 13, next, z, z + 0.7f,
                        0, 0, 0xFF534151, 1);
                volume(faces, 3, aisle - 11, y - 4, aisle + 11, y - 1, z + 0.7f, z + 1.3f,
                        1, 0, 0xFFFFBE77, 1);
            }
            volume(faces, 1, 23, y - 7, 37, next, 0, z, 0, 0, 0xFF41394C, 1);
            volume(faces, 1, w - 37, y - 7, w - 23, next, 0, z, 0, 0, 0xFF41394C, 1);
            for (int wall : new int[]{15, (int) w - 25}) {
                volume(faces, 2, wall, y - 7, wall + 10, next, 0, z + 15, 0, 0,
                        0xFF6B4C46, 1);
                volume(faces, 3, wall + 1, y + 1, wall + 9, y + 12, z + 15, z + 17, 1, 0,
                        0xFFFFC891, 1);
            }
        }
        volume(faces, 2, 13, 48, 31, 108, 0, 29, 4, 0, 0xFF574458, 1);
        volume(faces, 2, w - 31, 48, w - 13, 108, 0, 29, 4, 0, 0xFF574458, 1);
        volume(faces, 2, 43, h - 24, w - 43, h - 13, 0, floorHeight(room.rowY.length - 1) + 4,
                3, 0, 0xFF423547, 1);
        volume(faces, SCREEN_WALL, 15, 26, w - 15, 38, 0, 270, 9, 0, 0xFF2D3248, 0.81f);
        projectionScreen(faces, w);
        return faces.toArray(new Face[0]);
    }

    private static void projectionScreen(List<Face> faces, float width) {
        int[] glow = {0xFFB0D3F4, 0xFF9BC6F1, 0xFF81B0E5, 0xFF6F99D4, 0xFF5D80BB, 0xFF4F6D9F};
        for (int segment = 0; segment < 14; segment++) {
            float left = segment / 7f - 1;
            float right = (segment + 1) / 7f - 1;
            float x0 = width / 2 + left * width * 0.38f;
            float x1 = width / 2 + right * width * 0.38f;
            float y0 = 65 + 16 * left * left;
            float y1 = 65 + 16 * right * right;
            faces.add(new Face(SCREEN_SURFACE, 0xFF28334D, 1, x0, y0 - 13, SCREEN_TOP + 4,
                    x1, y1 - 13, SCREEN_TOP + 4, x1, y1 - 8, SCREEN_TOP, x0, y0 - 8, SCREEN_TOP));
            for (int band = 0; band < glow.length; band++) {
                float top = (float) band / glow.length;
                float bottom = (float) (band + 1) / glow.length;
                float height = SCREEN_TOP - SCREEN_BOTTOM;
                faces.add(new Face(SCREEN_SURFACE, glow[band], 1.03f - 0.16f * Math.abs(left + right) / 2,
                        x0, y0 - 8 + 9 * top, SCREEN_TOP - height * top,
                        x1, y1 - 8 + 9 * top, SCREEN_TOP - height * top,
                        x1, y1 - 8 + 9 * bottom, SCREEN_TOP - height * bottom,
                        x0, y0 - 8 + 9 * bottom, SCREEN_TOP - height * bottom));
            }
            faces.add(new Face(SCREEN_SURFACE, 0xFFC2DAFF, 0.85f, x0, y0 + 1, SCREEN_BOTTOM,
                    x1, y1 + 1, SCREEN_BOTTOM, x1, y1 + 3, SCREEN_BOTTOM - 3,
                    x0, y0 + 3, SCREEN_BOTTOM - 3));
        }
    }

    static Face[] interior(Auditorium room) {
        List<Face> faces = new ArrayList<>();
        float width = room.width;
        float depth = room.height;
        float ceiling = 268;
        int sideWall = 0xFF4C3C45;
        volume(faces, 0, 4, 35, 14, depth - 7, 0, ceiling, 0, 0, sideWall, 0.95f);
        volume(faces, 0, width - 14, 35, width - 4, depth - 7, 0, ceiling, 0, 0, sideWall, 0.95f);
        volume(faces, 0, 4, depth - 14, width - 4, depth - 7, 0, ceiling, 0, 0, 0xFF433641, 1);
        faces.add(new Face(0, 0xFF262837, 1, 4, 35, ceiling, 4, depth - 7, ceiling,
                width - 4, depth - 7, ceiling, width - 4, 35, ceiling));
        for (int panel = 0; panel < 5; panel++) {
            float y = 48 + panel * (depth - 66) / 5;
            for (int side = 0; side < 2; side++) {
                float x = side == 0 ? 12 : width - 16;
                float lightX = side == 0 ? x + 3 : x - 1;
                volume(faces, 1, x, y, x + 5, y + 7, 0, ceiling,
                        0, 0, 0xFF65515A, 1);
                volume(faces, 2, lightX, y + 2, lightX + 3, y + 5, 90, 107,
                        0.5f, 0, 0xFFFFC989, 1.07f);
            }
        }
        float landing = floorHeight(room.rowY.length - 1);
        for (float x : room.aisleCenters) {
            volume(faces, 1, x - 18, depth - 18, x + 18, depth - 13, landing, landing + 84,
                    1.4f, 0, 0xFF856655, 1);
            volume(faces, 2, x - 15, depth - 19, x + 15, depth - 18, landing, landing + 79,
                    0, 0, 0xFF26222A, 1);
            volume(faces, 3, x - 8, depth - 20, x + 8, depth - 18, landing + 88, landing + 92,
                    0, 0, 0xFF8EBCAF, 1);
        }
        return faces.toArray(new Face[0]);
    }

    static Face[] seatFloor(Auditorium room) {
        List<Face> faces = new ArrayList<>();
        float firstAisle = room.aisleCenters[0], lastAisle = room.aisleCenters[1];
        float[] edges = {14, 37, firstAisle - 13, firstAisle + 13, lastAisle - 13,
                lastAisle + 13, room.width - 37, room.width - 14};
        float start = 35;
        float previousHeight = 0;
        // Each tread owns its entire width and meets the next tread at a single riser.
        for (int row = -1; row < room.rowY.length; row++) {
            float end = row + 1 < room.rowY.length ? room.rowY[row + 1] - 7 : room.height - 14;
            float height = row < 0 ? 0 : floorHeight(row);
            for (int band = 0; band + 1 < edges.length; band++) {
                float left = edges[band], right = edges[band + 1];
                boolean aisle = band == 2 || band == 4;
                int carpet = aisle ? 0xFF46394A : band == 0 || band == 6 ? 0xFF382F40 : 0xFF302A3C;
                faces.add(new Face(0, carpet, 1, left, start, height, right, start, height,
                        right, end, height, left, end, height));
                if (row >= 0) {
                    faces.add(new Face(0, carpet, 0.69f, left, start, previousHeight, right, start, previousHeight,
                            right, start, height, left, start, height));
                    if (aisle) {
                        float z = height + 0.04f;
                        faces.add(new Face(1, 0xFFE8B179, 1, left + 2, start + 3, z, right - 2, start + 3, z,
                                right - 2, start + 5, z, left + 2, start + 5, z));
                    }
                }
            }
            start = end;
            previousHeight = height;
        }
        return faces.toArray(new Face[0]);
    }

    static Face[] seat(Auditorium.Type type) {
        List<Face> faces = new ArrayList<>();
        float width = Auditorium.PITCH * type.capacity - 10;
        boolean lounge = type != Auditorium.Type.STANDARD;
        float arm = lounge ? 6.2f : 4.1f;
        volume(faces, 0, 6, 6, width - 6, 24, 0, 5, 2, 0, FRAME, 0.88f);
        for (int cushion = 0; cushion < type.capacity; cushion++) {
            float left = cushion * width / type.capacity;
            float right = (cushion + 1) * width / type.capacity;
            float padStart = left + (cushion == 0 ? arm - 1 : 1);
            float padEnd = right - (cushion == type.capacity - 1 ? arm - 1 : 1);
            padded(faces, padStart, 1.6f, padEnd, 18.7f, 4.4f, lounge ? 13 : 11, 5.2f, 0, 1.03f);
            padded(faces, left + 1.1f, 14, right - 1.1f, 25, 6, lounge ? 31 : 27, 5.4f, 2.4f, 0.88f);
            if (lounge) {
                padded(faces, left + 4.2f, 12.8f, right - 4.2f, 17.8f, 12.4f, 18.8f, 2.4f, 0.8f, 0.98f);
                padded(faces, left + 3.5f, 14.4f, right - 3.5f, 20, 23.1f, 31.8f, 2.8f, 1.7f, 1.04f);
            }
        }
        arms(faces, 0.1f, arm, lounge);
        arms(faces, width - arm, width - 0.1f, lounge);
        return faces.toArray(new Face[0]);
    }

    private static void arms(List<Face> faces, float left, float right, boolean lounge) {
        float z = lounge ? 17.4f : 14.2f;
        volume(faces, 0, left + 0.45f, 5.7f, right - 0.45f, 23.3f, 1, z - 1.8f,
                1.3f, 0, FRAME, lounge ? 1.05f : 1.20f);
        volume(faces, 0, left, 3.8f, right, 23.4f, z - 2, z, 2, 0, ARM_CAP, 1.09f);
        if (lounge) {
            cupHolder(faces, (left + right) / 2, 8.1f, z + 0.035f);
        }
    }

    private static void cupHolder(List<Face> faces, float x, float y, float z) {
        int sides = 10;
        float[] well = new float[sides * 2];
        for (int i = 0; i < sides; i++) {
            double angle = i * Math.PI * 2 / sides;
            double next = (i + 1) * Math.PI * 2 / sides;
            float ax = (float) Math.cos(angle), ay = (float) Math.sin(angle);
            float bx = (float) Math.cos(next), by = (float) Math.sin(next);
            float rim = 1.77f, inner = 1.31f;
            well[i * 2] = x + ax * inner;
            well[i * 2 + 1] = y + ay * inner;
            faces.add(new Face(0, CUP_RIM, 0.88f + 0.33f * ay,
                    x + ax * rim, y + ay * rim, z,
                    x + bx * rim, y + by * rim, z,
                    x + bx * inner, y + by * inner, z + 0.04f,
                    x + ax * inner, y + ay * inner, z + 0.04f));
        }
        lid(faces, 0, CUP_WELL, 0.82f, well, z + 0.025f);
    }

    private static void padded(List<Face> faces, float x0, float y0, float x1, float y1,
                               float bottom, float top, float radius, float lean, float light) {
        float bevel = Math.min(Math.min(radius * 0.62f, (top - bottom) * 0.32f), (y1 - y0) * 0.36f);
        float[] inset = {bevel * 0.8f, 0, bevel * 0.28f, bevel};
        float[] height = {bottom, bottom + bevel * 0.8f, top - bevel * 0.42f, top};
        float[] normalZ = {-0.63f, -0.06f, 0.42f, 0.94f};
        float[] previous = null;
        for (int level = 0; level < height.length; level++) {
            float edge = inset[level];
            float offset = lean * (height[level] - bottom) / (top - bottom);
            float[] current = roundedRing(x0 + edge, y0 + edge + offset, x1 - edge, y1 - edge + offset,
                    radius - edge);
            if (previous != null) {
                for (int i = 0; i < current.length; i += 2) {
                    int next = (i + 2) % current.length;
                    float[] highlights = {softLight(i, normalZ[level - 1]), softLight(next, normalZ[level - 1]),
                            softLight(next, normalZ[level]), softLight(i, normalZ[level])};
                    faces.add(new Face(0, UPHOLSTERY, light, highlights,
                            previous[i], previous[i + 1], height[level - 1],
                            previous[next], previous[next + 1], height[level - 1],
                            current[next], current[next + 1], height[level],
                            current[i], current[i + 1], height[level]));
                }
            }
            previous = current;
        }
        lid(faces, 0, UPHOLSTERY, light * 1.05f, previous, top);
    }

    private static float softLight(int index, float normalZ) {
        double angle = (index / 6 - 1 + (index % 6) / 4d) * Math.PI / 2;
        float horizontal = (float) Math.sqrt(1 - normalZ * normalZ);
        float diffuse = horizontal * (-(float) Math.cos(angle) * 0.42f - (float) Math.sin(angle) * 0.52f)
                + normalZ * 0.73f;
        float specular = Math.max(0, diffuse);
        return 0.50f + 0.52f * specular + 0.24f * specular * specular * specular;
    }

    private static void volume(List<Face> faces, int layer, float x0, float y0, float x1, float y1,
                               float bottom, float top, float bevel, float lean,
                               int material, float light) {
        float[] lower = ring(x0, y0, x1, y1, bevel);
        float inset = Math.min(bevel * 0.45f, Math.min(x1 - x0, y1 - y0) / 4);
        float[] upper = ring(x0 + inset, y0 + inset + lean, x1 - inset, y1 - inset + lean, bevel - inset);
        connect(faces, layer, material, light, lower, bottom, upper, top);
        lid(faces, layer, material, light * 1.12f, upper, top);
    }

    private static void connect(List<Face> faces, int layer, int material, float light,
                                float[] lower, float bottom, float[] upper, float top) {
        for (int i = 0; i < lower.length; i += 2) {
            int next = (i + 2) % lower.length;
            float dx = lower[next] - lower[i];
            float dy = lower[next + 1] - lower[i + 1];
            float len = (float) Math.hypot(dx, dy);
            float sideLight = 0.71f + (-dx + dy) / len * 0.13f;
            faces.add(new Face(layer, material, light * sideLight,
                    lower[i], lower[i + 1], bottom, lower[next], lower[next + 1], bottom,
                    upper[next], upper[next + 1], top, upper[i], upper[i + 1], top));
        }
    }

    private static void lid(List<Face> faces, int layer, int material, float light, float[] ring, float z) {
        float[] vertices = new float[ring.length / 2 * 3];
        for (int i = 0, j = 0; i < ring.length; i += 2, j += 3) {
            vertices[j] = ring[i];
            vertices[j + 1] = ring[i + 1];
            vertices[j + 2] = z;
        }
        faces.add(new Face(layer, material, light, vertices));
    }

    private static float[] roundedRing(float x0, float y0, float x1, float y1, float radius) {
        float r = Math.min(radius, Math.min(x1 - x0, y1 - y0) / 2 - 0.01f);
        float[] x = {x1 - r, x1 - r, x0 + r, x0 + r};
        float[] y = {y0 + r, y1 - r, y1 - r, y0 + r};
        float[] ring = new float[24];
        for (int corner = 0; corner < 4; corner++) {
            for (int step = 0; step < 3; step++) {
                int position = (corner * 3 + step) * 2;
                double angle = (corner - 1 + step / 2d) * Math.PI / 2;
                ring[position] = x[corner] + (float) Math.cos(angle) * r;
                ring[position + 1] = y[corner] + (float) Math.sin(angle) * r;
            }
        }
        return ring;
    }

    private static float[] ring(float x0, float y0, float x1, float y1, float bevel) {
        float b = Math.min(bevel, Math.min(x1 - x0, y1 - y0) / 2 - 0.01f);
        if (b <= 0) {
            return new float[]{x0, y0, x1, y0, x1, y1, x0, y1};
        }
        return new float[]{x0 + b, y0, x1 - b, y0, x1, y0 + b, x1, y1 - b,
                x1 - b, y1, x0 + b, y1, x0, y1 - b, x0, y0 + b};
    }
}
