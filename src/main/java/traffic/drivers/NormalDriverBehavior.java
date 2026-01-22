package traffic.drivers;

/**
 * Normal driver behavior - follows all traffic rules.
 * Never crosses red lights and displays a blue bounding box.
 */
public class NormalDriverBehavior extends Driver {

    public NormalDriverBehavior() {
        super(DriverType.NORMAL);
    }

    @Override
    public boolean canCrossRedLight() {
        return false;  // Normal drivers never cross red lights
    }

    @Override
    public BoundingBoxColor getBoundingBoxColor() {
        return BoundingBoxColor.BLUE;
    }
}
