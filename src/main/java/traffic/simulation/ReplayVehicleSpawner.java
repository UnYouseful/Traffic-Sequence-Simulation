package traffic.simulation;

import traffic.TrafficSimulation;
import traffic.vehicles.Vehicle;
import traffic.drivers.Driver;
import traffic.drivers.DriverPool;
import traffic.drivers.Educateable;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * Replays vehicle spawns from a recorded history.
 * Used in Phase 2 to spawn the exact same vehicles as Phase 1.
 */
public class ReplayVehicleSpawner {
    private List<VehicleSpawnSnapshot> spawnHistory;
    private double totalSimulationTime;
    private int nextSpawnIndex;
    // Driver management for replay
    private DriverPool driverPool;

    public ReplayVehicleSpawner(List<VehicleSpawnSnapshot> spawnHistory) {
        this.spawnHistory = spawnHistory;
        this.totalSimulationTime = 0.0;
        this.nextSpawnIndex = 0;

        // Initialize driver pool for replay
        this.driverPool = new DriverPool();

        System.out.println("ReplayVehicleSpawner initialized with driver pool for Phase 2 replay");
    }

    public Vehicle[] update(double deltaTime) {
        totalSimulationTime += deltaTime;
        Vehicle[] spawned = new Vehicle[4];

        // Check if we should spawn any vehicles at this time
        while (nextSpawnIndex < spawnHistory.size()) {
            VehicleSpawnSnapshot snapshot = spawnHistory.get(nextSpawnIndex);

            // If it's time to spawn this vehicle
            if (snapshot.getSpawnTime() <= totalSimulationTime) {
                // Create the vehicle from snapshot
                Vehicle vehicle = snapshot.createVehicle();

                // Assign driver for non-emergency vehicles
                if (vehicle.getType() == Vehicle.VehicleType.NORMAL ||
                    vehicle.getType() == Vehicle.VehicleType.RECKLESS) {
                    Driver driver = driverPool.assignDriver(vehicle.getId());
                    vehicle.setDriver(driver);
                }

                // Calculate position based on traffic light and lane
                int lightNum = snapshot.getTrafficLightNumber();
                double[] startPos = calculateStartPosition(lightNum, snapshot.getLane());
                vehicle.setX(startPos[0]);
                vehicle.setY(startPos[1]);
                vehicle.setAngle(startPos[2]);

                // Add to spawned array
                int index = lightNum - 1;
                spawned[index] = vehicle;

                nextSpawnIndex++;
            } else {
                // No more spawns at this time
                break;
            }
        }

        return spawned;
    }

    private double[] calculateStartPosition(int lightNum, Vehicle.Lane lane) {
        double x = 0, y = 0, angle = 0;
        double laneOffset = getLaneOffset(lane) * TrafficSimulation.LANE_WIDTH;

        double centerX = TrafficSimulation.CENTER_X;
        double centerY = TrafficSimulation.CENTER_Y;
        double canvasSize = TrafficSimulation.CANVAS_SIZE;

        switch (lightNum) {
            case 1: // Northbound (top) - cars moving downward (South)
                x = centerX - laneOffset;
                y = -80;
                angle = 90;
                break;
            case 2: // Eastbound (right) - cars moving leftward (West)
                x = canvasSize + 80;
                y = centerY - laneOffset;
                angle = 180;
                break;
            case 3: // Southbound (bottom) - cars moving upward (North)
                x = centerX + laneOffset;
                y = canvasSize + 80;
                angle = 270;
                break;
            case 4: // Westbound (left) - cars moving rightward (East)
                x = -80;
                y = centerY + laneOffset;
                angle = 0;
                break;
        }

        return new double[]{x, y, angle};
    }

    private double getLaneOffset(Vehicle.Lane lane) {
        return switch (lane) {
            case LANE_1 -> 2.5;  // Outermost - right turn only
            case LANE_2 -> 1.5;  // Middle - straight only
            case LANE_3 -> 0.5;  // Innermost - left/U-turn
        };
    }

    public boolean hasFinishedSpawning() {
        return nextSpawnIndex >= spawnHistory.size();
    }

    // Getter for driver pool (used by TrafficSimulation for driver lifecycle)
    public DriverPool getDriverPool() {
        return driverPool;
    }
}
