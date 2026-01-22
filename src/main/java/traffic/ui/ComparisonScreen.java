package traffic.ui;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import traffic.simulation.SimulationData;

/**
 * Comparison screen showing Phase 1 vs Phase 2 results
 */
public class ComparisonScreen {
    private static final String DARK_GREEN = "#2D5016";
    private static final String ROAD_YELLOW = "#FFD700";
    private static final String DARK_BG = "#1a1a1a";
    private static final String BRIGHT_GREEN = "#4CAF50";
    private static final String WHITE_TEXT = "#FFFFFF";
    private static final String GRAY_BG = "#2a2a2a";
    private static final String DRAW_YELLOW = "#FFD700";

    private Stage stage;

    public interface ComparisonCallback {
        void onNewSimulation();
    }

    public ComparisonScreen(Stage stage) {
        this.stage = stage;
    }

    public void show(SimulationData phase1Data, SimulationData phase2Data,
                     boolean useCarCount, int settingsValue, ComparisonCallback callback) {
        VBox root = new VBox(30);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: " + DARK_BG + "; -fx-padding: 50;");

        Label title = new Label("Simulation Comparison");
        title.setFont(Font.font("System", FontWeight.BOLD, 36));
        title.setStyle("-fx-text-fill: " + ROAD_YELLOW + ";");

        double phase1Rate = phase1Data.getTotalCars() > 0
                ? ((double) phase1Data.getAccidentCount() / phase1Data.getTotalCars()) * 100
                : 0;
        double phase2Rate = phase2Data.getTotalCars() > 0
                ? ((double) phase2Data.getAccidentCount() / phase2Data.getTotalCars()) * 100
                : 0;

        boolean isDraw = Math.abs(phase1Rate - phase2Rate) < 0.001; // Floating point comparison
        boolean phase1Wins = !isDraw && phase1Rate < phase2Rate;
        boolean phase2Wins = !isDraw && phase2Rate < phase1Rate;

        // Comparison cards
        HBox comparisonBox = new HBox(30);
        comparisonBox.setAlignment(Pos.CENTER);

        VBox phase1Card = createPhaseCard("Phase 1", "{N,W,S,E}", phase1Data, phase1Rate, phase1Wins, isDraw);
        VBox phase2Card = createPhaseCard("Phase 2", "{N,S,W,E}", phase2Data, phase2Rate, phase2Wins, isDraw);

        comparisonBox.getChildren().addAll(phase1Card, phase2Card);

        Label conclusion;
        if (isDraw) {
            conclusion = new Label("Conclusion: DRAW - Both phases have the same accident rate!");
            conclusion.setStyle("-fx-text-fill: " + DRAW_YELLOW + ";");
        } else {
            String winner = phase1Wins ? "Phase 1" : "Phase 2";
            double reduction = Math.abs(phase1Rate - phase2Rate);
            conclusion = new Label(String.format(
                    "Conclusion: %s had a lower accident rate (%.2f%% vs %.2f%%, difference: %.2f%%)",
                    winner,
                    phase1Wins ? phase1Rate : phase2Rate,
                    phase1Wins ? phase2Rate : phase1Rate,
                    reduction
            ));
            conclusion.setStyle("-fx-text-fill: " + BRIGHT_GREEN + ";");
        }
        conclusion.setFont(Font.font("System", FontWeight.BOLD, 18));

        // Buttons - Removed export buttons, only New Simulation remains
        HBox buttonBox = new HBox(20);
        buttonBox.setAlignment(Pos.CENTER);

        Button newSimButton = SettingsScreen.createStyledButton("New Simulation");
        newSimButton.setOnAction(e -> callback.onNewSimulation());

        buttonBox.getChildren().addAll(newSimButton);

        root.getChildren().addAll(title, comparisonBox, conclusion, buttonBox);

        Scene scene = new Scene(root, 1200, 700);
        stage.setScene(scene);
    }

    private VBox createPhaseCard(String phaseName, String pattern, SimulationData data,
                                 double accidentRate, boolean isWinner, boolean isDraw) {
        VBox card = new VBox(15);
        card.setAlignment(Pos.CENTER_LEFT);

        String borderColor;
        String borderWidth;
        String labelColor;
        String labelSuffix;

        if (isDraw) {
            borderColor = DRAW_YELLOW;
            borderWidth = "4";
            labelColor = DRAW_YELLOW;
            labelSuffix = " (DRAW)";
        } else if (isWinner) {
            borderColor = BRIGHT_GREEN;
            borderWidth = "4";
            labelColor = BRIGHT_GREEN;
            labelSuffix = " (Winner)";
        } else {
            borderColor = ROAD_YELLOW;
            borderWidth = "2";
            labelColor = ROAD_YELLOW;
            labelSuffix = "";
        }

        card.setStyle(
                "-fx-background-color: " + GRAY_BG + ";" +
                        "-fx-border-color: " + borderColor + ";" +
                        "-fx-border-width: " + borderWidth + ";" +
                        "-fx-border-radius: 15;" +
                        "-fx-background-radius: 15;" +
                        "-fx-padding: 25;"
        );
        card.setMinWidth(300);

        Label nameLabel = new Label(phaseName + labelSuffix);
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        nameLabel.setStyle("-fx-text-fill: " + labelColor + ";");

        if (isDraw) {
            Label drawLabel = new Label("DRAW");
            drawLabel.setFont(Font.font("System", FontWeight.BOLD, 32));
            drawLabel.setStyle("-fx-text-fill: " + DRAW_YELLOW + ";");
            card.getChildren().add(drawLabel);
        }

        Label patternLabel = new Label(pattern);
        patternLabel.setFont(Font.font("System", 16));
        patternLabel.setStyle("-fx-text-fill: " + WHITE_TEXT + ";");

        Label statsLabel = new Label(String.format(
                "Cars: %d\nAccidents: %d\nAccident Rate: %.2f%%\nTime: %.1fs",
                data.getTotalCars(),
                data.getAccidentCount(),
                accidentRate,
                data.getRunTime()
        ));
        statsLabel.setFont(Font.font("Monospaced", 14));
        statsLabel.setStyle("-fx-text-fill: " + WHITE_TEXT + ";");

        card.getChildren().addAll(nameLabel, patternLabel, new Separator(), statsLabel);

        return card;
    }
}
