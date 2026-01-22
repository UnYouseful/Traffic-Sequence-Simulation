package traffic.vehicles;

import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import java.util.Random;

public class Ambulance extends Vehicle {

    public Ambulance(double x, double y, Lane lane, int trafficLightNumber, Random random) {
        super(x, y, Color.WHITE, VehicleType.AMBULANCE, lane, trafficLightNumber, random);
        this.imagePath = "/images/cars/sprites/ambulance.png";
        // Ambulance dimensions
        this.width = 30;
        this.height = 50;
    }

    @Override
    public boolean canCrossRedLight() {
        return true;
    }
}
