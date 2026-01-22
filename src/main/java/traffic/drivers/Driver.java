package traffic.drivers;

/**
 * Abstract base class for all drivers.
 * Drivers persist across multiple vehicle assignments and can learn from accidents.
 */
public abstract class Driver {
    private String id;  // Unique identifier that persists across vehicles
    private final DriverType type;
    private boolean isAssigned;
    private String currentVehicleId;  // Track which vehicle this driver is in

    public enum DriverType {
        NORMAL, RECKLESS
    }

    public enum BoundingBoxColor {
        BLUE,   // Normal driver
        RED,    // Reckless driver
        GREEN   // Educated driver (was reckless, learned from accident)
    }

    public Driver(DriverType type) {
        this.id = java.util.UUID.randomUUID().toString();
        this.type = type;
        this.isAssigned = false;
        this.currentVehicleId = null;
    }

    // Core behavior methods - subclasses define specific behavior

    /**
     * Determines if this driver will cross red lights.
     * @return true if driver crosses red lights, false otherwise
     */
    public abstract boolean canCrossRedLight();

    /**
     * Returns the color of the bounding box for this driver.
     * Used for visual feedback in the simulation.
     */
    public abstract BoundingBoxColor getBoundingBoxColor();

    // Driver lifecycle management

    /**
     * Assign this driver to a vehicle.
     * @param vehicleId The ID of the vehicle being assigned to
     */
    public void assignToVehicle(String vehicleId) {
        this.isAssigned = true;
        this.currentVehicleId = vehicleId;
    }

    /**
     * Release this driver from their current vehicle.
     * Called when vehicle exits simulation or crashes.
     */
    public void releaseFromVehicle() {
        this.isAssigned = false;
        this.currentVehicleId = null;
    }

    // Getters and setters

    public String getId() {
        return id;
    }

    /**
     * Package-private setter for ID - only for replay mode to restore exact driver IDs.
     */
    public void setId(String id) {
        this.id = id;
    }

    public DriverType getType() {
        return type;
    }

    public boolean isAssigned() {
        return isAssigned;
    }

    public String getCurrentVehicleId() {
        return currentVehicleId;
    }
}
