package traffic.simulation;

import traffic.controllers.TrafficLightController;
import traffic.vehicles.Vehicle;
import traffic.drivers.DriverPoolSnapshot;

import java.util.ArrayList;
import java.util.List;

public class SimulationData {
    private int totalCars;
    private int accidentCount;
    private double runTime;
    private TrafficLightController.Phase phase;
    private long randomSeed;
    private List<VehicleSpawnSnapshot> spawnSnapshots;
    private DriverPoolSnapshot driverPoolSnapshot;

    public SimulationData(int totalCars, TrafficLightController.Phase phase) {
        this.totalCars = totalCars;
        this.phase = phase;
        this.accidentCount = 0;
        this.runTime = 0;
        this.randomSeed = 0;
        this.spawnSnapshots = new ArrayList<>();
    }

    public void recordAccident() {
        accidentCount++;
    }

    public void updateRunTime(double deltaTime) {
        runTime += deltaTime;
    }

    public double getAccidentRate() {
        if (totalCars == 0) {
            return 0;
        }
        return ((double) accidentCount / totalCars) * 100;
    }

    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("Phase: ").append(phase == TrafficLightController.Phase.PHASE_1 ? "1" : "2").append("\n");
        sb.append("Total Cars: ").append(totalCars).append("\n");
        sb.append("Accidents: ").append(accidentCount).append("\n");
        sb.append("Accident Rate: ").append(String.format("%.2f", getAccidentRate())).append("%\n");
        sb.append("Run Time: ").append(String.format("%.1f", runTime)).append(" seconds\n");
        return sb.toString();
    }

    public int getTotalCars() {
        return totalCars;
    }

    public int getAccidentCount() {
        return accidentCount;
    }

    public double getRunTime() {
        return runTime;
    }

    public TrafficLightController.Phase getPhase() {
        return phase;
    }

    public String getPatternString() {
        return phase == TrafficLightController.Phase.PHASE_1 ? "{N,W,S,E}" : "{N,S,W,E}";
    }

    public String toCSVRow() {
        int phaseNum = phase == TrafficLightController.Phase.PHASE_1 ? 1 : 2;
        return String.format("%d,\"%s\",%d,%d,%.2f,%.1f\n",
                phaseNum, getPatternString(), totalCars, accidentCount, getAccidentRate(), runTime);
    }

    public String toJSON() {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("    \"pattern\": ").append(getPatternString().replace("{", "[").replace("}", "]")).append(",\n");
        json.append("    \"totalCars\": ").append(totalCars).append(",\n");
        json.append("    \"accidents\": ").append(accidentCount).append(",\n");
        json.append("    \"accidentRate\": ").append(String.format("%.2f", getAccidentRate())).append(",\n");
        json.append("    \"runTime\": ").append(String.format("%.1f", runTime)).append("\n");
        json.append("  }");
        return json.toString();
    }

    public void setTotalCars(int totalCars) {
        this.totalCars = totalCars;
    }

    public void setSpawnSnapshots(List<VehicleSpawnSnapshot> snapshots) {
        this.spawnSnapshots = new ArrayList<>(snapshots);
    }

    public void setDriverPoolSnapshot(DriverPoolSnapshot snapshot) {
        this.driverPoolSnapshot = snapshot;
    }

    public DriverPoolSnapshot getDriverPoolSnapshot() {
        return driverPoolSnapshot;
    }
}
