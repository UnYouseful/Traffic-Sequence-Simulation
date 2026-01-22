package traffic.simulation;

import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DataExporter {

    public static void exportToCSV(SimulationData phase1Data, SimulationData phase2Data, Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Simulation Data");
        fileChooser.setInitialFileName("traffic_simulation_" + getTimestamp() + ".csv");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            try (FileWriter writer = new FileWriter(file)) {
                // Write header
                writer.write("Phase,Pattern,Total_Cars,Accidents,Accident_Rate,Run_Time_Seconds\n");
                
                // Write Phase 1 data
                writer.write(phase1Data.toCSVRow());
                
                // Write Phase 2 data
                writer.write(phase2Data.toCSVRow());
                
                System.out.println("Data exported successfully to: " + file.getAbsolutePath());
            } catch (IOException e) {
                System.err.println("Error exporting to CSV: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    public static void exportToJSON(SimulationData phase1Data, SimulationData phase2Data, 
                                    String settingsMode, int settingsValue, Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Simulation Data");
        fileChooser.setInitialFileName("traffic_simulation_" + getTimestamp() + ".json");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("JSON Files", "*.json")
        );

        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            try (FileWriter writer = new FileWriter(file)) {
                StringBuilder json = new StringBuilder();
                json.append("{\n");
                json.append("  \"timestamp\": \"").append(LocalDateTime.now().format(
                        DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\",\n");
                json.append("  \"settings\": {\n");
                json.append("    \"mode\": \"").append(settingsMode).append("\",\n");
                json.append("    \"value\": ").append(settingsValue).append("\n");
                json.append("  },\n");
                json.append("  \"phase1\": ").append(phase1Data.toJSON()).append(",\n");
                json.append("  \"phase2\": ").append(phase2Data.toJSON()).append(",\n");
                json.append("  \"comparison\": {\n");
                
                // Determine winner
                String winner = phase1Data.getAccidentCount() > phase2Data.getAccidentCount() 
                        ? "Phase 2" : "Phase 1";
                double reduction = 0;
                if (phase1Data.getAccidentCount() > 0) {
                    reduction = ((double)(phase1Data.getAccidentCount() - phase2Data.getAccidentCount()) 
                            / phase1Data.getAccidentCount()) * 100;
                }
                
                json.append("    \"winner\": \"").append(winner).append("\",\n");
                json.append("    \"accidentReduction\": ").append(String.format("%.2f", reduction)).append("\n");
                json.append("  }\n");
                json.append("}\n");
                
                writer.write(json.toString());
                System.out.println("Data exported successfully to: " + file.getAbsolutePath());
            } catch (IOException e) {
                System.err.println("Error exporting to JSON: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private static String getTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    }
}
