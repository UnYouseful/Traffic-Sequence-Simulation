package traffic.simulation;

import javafx.scene.paint.Color;
import traffic.vehicles.*;
import traffic.drivers.Driver;
import traffic.drivers.Educateable;

/**
 * Captures all data needed to recreate a vehicle spawn event.
 * Used to ensure Phase 1 and Phase 2 use identical vehicles.
 */
public class VehicleSpawnSnapshot {
    private final int trafficLightNumber;
    private final Vehicle.Lane lane;
    private final Vehicle.VehicleType vehicleType;
    private final Color color;
    private final Vehicle.TurnDirection intendedTurn;
    private final String imagePath;
    private final double spawnTime;
    private final String vehicleId; // Preserve exact ID for Phase 2 replay
    // Driver information for Phase 2 replay
    private final String driverId;
    private final boolean driverWasEducated;

    public VehicleSpawnSnapshot(Vehicle vehicle, double spawnTime) {
        this.trafficLightNumber = vehicle.getTrafficLightNumber();
        this.lane = vehicle.getCurrentLane();
        this.vehicleType = vehicle.getType();
        this.color = vehicle.getColor();
        this.intendedTurn = vehicle.getIntendedTurn();
        this.imagePath = vehicle.getImagePath();
        this.spawnTime = spawnTime;
        this.vehicleId = vehicle.getId(); // Capture ID for replay

        // Capture driver information for Phase 2 replay
        if (vehicle.hasDriver()) {
            Driver driver = vehicle.getDriver();
            this.driverId = driver.getId();
            this.driverWasEducated = driver instanceof Educateable && ((Educateable) driver).isEducated();
        } else {
            this.driverId = null;
            this.driverWasEducated = false;
        }
    }

    /**
     * Recreate the vehicle from this snapshot
     */
    public Vehicle createVehicle() {
        Vehicle vehicle;
        java.util.Random dummyRandom = new java.util.Random(); // Not used in replay mode

        switch (vehicleType) {
            case NORMAL:
                vehicle = new NormalDriver(0, 0, color, lane, trafficLightNumber, imagePath);
                break;
            case RECKLESS:
                vehicle = new RecklessDriver(0, 0, color, lane, trafficLightNumber, imagePath);
                break;
            case FIRETRUCK:
                vehicle = new Firetruck(0, 0, lane, trafficLightNumber, dummyRandom);
                break;
            case AMBULANCE:
                vehicle = new Ambulance(0, 0, lane, trafficLightNumber, dummyRandom);
                break;
            case POLICE:
                vehicle = new PoliceCar(0, 0, lane, trafficLightNumber, dummyRandom);
                break;
            default:
                vehicle = new NormalDriver(0, 0, color, lane, trafficLightNumber, imagePath);
        }

        // Override the turn direction with the recorded one
        vehicle.setIntendedTurn(intendedTurn);
        
        // CRITICAL: Restore the original vehicle ID for Phase 2
        vehicle.setId(vehicleId);

        return vehicle;
    }

    // Getters
    public int getTrafficLightNumber() {
        return trafficLightNumber;
    }

    public Vehicle.Lane getLane() {
        return lane;
    }

    public Vehicle.VehicleType getVehicleType() {
        return vehicleType;
    }

    public Color getColor() {
        return color;
    }

    public Vehicle.TurnDirection getIntendedTurn() {
        return intendedTurn;
    }

    public String getImagePath() {
        return imagePath;
    }

    public double getSpawnTime() {
        return spawnTime;
    }

    // Driver information getters
    public String getDriverId() {
        return driverId;
    }

    public boolean wasDriverEducated() {
        return driverWasEducated;
    }

    @Override
    public String toString() {
        return String.format("VehicleSpawn[time=%.2f, light=%d, lane=%s, type=%s, turn=%s, driver=%s, educated=%b]",
                spawnTime, trafficLightNumber, lane, vehicleType, intendedTurn,
                driverId != null ? driverId.substring(0, 8) : "none", driverWasEducated);
    }
}
