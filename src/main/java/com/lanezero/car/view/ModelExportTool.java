package com.lanezero.car.view;

import com.lanezero.car.CarType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * PERSON 2. Developer tool that regenerates src/main/resources/models/*.obj and *.mtl:
 * {@code java -cp target/classes com.lanezero.car.view.ModelExportTool src/main/resources/models}
 */
public final class ModelExportTool {

    private ModelExportTool() {
    }

    /** model_id (as stored in Car.model_id) for each car class. */
    public static String modelId(CarType type) {
        return switch (type) {
            case SPORTS -> "sports_car";
            case MUSCLE -> "muscle_car";
            case SUPER -> "super_car";
        };
    }

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "src/main/resources/models");
        Files.createDirectories(dir);
        for (CarType type : CarType.values()) {
            var parts = CarGeometry.build(type);
            String id = modelId(type);
            Files.writeString(dir.resolve(id + ".obj"), ObjExporter.toObj(id, parts), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve(id + ".mtl"), ObjExporter.toMtl(parts), StandardCharsets.UTF_8);
            System.out.println("Wrote " + id + ".obj/.mtl");
        }
    }
}
