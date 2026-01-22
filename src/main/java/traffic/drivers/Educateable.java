package traffic.drivers;

/**
 * Interface for drivers who can learn from accidents.
 * Reckless drivers implement this interface to become educated after crashes.
 */
public interface Educateable {
    /**
     * Called when the driver is involved in an accident.
     * Allows the driver to learn from the experience and change their behavior.
     */
    void learnFromAccident();

    /**
     * Returns true if this driver has been educated through an accident.
     * @return true if educated, false otherwise
     */
    boolean isEducated();
}
