package com.lanezero.car.view;

import static org.junit.jupiter.api.Assertions.*;

import com.lanezero.car.CarType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CarGeometryTest {

    @Test
    void everyCarHasBodyCabinAndFourWheels() {
        for (CarType t : CarType.values()) {
            Set<String> names = CarGeometry.build(t).stream().map(CarGeometry.Part::name).collect(Collectors.toSet());
            assertTrue(names.containsAll(Set.of("body", "cabin", "wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr")), t.toString());
        }
    }

    @Test
    void modelsAreLowPoly() {
        for (CarType t : CarType.values()) {
            int tris = CarGeometry.build(t).stream().mapToInt(CarGeometry.Part::triangleCount).sum();
            assertTrue(tris > 100 && tris < 400, t + " has " + tris + " triangles");
        }
    }

    @Test
    void allIndicesAreValidAndFinite() {
        for (CarType t : CarType.values()) {
            for (CarGeometry.Part p : CarGeometry.build(t)) {
                assertEquals(0, p.triangles().length % 3);
                for (int idx : p.triangles()) {
                    assertTrue(idx >= 0 && idx < p.vertexCount(), p.name());
                }
                for (float f : p.vertices()) {
                    assertTrue(Float.isFinite(f));
                }
            }
        }
    }

    @Test
    void everyPartIsAClosedOutwardWoundSolid() {
        for (CarType t : CarType.values()) {
            for (CarGeometry.Part p : CarGeometry.build(t)) {
                assertTrue(CarGeometry.signedVolume(p) > 0, t + "/" + p.name() + " volume " + CarGeometry.signedVolume(p));
            }
        }
    }

    @Test
    void carsSitOnTheGroundAndHaveRealisticSize() {
        for (CarType t : CarType.values()) {
            double minY = 1e9, maxY = -1e9, minZ = 1e9, maxZ = -1e9, minX = 1e9, maxX = -1e9;
            for (CarGeometry.Part p : CarGeometry.build(t)) {
                float[] v = p.vertices();
                for (int i = 0; i < v.length; i += 3) {
                    minX = Math.min(minX, v[i]);
                    maxX = Math.max(maxX, v[i]);
                    minY = Math.min(minY, v[i + 1]);
                    maxY = Math.max(maxY, v[i + 1]);
                    minZ = Math.min(minZ, v[i + 2]);
                    maxZ = Math.max(maxZ, v[i + 2]);
                }
            }
            assertEquals(0, minY, 0.01, t + " wheels touch y=0");
            assertTrue(maxY > 1.0 && maxY < 1.7, t + " height " + maxY);
            assertTrue(maxZ - minZ > 4.0 && maxZ - minZ < 5.2, t + " length " + (maxZ - minZ));
            assertTrue(maxX - minX > 1.7 && maxX - minX < 2.5, t + " width " + (maxX - minX));
        }
    }

    @Test
    void threeModelsLookDifferent() {
        var colours = Set.of(CarGeometry.build(CarType.SPORTS).get(0).rgb(), CarGeometry.build(CarType.MUSCLE).get(0).rgb(),
                CarGeometry.build(CarType.SUPER).get(0).rgb());
        assertEquals(3, colours.size());
        assertNotEquals(CarGeometry.build(CarType.SPORTS).size(), CarGeometry.build(CarType.SUPER).size());
    }

    @Test
    void bundledObjFilesAreUpToDate() throws IOException {
        for (CarType t : CarType.values()) {
            String id = ModelExportTool.modelId(t);
            String expectedObj = ObjExporter.toObj(id, CarGeometry.build(t));
            String expectedMtl = ObjExporter.toMtl(CarGeometry.build(t));
            assertEquals(expectedObj, read("/models/" + id + ".obj"), id + ".obj is stale: run ModelExportTool");
            assertEquals(expectedMtl, read("/models/" + id + ".mtl"), id + ".mtl is stale");
        }
    }

    @Test
    void objFacesReferenceExistingVertices() throws IOException {
        for (CarType t : CarType.values()) {
            List<String> lines = read("/models/" + ModelExportTool.modelId(t) + ".obj").lines().toList();
            long vertices = lines.stream().filter(l -> l.startsWith("v ")).count();
            for (String l : lines) {
                if (l.startsWith("f ")) {
                    for (String idx : l.substring(2).split(" ")) {
                        int i = Integer.parseInt(idx);
                        assertTrue(i >= 1 && i <= vertices);
                    }
                }
            }
        }
    }

    @Test
    void carModelFactoryBuildsJavaFxGroupForEveryCarType() {
        for (CarType t : CarType.values()) {
            javafx.scene.Group group = CarModelFactory.createModel(t);
            assertEquals("car-model-" + ModelExportTool.modelId(t), group.getId());
            assertEquals(CarGeometry.build(t).size(), group.getChildren().size());
        }
    }

    private static String read(String resource) throws IOException {
        try (InputStream in = CarGeometryTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
