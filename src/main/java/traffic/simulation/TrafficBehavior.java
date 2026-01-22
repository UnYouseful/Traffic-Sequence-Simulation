package traffic.simulation;

import traffic.TrafficSimulation;
import traffic.vehicles.Vehicle;
import traffic.controllers.TrafficLight;
import traffic.controllers.TrafficLightController;

import java.util.List;

public class TrafficBehavior {

    private static final double GRACE_PERIOD_SECONDS = 8.0;

    private static final double NORMAL_SPEED = 2.0;

    public static double updateVehicleBehavior(Vehicle vehicle, List<Vehicle> allVehicles,
                                               TrafficLightController lightController) {

        Vehicle vehicleAhead = getVehicleAhead(vehicle, allVehicles);
        if (vehicleAhead != null) {
            double distance = getDistanceInSameLane(vehicle, vehicleAhead);
            return getStoppingSpeed(distance - vehicleAhead.getHeight());
        }

        if (vehicle.hasPassedIntersection() || vehicle.isTurning() || vehicle.isTurnInitiated()){
            return NORMAL_SPEED;
        }

        // Check distance to intersection
        double distanceToIntersection = getDistanceToIntersection(vehicle);

        int checkLightNum = vehicle.getTrafficLightNumber();
        if (checkLightNum == 3) checkLightNum = 4;
        else if (checkLightNum == 4) checkLightNum = 3;
        TrafficLight vehicleLight = lightController.getLight(checkLightNum);

        boolean stoppedByLight = false;

        if (vehicleLight != null && distanceToIntersection > 0 && distanceToIntersection < 80 && vehicle.getCurrentLane() != Vehicle.Lane.LANE_1) {
            TrafficLight.LightState lightState = vehicleLight.getState();

            if (!vehicle.canCrossRedLight()) {
                // NORMAL DRIVERS: Must ALWAYS stop at RED and YELLOW - no exceptions, no grace period
                if (lightState == TrafficLight.LightState.RED || lightState == TrafficLight.LightState.YELLOW) {
                    stoppedByLight = true;
                }
            } else {
                // RECKLESS/EMERGENCY VEHICLES - check grace period
                if (lightState == TrafficLight.LightState.RED) {
                    double timeSinceRed = vehicleLight.getTimeSinceLightTurnedRed();
                    // After grace period expires, they MUST stop - cannot cross anymore
                    if (timeSinceRed >= GRACE_PERIOD_SECONDS) {
                        stoppedByLight = true; // Grace period expired - MUST STOP
                    }
                    // If timeSinceRed < 8.0, stoppedByLight remains false (can cross)
                } else if (lightState == TrafficLight.LightState.YELLOW) {
                    // Can cross yellow only if within 20 pixels (too close to stop safely)
                    if (distanceToIntersection >= 20) {
                        stoppedByLight = true;
                    }
                }
            }
            // GREEN light - everyone can cross, no need to check

            if (stoppedByLight) {
                return getStoppingSpeed(distanceToIntersection);
            }
        }

        if (shouldExecuteTurn(vehicle, distanceToIntersection)) {
            double centerX = TrafficSimulation.CENTER_X;
            double centerY = TrafficSimulation.CENTER_Y;
            double laneWidth = TrafficSimulation.LANE_WIDTH;

            vehicle.setTurnInitiated(true);
            vehicle.startTurn(centerX, centerY, laneWidth);
            return NORMAL_SPEED;
        }

        return NORMAL_SPEED;
    }

    private static double getDistanceInSameLane(Vehicle vehicle, Vehicle vehicleAhead) {
        double x1 = getVehicleXOnScreen(vehicle);
        double y1 = getVehicleYOnScreen(vehicle);
        double x2 = getVehicleXOnScreen(vehicleAhead);
        double y2 = getVehicleYOnScreen(vehicleAhead);

        if (vehicle.isTurnInitiated() != vehicleAhead.isTurnInitiated()){
            return Double.MAX_VALUE;
        }

        if (vehicle.getCurrentLane() == vehicleAhead.getCurrentLane()) {
            return Math.hypot(x2 - x1, y2 - y1);
        }
        return Double.MAX_VALUE;
    }

    private static double getDistanceToIntersection(Vehicle vehicle) {
        double centerX = TrafficSimulation.CENTER_X;
        double centerY = TrafficSimulation.CENTER_Y;
        double laneWidth = TrafficSimulation.LANE_WIDTH;
        double roadHalfWidth = laneWidth * 3;

        double x = getVehicleXOnScreen(vehicle);
        double y = getVehicleYOnScreen(vehicle);

        double vehicleHalfWidth = vehicle.getWidth() / 2;
        double vehicleHalfHeight = vehicle.getHeight() / 2;

        switch (vehicle.getTrafficLightNumber()) {
            case 1:
                double intersectionTopEdge = centerY - roadHalfWidth;
                double vehicleFrontY = y + vehicleHalfHeight;
                if (vehicleFrontY < intersectionTopEdge) {
                    return intersectionTopEdge - vehicleFrontY;
                }
                break;
            case 2:
                double intersectionRightEdge = centerX + roadHalfWidth;
                double vehicleFrontX = x - vehicleHalfWidth;
                if (vehicleFrontX > intersectionRightEdge) {
                    return vehicleFrontX - intersectionRightEdge;
                }
                break;
            case 3:
                double intersectionBottomEdge = centerY + roadHalfWidth;
                double vehicleFrontY2 = y - vehicleHalfHeight;
                if (vehicleFrontY2 > intersectionBottomEdge) {
                    return vehicleFrontY2 - intersectionBottomEdge;
                }
                break;
            case 4:
                double intersectionLeftEdge = centerX - roadHalfWidth;
                double vehicleFrontX2 = x + vehicleHalfWidth;
                if (vehicleFrontX2 < intersectionLeftEdge) {
                    return intersectionLeftEdge - vehicleFrontX2;
                }
                break;
        }

        return -1;
    }

    private static double getVehicleXOnScreen(Vehicle vehicle) {
        try {
            var m = vehicle.getClass().getMethod("getScreenX");
            Object v = m.invoke(vehicle);
            if (v instanceof Number) return ((Number) v).doubleValue();
        } catch (ReflectiveOperationException ignored) {
        }
        return vehicle.getX();
    }

    private static double getVehicleYOnScreen(Vehicle vehicle) {
        try {
            var m = vehicle.getClass().getMethod("getScreenY");
            Object v = m.invoke(vehicle);
            if (v instanceof Number) return ((Number) v).doubleValue();
        } catch (ReflectiveOperationException ignored) {
        }
        return vehicle.getY();
    }

    private static Vehicle getVehicleAhead(Vehicle vehicle, List<Vehicle> allVehicles) {
        Vehicle closest = null;
        double minDistance = Double.MAX_VALUE;

        for (Vehicle other : allVehicles) {
            if (other == vehicle) continue;

            if (!isAheadSpatial(vehicle, other)) continue;

            double distance = getDistanceInSameLane(vehicle, other);
            if (distance < minDistance && distance < 100) {
                minDistance = distance;
                closest = other;
            }
        }

        return closest;
    }

    private static boolean isAheadSpatial(Vehicle vehicle, Vehicle other) {
        double dx = other.getX() - vehicle.getX();
        double dy = other.getY() - vehicle.getY();
        double angleToOther = Math.toDegrees(Math.atan2(dy, dx));

        double vehicleAngle = vehicle.getAngle();
        while (vehicleAngle < 0) vehicleAngle += 360;
        while (vehicleAngle >= 360) vehicleAngle -= 360;
        while (angleToOther < 0) angleToOther += 360;
        while (angleToOther >= 360) angleToOther -= 360;

        double angleDiff = Math.abs(vehicleAngle - angleToOther);
        if (angleDiff > 180) angleDiff = 360 - angleDiff;

        return angleDiff < 60;
    }

    private static boolean shouldExecuteTurn(Vehicle vehicle, double distanceToIntersection) {
        if (vehicle.hasPassedIntersection()) {
            return false;
        }

        return distanceToIntersection >= -5 && distanceToIntersection <= 20;
    }

    private static double getStoppingSpeed(double distance) {
        if (distance < 10) {
            return 0;
        } else if (distance < 30) {
            return 0.4;
        } else if (distance < 60) {
            return 0.9;
        } else {
            return 1.6;
        }
    }

    public static double getNormalSpeed(Vehicle vehicle) {
        return NORMAL_SPEED;
    }
}
