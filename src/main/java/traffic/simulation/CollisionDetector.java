package traffic.simulation;

import traffic.vehicles.Vehicle;
import java.util.List;
import java.util.ArrayList;

public class CollisionDetector {
    private static final double MIN_INTERSECTION = 4.0; // Minimum overlap in pixels to count as collision

    public static class Collision {
        public Vehicle vehicle1;
        public Vehicle vehicle2;
        public double x;
        public double y;

        public Collision(Vehicle v1, Vehicle v2, double x, double y) {
            this.vehicle1 = v1;
            this.vehicle2 = v2;
            this.x = x;
            this.y = y;
        }
    }

    /**
     * Proximity information for collision avoidance.
     * Contains the vehicle that should slow down and the one it should avoid.
     */
    public static class ProximityWarning {
        public Vehicle vehicleToSlowDown;  // Vehicle that should reduce speed
        public Vehicle vehicleToAvoid;      // Vehicle being avoided
        public double distance;

        public ProximityWarning(Vehicle toSlowDown, Vehicle toAvoid, double distance) {
            this.vehicleToSlowDown = toSlowDown;
            this.vehicleToAvoid = toAvoid;
            this.distance = distance;
        }
    }

    /**
     * STRICT collision detection - checks ALL vehicle pairs for bounding box overlaps.
     * No skipping based on lane or right-of-way - if boxes overlap, it's a collision.
     */
    public static Collision detectCollision(List<Vehicle> vehicles) {

        for (int i = 0; i < vehicles.size(); i++) {
            for (int j = i + 1; j < vehicles.size(); j++) {

                Vehicle v1 = vehicles.get(i);
                Vehicle v2 = vehicles.get(j);

                // Skip vehicles from same traffic light - they're traveling parallel/following
                // Their spacing is handled by spawning and car-following behavior
                if (v1.getTrafficLightNumber() == v2.getTrafficLightNumber()) {
                    continue;
                }

                // Skip opposite-direction vehicles in LANE_2 and LANE_3 only
                // These lanes are for straight/left turns and have separate paths
                // LANE_1 (outer lane) can still have collisions with opposite traffic during turns
                double angleDiff = Math.abs(v1.getAngle() - v2.getAngle());
                if (angleDiff > 180) angleDiff = 360 - angleDiff; // Normalize to 0-180

                boolean oppositeDirections = Math.abs(angleDiff - 180) < 15; // Within 15° of 180°
                boolean bothInInnerLanes = (v1.getCurrentLane() == Vehicle.Lane.LANE_2 || v1.getCurrentLane() == Vehicle.Lane.LANE_3) &&
                                          (v2.getCurrentLane() == Vehicle.Lane.LANE_2 || v2.getCurrentLane() == Vehicle.Lane.LANE_3);

                if (oppositeDirections && bothInInnerLanes) {
                    // Opposite directions in inner lanes (2 & 3) - use collision avoidance, not collision
                    continue;
                }

                // Use vehicle's actual bounding box (same as UI, with rotation)
                BoundingBox box1 = v1.getBoundingBox();
                BoundingBox box2 = v2.getBoundingBox();

                // Check oriented bounding box collision with threshold
                // This accounts for vehicle rotation (cars can be in any orientation)
                if (!box1.intersectsOBB(box2, MIN_INTERSECTION)) {
                    continue; // No collision
                }

                // Get corners for debugging
                double[][] corners1 = box1.getRotatedCorners();
                double[][] corners2 = box2.getRotatedCorners();

                double collisionX = (v1.getX() + v2.getX()) / 2;
                double collisionY = (v1.getY() + v2.getY()) / 2;

                // print collision details for debugging
                System.out.println("Collision detected between Vehicle " + v1.getId() +
                                   " and Vehicle " + v2.getId() +
                                   " at (" + collisionX + ", " + collisionY + ")");

                // Print vehicle details with rotated corners
                System.out.println("Vehicle " + v1.getId() + " at angle " + v1.getAngle() + "°, corners: " +
                                   formatCorners(corners1));
                // print x1 y1 x2 y2 for each corner

                System.out.println("Vehicle " + v2.getId() + " at angle " + v2.getAngle() + "°, corners: " +
                                   formatCorners(corners2));

                return new Collision(v1, v2, collisionX, collisionY);
            }
        }
        return null;
    }


    /**
     * Format corners array for debug printing
     */
    private static String formatCorners(double[][] corners) {
        return String.format("[(%.1f,%.1f), (%.1f,%.1f), (%.1f,%.1f), (%.1f,%.1f)]",
            corners[0][0], corners[0][1],
            corners[1][0], corners[1][1],
            corners[2][0], corners[2][1],
            corners[3][0], corners[3][1]);
    }

    /**
     * Collision avoidance system - detects vehicles that are getting close
     * and should slow down to avoid collision.
     * Returns list of proximity warnings with which vehicle should slow down.
     */
    public static List<ProximityWarning> detectProximityWarnings(List<Vehicle> vehicles) {
        List<ProximityWarning> warnings = new ArrayList<>();
        double proximityThreshold = 80.0; // Pixels - slow down when vehicles are within this distance

        for (int i = 0; i < vehicles.size(); i++) {
            for (int j = i + 1; j < vehicles.size(); j++) {
                Vehicle v1 = vehicles.get(i);
                Vehicle v2 = vehicles.get(j);

                // Skip vehicles from same traffic light - traveling parallel/following
                if (v1.getTrafficLightNumber() == v2.getTrafficLightNumber()) {
                    continue;
                }

                // Get bounding boxes
                BoundingBox box1 = v1.getBoundingBox();
                BoundingBox box2 = v2.getBoundingBox();

                // Check if vehicles are nearby (but not intersecting)
                if (box1.isNearby(box2, proximityThreshold) && !box1.intersects(box2)) {
                    double distance = box1.distanceTo(box2);

                    // Determine which vehicle should slow down based on right-of-way
                    Vehicle vehicleToSlowDown;
                    Vehicle vehicleToAvoid;

                    if (hasRightOfWay(v1, v2)) {
                        // v1 has right-of-way, v2 should slow down
                        vehicleToSlowDown = v2;
                        vehicleToAvoid = v1;
                    } else {
                        // v2 has right-of-way (or equal priority), v1 should slow down
                        vehicleToSlowDown = v1;
                        vehicleToAvoid = v2;
                    }

                    warnings.add(new ProximityWarning(vehicleToSlowDown, vehicleToAvoid, distance));
                }
            }
        }
        return warnings;
    }
    
    /**
     * Determine which vehicle has right-of-way
     * Returns true if v1 has priority over v2
     */
    private static boolean hasRightOfWay(Vehicle v1, Vehicle v2) {
        // Priority 1: Emergency vehicles ALWAYS have right-of-way
        boolean v1Emergency = v1.getType() == Vehicle.VehicleType.FIRETRUCK ||
                               v1.getType() == Vehicle.VehicleType.AMBULANCE ||
                               v1.getType() == Vehicle.VehicleType.POLICE;
        boolean v2Emergency = v2.getType() == Vehicle.VehicleType.FIRETRUCK ||
                               v2.getType() == Vehicle.VehicleType.AMBULANCE ||
                               v2.getType() == Vehicle.VehicleType.POLICE;
        
        if (v1Emergency && !v2Emergency) return true;
        if (v2Emergency && !v1Emergency) return false;
        
        // Priority 2: Vehicle already in intersection (passed traffic light)
        if (v1.hasPassedIntersection() && !v2.hasPassedIntersection()) return true;
        if (v2.hasPassedIntersection() && !v1.hasPassedIntersection()) return false;
        
        // Priority 3: Vehicle from right has right-of-way (standard traffic rule)
        // Light 1 (North): Right is Light 2 (East)
        // Light 2 (East): Right is Light 3 (South)
        // Light 3 (South): Right is Light 4 (West)
        // Light 4 (West): Right is Light 1 (North)
        int v1Light = v1.getTrafficLightNumber();
        int v2Light = v2.getTrafficLightNumber();
        
        if (v1Light == 1 && v2Light == 2) return false; // v2 from right
        if (v1Light == 2 && v2Light == 3) return false;
        if (v1Light == 3 && v2Light == 4) return false;
        if (v1Light == 4 && v2Light == 1) return false;
        if (v2Light == 1 && v1Light == 2) return true; // v1 from right
        if (v2Light == 2 && v1Light == 3) return true;
        if (v2Light == 3 && v1Light == 4) return true;
        if (v2Light == 4 && v1Light == 1) return true;
        
        // Priority 4: Straight traffic has priority over turning traffic
        boolean v1Straight = v1.getIntendedTurn() == Vehicle.TurnDirection.STRAIGHT;
        boolean v2Straight = v2.getIntendedTurn() == Vehicle.TurnDirection.STRAIGHT;
        
        if (v1Straight && !v2Straight) return true;
        if (v2Straight && !v1Straight) return false;
        
        // Equal priority - v1 doesn't have priority
        return false;
    }
}
