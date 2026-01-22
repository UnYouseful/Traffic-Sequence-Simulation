package traffic.simulation;

import traffic.*;
import javafx.scene.paint.Color;
import traffic.vehicles.*;
import traffic.drivers.Driver;
import traffic.drivers.DriverPool;
import traffic.drivers.DriverPoolSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class VehicleSpawner {
    private Random random;
    private long seed;
    private double[] spawnTimers; // One timer per traffic light
    private double baseSpawnInterval;
    private int totalCarsToSpawn;
    private int carsSpawned;
    private int[] carsPerLight;
    private int[] spawnedPerLight;
    private int[] spawnPositions; // Track spawn position per light to prevent stacking
    private boolean continuousMode; // For duration-based simulations
    private List<VehicleSpawnSnapshot> spawnHistory; // Record all spawns
    private double totalSimulationTime; // Track total time for snapshots
    private DriverPool driverPool;

    public VehicleSpawner(int totalCars, long seed) {
        this.seed = seed;
        this.random = new Random(seed);
        this.spawnTimers = new double[4]; // One for each traffic light
        this.spawnPositions = new int[4]; // Track spawn position per light
        this.baseSpawnInterval = 3.0; // Base: spawn ~1 car every 3 seconds per light
        this.carsSpawned = 0;
        this.spawnedPerLight = new int[4];
        this.spawnHistory = new ArrayList<>();
        this.totalSimulationTime = 0.0;
        this.driverPool = new DriverPool(); // Initialize driver pool

        if (totalCars < 0) {
            // Continuous mode (for duration-based simulations)
            this.continuousMode = true;
            this.totalCarsToSpawn = Integer.MAX_VALUE;
            this.carsPerLight = new int[4];
            for (int i = 0; i < 4; i++) {
                carsPerLight[i] = Integer.MAX_VALUE;
                spawnedPerLight[i] = 0;
                spawnPositions[i] = 0;
                spawnTimers[i] = random.nextDouble() * 2.0;
            }
        } else {
            // Fixed count mode
            this.continuousMode = false;
            this.totalCarsToSpawn = totalCars;
            this.carsPerLight = new int[4];
            int baseCount = totalCars / 4;
            int remainder = totalCars % 4;

            for (int i = 0; i < 4; i++) {
                carsPerLight[i] = baseCount + (i < remainder ? 1 : 0);
                spawnedPerLight[i] = 0;
                spawnPositions[i] = 0;
                spawnTimers[i] = random.nextDouble() * 2.0; // Stagger initial spawns
            }
        }
    }

    public Vehicle[] update(double deltaTime) {
        totalSimulationTime += deltaTime;
        Vehicle[] spawned = new Vehicle[4];

        for (int lightNum = 1; lightNum <= 4; lightNum++) {
            int index = lightNum - 1;

            // In continuous mode, always spawn. In fixed mode, check limit
            if (!continuousMode && spawnedPerLight[index] >= carsPerLight[index]) {
                continue; // This light has spawned all its cars
            }

            spawnTimers[index] += deltaTime;

            // Add randomness to spawn interval for realistic traffic
            double interval = baseSpawnInterval + (random.nextDouble() - 0.5) * 1.0;

            if (spawnTimers[index] >= interval) {
                spawnTimers[index] = 0;
                spawned[index] = spawnVehicleForLight(lightNum);
                if (spawned[index] != null) {
                    spawnedPerLight[index]++;
                    carsSpawned++;

                    // Record this spawn in history
                    VehicleSpawnSnapshot snapshot = new VehicleSpawnSnapshot(spawned[index], totalSimulationTime);
                    spawnHistory.add(snapshot);
                }
            }
        }

        return spawned;
    }

    private Vehicle spawnVehicleForLight(int lightNum) {
        Vehicle.Lane lane = getRandomLane();
        Vehicle vehicle = createRandomVehicle(lightNum, lane, random);

        // Assign driver for non-emergency vehicles
        if (vehicle.getType() == Vehicle.VehicleType.NORMAL ||
            vehicle.getType() == Vehicle.VehicleType.RECKLESS) {
            Driver driver = driverPool.assignDriver(vehicle.getId());
            vehicle.setDriver(driver);
        }

        // Use spawn position to prevent stacking, but reset after a few to avoid spawning too far
        int index = lightNum - 1;
        double[] startPos = calculateStartPosition(lightNum, lane, spawnPositions[index] % 5);
        spawnPositions[index]++; // Increment for next vehicle

        vehicle.setX(startPos[0]);
        vehicle.setY(startPos[1]);
        vehicle.setAngle(startPos[2]);

        return vehicle;
    }

    private Vehicle createRandomVehicle(int lightNum, Vehicle.Lane lane, Random random) {
        Color[] colors = {Color.GRAY, Color.DARKGRAY, Color.LIGHTGRAY, Color.SILVER};
        Color randomColor = colors[random.nextInt(colors.length)];

        // Adjusted to match driver pool: 75% normal, 25% reckless for regular traffic
        // Emergency vehicles: 10% total (unchanged)
        double rand = random.nextDouble();

        if (rand < 0.90) {
            // 90% regular traffic (will get drivers assigned)
            // Create all as NormalDriver vehicles - the driver will determine behavior
            return new NormalDriver(0, 0, randomColor, lane, lightNum, random);
        } else if (rand < 0.9333) {
            return new Firetruck(0, 0, lane, lightNum, random);
        } else if (rand < 0.9666) {
            return new Ambulance(0, 0, lane, lightNum, random);
        } else {
            return new PoliceCar(0, 0, lane, lightNum, random);
        }
    }

    private double[] calculateStartPosition(int lightNum, Vehicle.Lane lane, int queuePosition) {
        double x = 0, y = 0, angle = 0;
        double laneOffset = getLaneOffset(lane) * TrafficSimulation.LANE_WIDTH;
        double spacing = queuePosition * 60; // 60 pixels spacing per vehicle

        double centerX = TrafficSimulation.CENTER_X;
        double centerY = TrafficSimulation.CENTER_Y;
        double canvasSize = TrafficSimulation.CANVAS_SIZE;

        // Spawn vehicles off-screen so they drive into view
        // Lane positioning from driver's perspective (right-hand traffic):
        // LANE_1 = OUTERMOST (offset 2.5) - Right turn only
        // LANE_2 = MIDDLE (offset 1.5) - Straight only
        // LANE_3 = INNERMOST (offset 0.5) - Left turn and U-turn
        //
        // Offset is measured from road center line:
        // - Higher offset = farther from center = outer lane (right turns)
        // - Lower offset = closer to center = inner lane (left/U-turns)
        switch (lightNum) {
            case 1: // Northbound (top) - cars moving downward (South)
                x = centerX - laneOffset; // Inner lanes (LANE_3) are closer to center (left/west)
                y = -80 - spacing; // Spawn off top edge with spacing
                angle = 90; // Facing south
                break;
            case 2: // Eastbound (right) - cars moving leftward (West)
                x = canvasSize + 80 + spacing; // Spawn off right edge with spacing
                y = centerY - laneOffset; // Inner lanes (LANE_3) are closer to center (top/north)
                angle = 180; // Facing west
                break;
            case 3: // Southbound (bottom) - cars moving upward (North)
                x = centerX + laneOffset; // Inner lanes (LANE_3) are closer to center (right/east)
                y = canvasSize + 80 + spacing; // Spawn off bottom edge with spacing
                angle = 270; // Facing north
                break;
            case 4: // Westbound (left) - cars moving rightward (East)
                x = -80 - spacing; // Spawn off left edge with spacing
                y = centerY + laneOffset; // Inner lanes (LANE_3) are closer to center (bottom/south)
                angle = 0; // Facing east
                break;
        }

        return new double[]{x, y, angle};
    }

    private double getLaneOffset(Vehicle.Lane lane) {
        switch (lane) {
            case LANE_1: return 2.5;  // Outermost - right turn only
            case LANE_2: return 1.5;  // Middle - straight only
            case LANE_3: return 0.5;  // Innermost - left/U-turn
            default: return 1.5;
        }
    }

    /**
     * Get random lane with equal distribution
     */
    private Vehicle.Lane getRandomLane() {
        int rand = random.nextInt(3); // Returns 0, 1, or 2
        return switch (rand) {
            case 0 -> Vehicle.Lane.LANE_1;  // Right turn only (33%)
            case 1 -> Vehicle.Lane.LANE_2;  // Straight only (33%)
            default -> Vehicle.Lane.LANE_3; // Left/U-turn (33%)
        };
    }

    public boolean isComplete() {
        return carsSpawned >= totalCarsToSpawn;
    }

    public int getCarsSpawned() {
        return carsSpawned;
    }

    public int getTotalCarsToSpawn() {
        return totalCarsToSpawn;
    }

    public boolean hasFinishedSpawning() {
        if (continuousMode) {
            return false; // Never finishes in continuous mode
        }
        return carsSpawned >= totalCarsToSpawn;
    }

    public long getSeed() {
        return seed;
    }

    public List<VehicleSpawnSnapshot> getSpawnHistory() {
        return new ArrayList<>(spawnHistory); // Return a copy to prevent modification
    }

    // Driver lifecycle management methods

    /**
     * Called when a vehicle exits or crashes - returns driver to pool.
     */
    public void releaseVehicleDriver(String vehicleId) {
        driverPool.releaseDriver(vehicleId);
    }

    /**
     * Notify pool that a vehicle was in an accident.
     * Triggers driver education if applicable.
     */
    public void notifyVehicleAccident(String vehicleId) {
        driverPool.notifyAccident(vehicleId);
    }

    public DriverPool getDriverPool() {
        return driverPool;
    }

    /**
     * Get a snapshot of the driver pool state for Phase 2 replay.
     */
    public DriverPoolSnapshot getDriverPoolSnapshot() {
        return new DriverPoolSnapshot(driverPool);
    }
}
