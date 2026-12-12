package com.lanezero.ai;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Temporary AI data models and waypoint file loader used until team formats are finalized.
 */
public final class AIModels {

    private AIModels() {
    }

    // TEMP: replace later
    /**
     * 2D track target coordinate in world units.
     */
    public record Waypoint(double x, double y) {
    }

    // TEMP: replace later
    /**
     * Steering, throttle, brake, and nitro output produced by AIController.
     */
    public record AICommand(double throttle, double brake, double steer, boolean nitro) {
    }

    // TEMP: replace later
    /**
     * Current 2D position, heading angle (radians), and forward/reverse speed of a car.
     */
    public record AICarState(double x, double y, double heading, double speed) {
    }

    /**
     * Reads waypoints from a text file where each non-empty line is formatted as "x,y".
     */
    public static List<Waypoint> loadWaypoints(Path filePath) throws IOException {
        List<String> lines = Files.readAllLines(filePath);
        List<Waypoint> waypoints = new ArrayList<>();

        for (int lineNumber = 0; lineNumber < lines.size(); lineNumber++) {
            String trimmed = lines.get(lineNumber).trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            String[] parts = trimmed.split(",");
            if (parts.length != 2) {
                throw new IllegalArgumentException(
                        "Invalid waypoint on line " + (lineNumber + 1) + ": expected 'x,y' but got '" + trimmed + "'");
            }
            double x = Double.parseDouble(parts[0].trim());
            double y = Double.parseDouble(parts[1].trim());
            waypoints.add(new Waypoint(x, y));
        }
        return waypoints;
    }
}
