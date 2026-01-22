package traffic.drivers;

import java.util.*;

/**
 * Manages a fixed pool of drivers that cycle through vehicles.
 * Drivers are returned to the pool when their vehicle exits or crashes.
 */
public class DriverPool {
    private final List<Driver> allDrivers;
    private final Queue<Driver> availableDrivers;
    private final Map<String, Driver> assignedDrivers;  // vehicleId → driver

    public DriverPool() {
        int MAX_DRIVERS = 30;

        this.allDrivers = new ArrayList<>(MAX_DRIVERS);
        this.availableDrivers = new LinkedList<>();
        this.assignedDrivers = new HashMap<>();

        // Create 15 normal drivers
        for (int i = 0; i < 20; i++) {
            Driver driver = new NormalDriverBehavior();
            allDrivers.add(driver);
        }

        // Create 5 reckless drivers
        for (int i = 0; i < 10; i++) {
            Driver driver = new RecklessDriverBehavior();
            allDrivers.add(driver);
        }

        // Shuffle to randomize initial assignment order
        Collections.shuffle(allDrivers);
        availableDrivers.addAll(allDrivers);

        // Count the driver types for debugging
        int normalCount = 0;
        int recklessCount = 0;
        for (Driver driver : allDrivers) {
            if (driver instanceof RecklessDriverBehavior) {
                recklessCount++;
            } else {
                normalCount++;
            }
        }
        System.out.println("DriverPool initialized: " + normalCount + " normal, " + recklessCount + " reckless drivers");
    }

    /**
     * Assign a driver to a vehicle (for non-emergency vehicles only).
     * Returns null if no drivers available (shouldn't happen with proper pool management).
     */
    public Driver assignDriver(String vehicleId) {
        Driver driver = availableDrivers.poll();
        if (driver != null) {
            driver.assignToVehicle(vehicleId);
            assignedDrivers.put(vehicleId, driver);
        } else {
            System.err.println("WARNING: Driver pool exhausted! No driver available for vehicle " + vehicleId);
        }
        return driver;
    }

    /**
     * Return a driver to the pool when vehicle exits or crashes.
     */
    public void releaseDriver(String vehicleId) {
        Driver driver = assignedDrivers.remove(vehicleId);
        if (driver != null) {
            driver.releaseFromVehicle();
            availableDrivers.add(driver);  // Back to end of queue for fair cycling
            //System.out.println("Released driver back to pool (available: " + availableDrivers.size() + "/" + allDrivers.size() + ")");
        }
    }

    /**
     * Get the driver currently assigned to a vehicle.
     */
    public Driver getDriverForVehicle(String vehicleId) {
        return assignedDrivers.get(vehicleId);
    }

    /**
     * Called when a vehicle with this driver has an accident.
     * If driver is Educateable, they learn from the accident.
     */
    public void notifyAccident(String vehicleId) {
        Driver driver = assignedDrivers.get(vehicleId);
        if (driver instanceof Educateable) {
            ((Educateable) driver).learnFromAccident();
        }
    }

    public List<Driver> getAllDrivers() {
        return Collections.unmodifiableList(allDrivers);
    }

    /**
     * Get statistics about driver states - for debugging.
     */
    public String getStats() {
        int normalCount = 0;
        int recklessCount = 0;
        int educatedCount = 0;

        for (Driver driver : allDrivers) {
            if (driver instanceof RecklessDriverBehavior) {
                if (((RecklessDriverBehavior) driver).isEducated()) {
                    educatedCount++;
                } else {
                    recklessCount++;
                }
            } else {
                normalCount++;
            }
        }

        return String.format("Drivers: %d normal, %d reckless, %d educated | Available: %d, Assigned: %d",
                           normalCount, recklessCount, educatedCount,
                           availableDrivers.size(), assignedDrivers.size());
    }
}
