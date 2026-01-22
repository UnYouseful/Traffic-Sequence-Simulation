package traffic.vehicles;

import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import java.util.Random;

public class RecklessDriver extends NormalDriver {

    private static final String[] RECKLESS_SPRITES = {
            "/images/cars/sprites/truck_red_small.png",
            "/images/cars/sprites/truck_blue_small.png",
            "/images/cars/sprites/truck_green_small.png",
            "/images/cars/sprites/race_car_red.png",
    };

    public RecklessDriver(double x, double y, Color color, Lane lane, int trafficLightNumber, Random random) {
        super(x, y, color, lane, trafficLightNumber, random);
        this.type = VehicleType.RECKLESS;

        // Use truck sprites for reckless drivers using the provided random generator
        this.imagePath = RECKLESS_SPRITES[random.nextInt(RECKLESS_SPRITES.length)];
        // Trucks are taller vehicles
        this.width = 30;  // Width when horizontal
        this.height = 50; // Height when horizontal (we'll rotate for orientation)
    }

    // Constructor for replay mode with specific imagePath
    public RecklessDriver(double x, double y, Color color, Lane lane, int trafficLightNumber, String imagePath) {
        super(x, y, color, lane, trafficLightNumber, new Random());
        this.type = VehicleType.RECKLESS;

        // Use the provided imagePath instead of random selection
        this.imagePath = imagePath;
        // Trucks are taller vehicles
        this.width = 30;  // Width when horizontal
        this.height = 50; // Height when horizontal (we'll rotate for orientation)
    }
}
