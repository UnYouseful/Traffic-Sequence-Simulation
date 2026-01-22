package traffic.drivers;

/**
 * Reckless driver behavior - initially crosses red lights but can learn from accidents.
 * Before accident: crosses red lights, red bounding box
 * After accident: follows rules, green bounding box (educated)
 */
public class RecklessDriverBehavior extends Driver implements Educateable {
    private boolean educated;

    public RecklessDriverBehavior() {
        super(DriverType.RECKLESS);
        this.educated = false;
    }

    @Override
    public boolean canCrossRedLight() {
        // Once educated, reckless drivers no longer cross red lights
        return !educated;
    }

    @Override
    public BoundingBoxColor getBoundingBoxColor() {
        // Red box before education, green box after
        return educated ? BoundingBoxColor.GREEN : BoundingBoxColor.RED;
    }

    @Override
    public void learnFromAccident() {
        this.educated = true;
        System.out.println("Driver " + getId().substring(0, 8) +
                         " learned from accident - will no longer cross red lights");
    }

    @Override
    public boolean isEducated() {
        return educated;
    }
}
