package traffic.controllers;

import traffic.vehicles.Vehicle;

public class TrafficLight {
    private int number; // 1, 2, 3, or 4
    private LightState state;
    private double timeSinceLightTurnedRed; // Track time since red for emergency vehicles
    private double stateTimer; // Time in current state

    // Duration for each state (in seconds)
    private static final double GREEN_DURATION = 10.0;
    private static final double YELLOW_DURATION = 3.0;
    private static final double RED_DURATION = 13.0; // Time to wait before turning green again

    private static final double GRACE_PERIOD_SECONDS = 8.0;

    public enum LightState {
        RED, YELLOW, GREEN
    }

    public TrafficLight(int number) {
        this.number = number;
        this.state = LightState.RED;
        this.timeSinceLightTurnedRed = 0;
        this.stateTimer = 0;
    }

    public void update(double deltaTime) {
        stateTimer += deltaTime;

        if (state == LightState.RED) {
            timeSinceLightTurnedRed += deltaTime;
        }

        // Auto-cycle through states (though in simulation, this will be controlled by pattern)
        switch (state) {
            case GREEN:
                if (stateTimer >= GREEN_DURATION) {
                    setState(LightState.YELLOW);
                    stateTimer = 0;
                }
                break;
            case YELLOW:
                if (stateTimer >= YELLOW_DURATION) {
                    setState(LightState.RED);
                    stateTimer = 0;
                }
                break;
            case RED:
                // Red duration handled by pattern controller
                break;
        }
    }

    public void setState(LightState newState) {
        this.state = newState;
        this.stateTimer = 0;

        if (newState == LightState.RED) {
            timeSinceLightTurnedRed = 0;
        }
    }

    public boolean canVehicleCross(Vehicle vehicle, double distanceToIntersection) {
        // GREEN light - everyone can cross
        if (state == LightState.GREEN) {
            return true;
        }

        // YELLOW light handling
        if (state == LightState.YELLOW) {
            // Normal drivers must ALWAYS stop at yellow - no exceptions
            if (!vehicle.canCrossRedLight()) {
                return false;
            }
            // Reckless/emergency: proceed only if too close to stop safely (within 20 pixels)
            return distanceToIntersection < 20;
        }

        // RED light handling
        if (state == LightState.RED) {
            // Normal drivers can NEVER cross red - no exceptions
            if (!vehicle.canCrossRedLight()) {
                return false;
            }

            // Reckless/emergency vehicles: check grace period
            // They can ONLY cross during the first 8 seconds after light turned red
            // After 8 seconds, they MUST stop like everyone else
            if (timeSinceLightTurnedRed < GRACE_PERIOD_SECONDS) {
                return true; // Within grace period - can cross
            } else {
                return false; // Grace period expired - MUST STOP
            }
        }

        return false;
    }

    // Getters
    public int getNumber() {
        return number;
    }

    public LightState getState() {
        return state;
    }

    public double getTimeSinceLightTurnedRed() {
        return timeSinceLightTurnedRed;
    }
}
