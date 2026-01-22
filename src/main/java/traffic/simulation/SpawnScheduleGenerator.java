package traffic.simulation;

import javafx.scene.paint.Color;
import traffic.vehicles.*;
import traffic.drivers.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pre-generates a complete spawn schedule for testing.
 * This ensures Phase 1 and Phase 2 use identical vehicles.
 */
public class SpawnScheduleGenerator {

    /**
     * Generate a complete spawn schedule based on car count mode
     */
    public static List<VehicleSpawnSnapshot> generateScheduleByCarCount(int totalCars, long seed) {
        Random random = new Random(seed);
        List<VehicleSpawnSnapshot> schedule = new ArrayList<>();

        double currentTime = 0.0;
        double spawnInterval = 1.2;

        for (int i = 0; i < totalCars; i++) {
            int lightNum = random.nextInt(4) + 1;
            Vehicle.Lane lane = getRandomLane(random);
            Color color = getRandomColor(random);
            Vehicle.VehicleType type = getRandomVehicleType(random);

            Vehicle tempVehicle = createVehicle(type, color, lane, lightNum, random);

            VehicleSpawnSnapshot snapshot = new VehicleSpawnSnapshot(tempVehicle, currentTime);
            schedule.add(snapshot);

            currentTime += spawnInterval;
        }

        return schedule;
    }

    /**
     * Generate a complete spawn schedule based on duration mode
     */
    public static List<VehicleSpawnSnapshot> generateScheduleByDuration(double durationSeconds, long seed) {
        Random random = new Random(seed);
        List<VehicleSpawnSnapshot> schedule = new ArrayList<>();

        double currentTime = 0.0;
        double spawnInterval = 1.2;

        while (currentTime < durationSeconds) {
            int lightNum = random.nextInt(4) + 1;
            Vehicle.Lane lane = getRandomLane(random);
            Color color = getRandomColor(random);
            Vehicle.VehicleType type = getRandomVehicleType(random);

            Vehicle tempVehicle = createVehicle(type, color, lane, lightNum, random);

            VehicleSpawnSnapshot snapshot = new VehicleSpawnSnapshot(tempVehicle, currentTime);
            schedule.add(snapshot);

            currentTime += spawnInterval;
        }

        return schedule;
    }

    private static Vehicle.Lane getRandomLane(Random random) {
        int rand = random.nextInt(3);
        return switch (rand) {
            case 0 -> Vehicle.Lane.LANE_1;
            case 1 -> Vehicle.Lane.LANE_2;
            default -> Vehicle.Lane.LANE_3;
        };
    }

    private static Color getRandomColor(Random random) {
        Color[] colors = {
                Color.RED, Color.BLUE, Color.GREEN, Color.YELLOW,
                Color.ORANGE, Color.PURPLE, Color.PINK, Color.BROWN
        };
        return colors[random.nextInt(colors.length)];
    }

    private static Vehicle.VehicleType getRandomVehicleType(Random random) {
        double rand = random.nextDouble();
        if (rand < 0.90) {
            return Vehicle.VehicleType.NORMAL;
        } else if (rand < 0.9333) {
            return Vehicle.VehicleType.FIRETRUCK;
        } else if (rand < 0.9666) {
            return Vehicle.VehicleType.AMBULANCE;
        } else {
            return Vehicle.VehicleType.POLICE;
        }
    }

    private static Vehicle createVehicle(Vehicle.VehicleType type, Color color,
                                         Vehicle.Lane lane, int lightNum, Random random) {
        return switch (type) {
            case NORMAL, RECKLESS -> new NormalDriver(0, 0, color, lane, lightNum, random);
            case FIRETRUCK -> new Firetruck(0, 0, lane, lightNum, random);
            case AMBULANCE -> new Ambulance(0, 0, lane, lightNum, random);
            case POLICE -> new PoliceCar(0, 0, lane, lightNum, random);
        };
    }
}
