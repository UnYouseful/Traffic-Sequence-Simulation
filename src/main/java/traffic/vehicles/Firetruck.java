package traffic.vehicles;

import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import java.util.Random;

public class Firetruck extends Vehicle {

    public Firetruck(double x, double y, Lane lane, int trafficLightNumber, Random random) {
        super(x, y, Color.RED, VehicleType.FIRETRUCK, lane, trafficLightNumber, random);
        this.imagePath = "/images/cars/sprites/fire_truck.png";
        // Fire trucks are tall vehicles
        this.width = 32;
        this.height = 55;
    }

    @Override
    public boolean canCrossRedLight() {
        return true;
    }
}
