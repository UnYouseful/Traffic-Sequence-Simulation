package traffic;

import traffic.controllers.TrafficLightController;
import traffic.simulation.SimulationData;
import traffic.simulation.VehicleSpawner;
import traffic.simulation.ReplayVehicleSpawner;
import traffic.simulation.VehicleSpawnSnapshot;
import traffic.simulation.CollisionDetector;
import traffic.simulation.TrafficBehavior;
import traffic.drivers.DriverPool;
import javafx.scene.paint.Color;
import traffic.vehicles.Vehicle;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class TrafficSimulation {

    public enum SimulationMode {
        CAR_COUNT,  // Stop when all specified cars have exited
        DURATION    // Stop after time limit (continuous spawning)
    }

    private TrafficLightController lightController;
    private List<Vehicle> vehicles;
    private SimulationData data;
    private VehicleSpawner spawner;
    private ReplayVehicleSpawner replaySpawner;
    private boolean isReplayMode;
    private Random random;
    private double simulationTime;
    private double maxDuration;
    private int targetCarCount;
    private SimulationMode mode;
    private boolean isRunning;
    private int totalCarsSpawned;
    private DriverPool driverPool; // For replay mode driver management

    private Vehicle collidingVehicle1;
    private Vehicle collidingVehicle2;

    // Debug
    private boolean singleCarMode = false;

    private double collisionX;
    private double collisionY;
    private double collisionFlashTimer;
    private static final double COLLISION_FLASH_DURATION = 2.0;

    // Intersection layout constants
    public static final double CANVAS_SIZE = 1000;
    public static final double CENTER_X = CANVAS_SIZE / 2;
    public static final double CENTER_Y = CANVAS_SIZE / 2;
    public static final double LANE_WIDTH = 40;

    private static final double NORMAL_SPEED = 2.0;


    // Constructor for REPLAY mode - CAR_COUNT (Phase 2 - replaying)
    public TrafficSimulation(TrafficLightController.Phase phase, List<VehicleSpawnSnapshot> spawnSnapshots, SimulationMode mode) {
        this.lightController = new TrafficLightController(phase);
        this.vehicles = new ArrayList<>();
        this.data = new SimulationData(spawnSnapshots.size(), phase);
        this.spawner = null;
        this.replaySpawner = new ReplayVehicleSpawner(spawnSnapshots);
        this.isReplayMode = true;
        this.random = new Random();
        this.simulationTime = 0;
        this.mode = mode;
        this.isRunning = true;
        this.collisionFlashTimer = 0;
        this.totalCarsSpawned = 0;
        this.data.setSpawnSnapshots(spawnSnapshots);
        this.driverPool = replaySpawner.getDriverPool(); // Get driver pool from replay spawner

        if (mode == SimulationMode.CAR_COUNT) {
            this.maxDuration = Double.MAX_VALUE;
            this.targetCarCount = spawnSnapshots.size();
        } else {
            // For duration mode, calculate max duration from last spawn time
            double maxSpawnTime = 0;
            for (VehicleSpawnSnapshot snapshot : spawnSnapshots) {
                if (snapshot.getSpawnTime() > maxSpawnTime) {
                    maxSpawnTime = snapshot.getSpawnTime();
                }
            }
            this.maxDuration = maxSpawnTime + 60; // Add 60 seconds buffer for vehicles to exit
            this.targetCarCount = -1;
        }
    }

    // Constructor for REPLAY mode - DURATION (Phase 2 - replaying with exact duration)
    public TrafficSimulation(TrafficLightController.Phase phase, List<VehicleSpawnSnapshot> spawnSnapshots, double durationSeconds) {
        this.lightController = new TrafficLightController(phase);
        this.vehicles = new ArrayList<>();
        this.data = new SimulationData(0, phase); // Will update as cars spawn
        this.spawner = null;
        this.replaySpawner = new ReplayVehicleSpawner(spawnSnapshots);
        this.isReplayMode = true;
        this.random = new Random();
        this.simulationTime = 0;
        this.maxDuration = durationSeconds; // Use exact same duration as Phase 1
        this.targetCarCount = -1;
        this.mode = SimulationMode.DURATION;
        this.isRunning = true;
        this.collisionFlashTimer = 0;
        this.totalCarsSpawned = 0;
        this.data.setSpawnSnapshots(spawnSnapshots);
        this.driverPool = replaySpawner.getDriverPool(); // Get driver pool from replay spawner
    }


    public void update(double deltaTime) {
        if (!isRunning) {
            return;
        }

        simulationTime += deltaTime;
        data.updateRunTime(deltaTime);

        // Check stopping condition based on mode
        if (mode == SimulationMode.DURATION) {
            // Duration mode: stop when time limit reached
            if (simulationTime >= maxDuration) {
                isRunning = false;
                // Save spawn history and driver pool snapshot for replay mode
                if (!isReplayMode && spawner != null) {
                    data.setSpawnSnapshots(spawner.getSpawnHistory());
                    data.setDriverPoolSnapshot(spawner.getDriverPoolSnapshot());
                }
                return;
            }
        } else if (mode == SimulationMode.CAR_COUNT) {
            // Car count mode: stop when all cars have spawned AND exited
            boolean hasFinished = isReplayMode ? replaySpawner.hasFinishedSpawning() : spawner.hasFinishedSpawning();
            if (hasFinished && vehicles.isEmpty()) {
                isRunning = false;
                // Save spawn history and driver pool snapshot for replay mode
                if (!isReplayMode && spawner != null) {
                    data.setSpawnSnapshots(spawner.getSpawnHistory());
                    data.setDriverPoolSnapshot(spawner.getDriverPoolSnapshot());
                }
                return;
            }
        }

        // Update collision flash timer
        if (collisionFlashTimer > 0) {
            collisionFlashTimer -= deltaTime;
            if (collisionFlashTimer <= 0) {
                collidingVehicle1 = null;
                collidingVehicle2 = null;
            }
            return; // Pause simulation during collision display
        }

        // Spawn new vehicles (one per traffic light if ready)
        if (singleCarMode) {
            // Remove all but the first vehicle if more than one exists
            while (vehicles.size() > 1) {
                vehicles.remove(1);
            }
            // Only spawn a new vehicle if none exist
            if (vehicles.isEmpty()) {
                Vehicle[] newVehicles = isReplayMode ? replaySpawner.update(deltaTime) : spawner.update(deltaTime);
                for (Vehicle v : newVehicles) {
                    if (v != null) {
                        vehicles.add(v);
                        break; // Add only one
                    }
                }
            }
        } else {
            // Original spawning logic (works for both record and replay mode)
            Vehicle[] newVehicles = isReplayMode ? replaySpawner.update(deltaTime) : spawner.update(deltaTime);
            for (Vehicle v : newVehicles) {
                if (v != null) {
                    vehicles.add(v);
                    totalCarsSpawned++;
                    // Update total cars in data for duration mode
                    if (mode == SimulationMode.DURATION) {
                        data.setTotalCars(totalCarsSpawned);
                    }
                }
            }
        }

        // Update traffic lights
        lightController.update(deltaTime);

        // COLLISION AVOIDANCE: Detect proximity warnings before updating vehicles
        List<CollisionDetector.ProximityWarning> proximityWarnings =
                CollisionDetector.detectProximityWarnings(vehicles);

        // Create a map of vehicles to their closest warning distance
        java.util.Map<Vehicle, Double> vehicleToClosestDistance = new java.util.HashMap<>();
        for (CollisionDetector.ProximityWarning warning : proximityWarnings) {
            // Track the closest distance for each vehicle
            double currentClosest = vehicleToClosestDistance.getOrDefault(warning.vehicleToSlowDown, Double.MAX_VALUE);
            if (warning.distance < currentClosest) {
                vehicleToClosestDistance.put(warning.vehicleToSlowDown, warning.distance);
            }
        }

        // Update vehicles with realistic traffic behavior
        Iterator<Vehicle> iterator = vehicles.iterator();
        while (iterator.hasNext()) {
            Vehicle vehicle = iterator.next();

            // If vehicle is turning, execute the turn
            if (vehicle.isTurning()) {
                boolean turnComplete = vehicle.executeTurn(deltaTime, CENTER_X, CENTER_Y);
                if (turnComplete) {
                    vehicle.setSpeed(NORMAL_SPEED);
                    vehicle.update(deltaTime); // IMPORTANT: Move the vehicle immediately after turn
                }
            } else {
                // Apply realistic traffic behavior (stopping at lights, following cars)
                double targetSpeed = TrafficBehavior.updateVehicleBehavior(vehicle, vehicles, lightController);

                // COLLISION AVOIDANCE: Slow down based on distance to nearest vehicle
                if (vehicleToClosestDistance.containsKey(vehicle)) {
                    double distance = vehicleToClosestDistance.get(vehicle);
                    double speedMultiplier;

                    // Aggressive distance-based slowdown
                    if (distance < 60) {
                        // CRITICAL - very close, slow to 20%
                        speedMultiplier = 0.2;
                    } else if (distance < 100) {
                        // CLOSE - slow to 40%
                        speedMultiplier = 0.4;
                    } else if (distance < 150) {
                        // MEDIUM - slow to 60%
                        speedMultiplier = 0.6;
                    } else {
                        // FAR - slow to 80%
                        speedMultiplier = 0.8;
                    }

                    targetSpeed *= speedMultiplier;

                    // Ensure minimum speed (never stop completely)
                    double minSpeed = 0.3;
                    if (targetSpeed < minSpeed && targetSpeed > 0) {
                        targetSpeed = minSpeed;
                    }
                }

                vehicle.setSpeed(targetSpeed);

                // Update vehicle position (only if not turning)
                vehicle.update(deltaTime);
            }

            // Remove vehicles that have left the simulation area
            if (isOutOfBounds(vehicle)) {
                // Release driver before removing vehicle
                if (!isReplayMode && spawner != null && vehicle.hasDriver()) {
                    spawner.releaseVehicleDriver(vehicle.getId());
                } else if (isReplayMode && driverPool != null && vehicle.hasDriver()) {
                    driverPool.releaseDriver(vehicle.getId());
                }
                iterator.remove();
            }
        }

        // STRICT COLLISION DETECTION: Check for actual bounding box overlaps
        CollisionDetector.Collision collision = CollisionDetector.detectCollision(vehicles);
        if (collision != null) {
            handleCollision(collision.vehicle1, collision.vehicle2, collision.x, collision.y);
        }
    }

    private void handleCollision(Vehicle v1, Vehicle v2, double x, double y) {
        // Record collision location
        collisionX = x;
        collisionY = y;

        // Store colliding vehicles for visual display
        collidingVehicle1 = v1;
        collidingVehicle2 = v2;

        // Start collision flash timer
        collisionFlashTimer = COLLISION_FLASH_DURATION;

        // Educate and release drivers BEFORE removing vehicles
        if (!isReplayMode && spawner != null) {
            // Normal mode - use spawner's driver pool
            if (v1.hasDriver()) {
                spawner.notifyVehicleAccident(v1.getId());
                spawner.releaseVehicleDriver(v1.getId());
            }
            if (v2.hasDriver()) {
                spawner.notifyVehicleAccident(v2.getId());
                spawner.releaseVehicleDriver(v2.getId());
            }
        } else if (isReplayMode && driverPool != null) {
            // Replay mode - use local driver pool
            if (v1.hasDriver()) {
                driverPool.notifyAccident(v1.getId());
                driverPool.releaseDriver(v1.getId());
            }
            if (v2.hasDriver()) {
                driverPool.notifyAccident(v2.getId());
                driverPool.releaseDriver(v2.getId());
            }
        }

        // Remove vehicles
        vehicles.remove(v1);
        vehicles.remove(v2);

        // Update statistics
        data.recordAccident();
    }

    private boolean isOutOfBounds(Vehicle vehicle) {
        double margin = 200;

        return vehicle.getX() < -margin ||
                vehicle.getX() > CANVAS_SIZE + margin ||
                vehicle.getY() < -margin ||
                vehicle.getY() > CANVAS_SIZE + margin;
    }

    // Getters
    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    public TrafficLightController getLightController() {
        return lightController;
    }

    public SimulationData getData() {
        return data;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public double getCollisionX() {
        return collisionX;
    }

    public double getCollisionY() {
        return collisionY;
    }

    public boolean isShowingCollision() {
        return collisionFlashTimer > 0;
    }

    public double getCollisionFlashTimer() {
        return collisionFlashTimer;
    }

    // Getter for spawner (used by UI to display cars remaining)
    public VehicleSpawner getSpawner() {
        return isReplayMode ? null : spawner;
    }
}
