package traffic.controllers;

public class TrafficLightController {
    private TrafficLight[] lights;
    private int[] pattern;
    private int currentPatternIndex;
    private double patternTimer;
    private static final double CYCLE_DURATION = 13.0; // Duration each light stays green

    public enum Phase {
        PHASE_1, PHASE_2
    }

    public TrafficLightController(Phase phase) {
        lights = new TrafficLight[4];
        for (int i = 0; i < 4; i++) {
            lights[i] = new TrafficLight(i + 1);
        }

        // Set pattern based on phase
        if (phase == Phase.PHASE_1) {
            pattern = new int[]{1, 3, 4, 2}; // Phase 1: {1,3,4,2} - More blind spots (more accidents)
            System.out.println("=== PHASE 1 INITIALIZED: Pattern = {1,3,4,2} ===");
        } else {
            pattern = new int[]{1, 4, 3, 2}; // Phase 2: {1,4,3,2} - Less blind spots (fewer accidents)
            System.out.println("=== PHASE 2 INITIALIZED: Pattern = {1,4,3,2} ===");
        }

        currentPatternIndex = 0;
        patternTimer = 0;

        // Initialize first light to green
        activateLight(pattern[0]);
        System.out.println("Starting with light " + pattern[0] + " green");
    }

    public void update(double deltaTime) {
        patternTimer += deltaTime;

        // Update all lights
        for (TrafficLight light : lights) {
            light.update(deltaTime);
        }

        // Check if it's time to switch to next light in pattern
        if (patternTimer >= CYCLE_DURATION) {
            patternTimer = 0;
            currentPatternIndex = (currentPatternIndex + 1) % pattern.length;
            int nextLight = pattern[currentPatternIndex];
            System.out.println("Switching to light " + nextLight + " (pattern index " + currentPatternIndex + ")");
            activateLight(nextLight);
        }
    }

    private void activateLight(int lightNumber) {
        for (TrafficLight light : lights) {
            if (light.getNumber() == lightNumber) {
                light.setState(TrafficLight.LightState.GREEN);
            } else if (light.getState() == TrafficLight.LightState.GREEN) {
                light.setState(TrafficLight.LightState.YELLOW);
                // Yellow will automatically transition to red
            }
        }
    }

    public TrafficLight getLight(int number) {
        if (number >= 1 && number <= 4) {
            return lights[number - 1];
        }
        return null;
    }

    public TrafficLight[] getAllLights() {
        return lights;
    }
    
    public double getTimeRemaining() {
        return CYCLE_DURATION - patternTimer;
    }
}
