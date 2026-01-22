package traffic.drivers;

import java.util.*;

/**
 * Captures the complete state of a DriverPool for Phase 2 replay.
 * Saves driver IDs, types, and education states to ensure identical replay.
 */
public class DriverPoolSnapshot {
    private final Map<String, DriverSnapshot> driverStates;

    /**
     * Inner class to capture individual driver state.
     */
    public static class DriverSnapshot {
        public final String id;
        public final Driver.DriverType type;
        public final boolean isEducated;

        public DriverSnapshot(Driver driver) {
            this.id = driver.getId();
            this.type = driver.getType();
            this.isEducated = driver instanceof Educateable && ((Educateable) driver).isEducated();
        }

        /**
         * Recreate a driver from this snapshot with the exact same ID and state.
         */
        public Driver recreate() {
            Driver driver;
            if (type == Driver.DriverType.NORMAL) {
                driver = new NormalDriverBehavior();
            } else {
                RecklessDriverBehavior reckless = new RecklessDriverBehavior();
                if (isEducated) {
                    reckless.learnFromAccident();  // Restore educated state
                }
                driver = reckless;
            }

            // Restore the exact ID from Phase 1
            driver.setId(id);

            return driver;
        }
    }

    /**
     * Create a snapshot of the entire driver pool.
     */
    public DriverPoolSnapshot(DriverPool pool) {
        this.driverStates = new HashMap<>();
        for (Driver driver : pool.getAllDrivers()) {
            driverStates.put(driver.getId(), new DriverSnapshot(driver));
        }
        System.out.println("DriverPoolSnapshot created with " + driverStates.size() + " drivers");
    }

    /**
     * Build a map of driverId to Driver for easy lookup during replay.
     * Note: This creates new Driver objects but doesn't return a full DriverPool.
     */
    public Map<String, Driver> buildDriverMap() {
        Map<String, Driver> driverMap = new HashMap<>();
        for (DriverSnapshot snapshot : driverStates.values()) {
            Driver driver = snapshot.recreate();
            driverMap.put(driver.getId(), driver);
        }
        System.out.println("Driver map created with " + driverMap.size() + " drivers from snapshot");
        return driverMap;
    }

    /**
     * Get the snapshot for a specific driver ID.
     */
    public DriverSnapshot getDriverSnapshot(String driverId) {
        return driverStates.get(driverId);
    }

    public int getDriverCount() {
        return driverStates.size();
    }
}
