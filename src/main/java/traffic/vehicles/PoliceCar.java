package traffic.vehicles;

import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import java.util.Random;

public class PoliceCar extends Vehicle {

    public PoliceCar(double x, double y, Lane lane, int trafficLightNumber, Random random) {
        super(x, y, Color.BLUE, VehicleType.POLICE, lane, trafficLightNumber, random);
        this.imagePath = "/images/cars/sprites/police_car.png";
        // Police car dimensions
        this.width = 28;
        this.height = 48;
    }

    @Override
    public boolean canCrossRedLight() {
        return true;
    }
}
