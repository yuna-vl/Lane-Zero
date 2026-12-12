package com.lanezero.car.view;

import com.lanezero.car.CarType;

import java.util.ArrayList;
import java.util.List;

/**
 * PERSON 2. Pure-Java (no JavaFX) definition of the three low-poly car models. Keeping the geometry
 * independent of JavaFX lets it be unit-tested, exported to .obj (see {@link ObjExporter}) and turned into
 * JavaFX meshes by {@link CarModelFactory}.
 *
 * <p>Model space: origin at the centre of the car on the ground, +Y up, +Z = driving direction (nose),
 * +X = right side, units = metres. Triangles are counter-clockwise seen from outside, i.e.
 * {@code (b-a) x (c-a)} points outward (the same convention JavaFX's own Box mesh uses).</p>
 */
public final class CarGeometry {

    /** One coloured, closed, convex-ish solid. {@code vertices} = x,y,z triples, {@code triangles} = index triples. */
    public record Part(String name, float[] vertices, int[] triangles, int rgb) {
        public int vertexCount() {
            return vertices.length / 3;
        }

        public int triangleCount() {
            return triangles.length / 3;
        }
    }

    private static final int BLACK_RUBBER = 0x1E1E22;
    private static final int GLASS = 0x22313F;
    private static final int HEADLIGHT = 0xFFF2B3;
    private static final int TAILLIGHT = 0xD50000;

    private CarGeometry() {
    }

    /** Builds all parts of the model for {@code type}. */
    public static List<Part> build(CarType type) {
        return switch (type) {
            case SPORTS -> sports();
            case MUSCLE -> muscle();
            case SUPER -> superCar();
        };
    }

    // ------------------------------------------------------------------ the three cars

    private static List<Part> sports() {
        List<Part> p = new ArrayList<>();
        p.add(loft("body", 0x1E88E5, new double[][]{
                // z, halfWidth, yBottom, yTop
                {-2.20, 0.80, 0.35, 0.72},
                {-1.60, 0.90, 0.30, 0.88},
                {-0.20, 0.92, 0.30, 0.82},
                {1.20, 0.90, 0.30, 0.64},
                {2.20, 0.78, 0.32, 0.46}}));
        p.add(loft("cabin", GLASS, new double[][]{
                {-1.30, 0.68, 0.80, 0.98},
                {-0.70, 0.72, 0.82, 1.26},
                {0.20, 0.72, 0.80, 1.26},
                {0.80, 0.68, 0.66, 0.96}}));
        p.add(box("rear_lip", 0x0D47A1, 0, 0.92, -2.12, 0.78, 0.04, 0.12));
        p.add(box("headlight_l", HEADLIGHT, -0.52, 0.50, 2.18, 0.16, 0.05, 0.04));
        p.add(box("headlight_r", HEADLIGHT, 0.52, 0.50, 2.18, 0.16, 0.05, 0.04));
        p.add(box("taillight", TAILLIGHT, 0, 0.62, -2.21, 0.60, 0.05, 0.03));
        addWheels(p, 0.36, 0.26, 0.86, 1.38);
        return p;
    }

    private static List<Part> muscle() {
        List<Part> p = new ArrayList<>();
        p.add(loft("body", 0xF4511E, new double[][]{
                {-2.40, 0.92, 0.38, 0.95},
                {-1.70, 0.98, 0.34, 1.00},
                {0.10, 1.00, 0.34, 0.92},
                {1.50, 0.98, 0.34, 0.90},
                {2.40, 0.90, 0.36, 0.72}}));
        p.add(loft("cabin", GLASS, new double[][]{
                {-1.40, 0.78, 0.98, 1.10},
                {-0.90, 0.80, 0.98, 1.42},
                {-0.05, 0.80, 0.92, 1.42},
                {0.55, 0.76, 0.88, 1.08}}));
        p.add(box("hood_scoop", 0x212121, 0, 0.98, 1.20, 0.26, 0.07, 0.50));
        p.add(box("stripe_l", 0xFFFFFF, -0.20, 1.005, 0.0, 0.07, 0.008, 2.30));
        p.add(box("stripe_r", 0xFFFFFF, 0.20, 1.005, 0.0, 0.07, 0.008, 2.30));
        p.add(box("headlight_l", HEADLIGHT, -0.62, 0.62, 2.38, 0.18, 0.08, 0.04));
        p.add(box("headlight_r", HEADLIGHT, 0.62, 0.62, 2.38, 0.18, 0.08, 0.04));
        p.add(box("taillight", TAILLIGHT, 0, 0.80, -2.41, 0.70, 0.07, 0.03));
        addWheels(p, 0.42, 0.32, 0.96, 1.50);
        return p;
    }

    private static List<Part> superCar() {
        List<Part> p = new ArrayList<>();
        p.add(loft("body", 0xFDD835, new double[][]{
                {-2.30, 0.86, 0.26, 0.62},
                {-1.50, 0.96, 0.22, 0.78},
                {-0.30, 0.98, 0.22, 0.70},
                {1.00, 0.94, 0.22, 0.50},
                {2.30, 0.80, 0.24, 0.34}}));
        p.add(loft("cabin", GLASS, new double[][]{
                {-0.90, 0.62, 0.68, 0.82},
                {-0.30, 0.66, 0.70, 1.08},
                {0.35, 0.66, 0.62, 1.05},
                {1.05, 0.60, 0.50, 0.66}}));
        p.add(box("wing", 0x111111, 0, 1.08, -2.12, 0.92, 0.03, 0.20));
        p.add(box("wing_strut_l", 0x111111, -0.45, 0.88, -2.08, 0.04, 0.20, 0.06));
        p.add(box("wing_strut_r", 0x111111, 0.45, 0.88, -2.08, 0.04, 0.20, 0.06));
        p.add(box("front_splitter", 0x111111, 0, 0.27, 2.30, 0.84, 0.03, 0.14));
        p.add(box("headlight_l", HEADLIGHT, -0.50, 0.38, 2.28, 0.20, 0.03, 0.04));
        p.add(box("headlight_r", HEADLIGHT, 0.50, 0.38, 2.28, 0.20, 0.03, 0.04));
        p.add(box("taillight", TAILLIGHT, 0, 0.55, -2.31, 0.66, 0.04, 0.03));
        addWheels(p, 0.35, 0.30, 0.90, 1.42);
        return p;
    }

    // ------------------------------------------------------------------ building blocks

    private static void addWheels(List<Part> parts, double radius, double width, double x, double z) {
        parts.add(wheel("wheel_fl", -x, radius, z, radius, width));
        parts.add(wheel("wheel_fr", x, radius, z, radius, width));
        parts.add(wheel("wheel_rl", -x, radius, -z, radius, width));
        parts.add(wheel("wheel_rr", x, radius, -z, radius, width));
    }

    /** Axis-aligned box centred at (cx,cy,cz) with half-extents (hx,hy,hz). */
    static Part box(String name, int rgb, double cx, double cy, double cz, double hx, double hy, double hz) {
        return loft(name, rgb, new double[][]{
                {cz - hz, hx, cy - hy, cy + hy},
                {cz + hz, hx, cy - hy, cy + hy}}, cx);
    }

    static Part loft(String name, int rgb, double[][] sections) {
        return loft(name, rgb, sections, 0.0);
    }

    /**
     * Lofts rectangular cross-sections {z, halfWidth, yBottom, yTop} (ordered along Z) into a closed
     * solid, shifted by {@code cx} along X.
     */
    static Part loft(String name, int rgb, double[][] sections, double cx) {
        int n = sections.length;
        float[] v = new float[n * 4 * 3];
        for (int i = 0; i < n; i++) {
            double z = sections[i][0];
            double hw = sections[i][1];
            double yb = sections[i][2];
            double yt = sections[i][3];
            put(v, i * 4, cx - hw, yb, z);
            put(v, i * 4 + 1, cx + hw, yb, z);
            put(v, i * 4 + 2, cx + hw, yt, z);
            put(v, i * 4 + 3, cx - hw, yt, z);
        }
        List<int[]> tris = new ArrayList<>();
        for (int i = 0; i < n - 1; i++) {
            for (int k = 0; k < 4; k++) {
                int a = i * 4 + k;
                int b = i * 4 + (k + 1) % 4;
                int c = (i + 1) * 4 + (k + 1) % 4;
                int d = (i + 1) * 4 + k;
                tris.add(new int[]{a, b, c});
                tris.add(new int[]{a, c, d});
            }
        }
        tris.add(new int[]{0, 1, 2});
        tris.add(new int[]{0, 2, 3});
        int e = (n - 1) * 4;
        tris.add(new int[]{e, e + 1, e + 2});
        tris.add(new int[]{e, e + 2, e + 3});
        return finish(name, rgb, v, tris);
    }

    /** Eight-sided wheel with its axis along X, centred at (cx, cy, cz). */
    static Part wheel(String name, double cx, double cy, double cz, double radius, double width) {
        final int sides = 8;
        // circumscribed radius so the flat face of the octagon (not a corner) rests exactly on y = cy - radius
        double rc = radius / Math.cos(Math.PI / sides);
        float[] v = new float[(sides * 2 + 2) * 3];
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides + Math.PI / sides;
            double y = cy + Math.sin(a) * rc;
            double z = cz + Math.cos(a) * rc;
            put(v, i, cx - width / 2, y, z);
            put(v, sides + i, cx + width / 2, y, z);
        }
        put(v, sides * 2, cx - width / 2, cy, cz);      // hub centre, left cap
        put(v, sides * 2 + 1, cx + width / 2, cy, cz);  // hub centre, right cap
        List<int[]> tris = new ArrayList<>();
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            tris.add(new int[]{i, j, sides + j});
            tris.add(new int[]{i, sides + j, sides + i});
            tris.add(new int[]{sides * 2, j, i});
            tris.add(new int[]{sides * 2 + 1, sides + i, sides + j});
        }
        return finish(name, BLACK_RUBBER, v, tris);
    }

    private static void put(float[] v, int index, double x, double y, double z) {
        v[index * 3] = (float) x;
        v[index * 3 + 1] = (float) y;
        v[index * 3 + 2] = (float) z;
    }

    private static Part finish(String name, int rgb, float[] vertices, List<int[]> tris) {
        int[] flat = new int[tris.size() * 3];
        for (int i = 0; i < tris.size(); i++) {
            System.arraycopy(tris.get(i), 0, flat, i * 3, 3);
        }
        orientOutward(vertices, flat);
        return new Part(name, vertices, flat, rgb);
    }

    /**
     * Re-orders every triangle whose normal points toward the part's centre so that all normals point
     * outward. Valid for convex solids (all parts here are convex). Used again by CarModelFactory after the
     * Y axis is flipped for JavaFX.
     */
    static void orientOutward(float[] v, int[] tri) {
        int n = v.length / 3;
        double cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < n; i++) {
            cx += v[i * 3];
            cy += v[i * 3 + 1];
            cz += v[i * 3 + 2];
        }
        cx /= n;
        cy /= n;
        cz /= n;
        for (int t = 0; t < tri.length; t += 3) {
            int a = tri[t] * 3, b = tri[t + 1] * 3, c = tri[t + 2] * 3;
            double ux = v[b] - v[a], uy = v[b + 1] - v[a + 1], uz = v[b + 2] - v[a + 2];
            double wx = v[c] - v[a], wy = v[c + 1] - v[a + 1], wz = v[c + 2] - v[a + 2];
            double nx = uy * wz - uz * wy;
            double ny = uz * wx - ux * wz;
            double nz = ux * wy - uy * wx;
            double mx = (v[a] + v[b] + v[c]) / 3 - cx;
            double my = (v[a + 1] + v[b + 1] + v[c + 1]) / 3 - cy;
            double mz = (v[a + 2] + v[b + 2] + v[c + 2]) / 3 - cz;
            if (nx * mx + ny * my + nz * mz < 0) {
                int tmp = tri[t + 1];
                tri[t + 1] = tri[t + 2];
                tri[t + 2] = tmp;
            }
        }
    }

    /** Signed volume of a closed mesh; positive when triangles are wound outward. Used by tests. */
    public static double signedVolume(Part part) {
        double vol = 0;
        float[] v = part.vertices();
        int[] t = part.triangles();
        for (int i = 0; i < t.length; i += 3) {
            int a = t[i] * 3, b = t[i + 1] * 3, c = t[i + 2] * 3;
            vol += v[a] * (v[b + 1] * v[c + 2] - v[b + 2] * v[c + 1])
                    - v[a + 1] * (v[b] * v[c + 2] - v[b + 2] * v[c])
                    + v[a + 2] * (v[b] * v[c + 1] - v[b + 1] * v[c]);
        }
        return vol / 6.0;
    }
}
