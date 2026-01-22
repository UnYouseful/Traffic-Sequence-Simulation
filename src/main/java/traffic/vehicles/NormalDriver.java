package traffic.vehicles;

import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import java.util.Random;

public class NormalDriver extends Vehicle {

    private static final String[] CAR_SPRITES = {
        "/images/cars/sprites/car_black_saloon.png",
        "/images/cars/sprites/race_car_blue.png",
        "/images/cars/sprites/race_car_white.png",
        "/images/cars/sprites/taxi.png",
        "/images/cars/sprites/mini_van.png",
        "/images/cars/sprites/limousine.png"
    };

    public NormalDriver(double x, double y, Color color, Lane lane, int trafficLightNumber, Random random) {
        super(x, y, color, VehicleType.NORMAL, lane, trafficLightNumber, random);

        // Randomly select a car sprite using the provided random generator
        this.imagePath = CAR_SPRITES[random.nextInt(CAR_SPRITES.length)];
        // Normal car dimensions
        this.width = 28;
        this.height = 48;
    }

    // Constructor for replay mode with specific imagePath
    public NormalDriver(double x, double y, Color color, Lane lane, int trafficLightNumber, String imagePath) {
        super(x, y, color, VehicleType.NORMAL, lane, trafficLightNumber, new Random());

        // Use the provided imagePath instead of random selection
        this.imagePath = imagePath;
        // Normal car dimensions
        this.width = 28;
        this.height = 48;
    }
}
