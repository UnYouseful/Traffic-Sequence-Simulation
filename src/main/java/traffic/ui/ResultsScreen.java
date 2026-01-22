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
 * Results screen shown after Phase 1 completes
 */
public class ResultsScreen {
    private static final String DARK_GREEN = "#2D5016";
    private static final String ROAD_YELLOW = "#FFD700";
    private static final String DARK_BG = "#1a1a1a";
    private static final String BRIGHT_GREEN = "#4CAF50";
    private static final String WHITE_TEXT = "#FFFFFF";
    private static final String GRAY_BG = "#2a2a2a";

    private Stage stage;

    public interface ResultsCallback {
        void onProceedToPhase2();
    }

    public ResultsScreen(Stage stage) {
        this.stage = stage;
    }

    public void show(SimulationData phase1Data, ResultsCallback callback) {
        VBox root = new VBox(30);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: " + DARK_BG + "; -fx-padding: 50;");

        Label title = new Label("Phase 1 Complete!");
        title.setFont(Font.font("System", FontWeight.BOLD, 36));
        title.setStyle("-fx-text-fill: " + BRIGHT_GREEN + ";");

        VBox resultsBox = new VBox(15);
        resultsBox.setAlignment(Pos.CENTER_LEFT);
        resultsBox.setStyle(
                "-fx-background-color: " + GRAY_BG + ";" +
                        "-fx-border-color: " + ROAD_YELLOW + ";" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 15;" +
                        "-fx-background-radius: 15;" +
                        "-fx-padding: 30;"
        );
        resultsBox.setMaxWidth(500);

        Label patternLabel = new Label("Pattern: {N,W,S,E}");
        patternLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        patternLabel.setStyle("-fx-text-fill: " + ROAD_YELLOW + ";");

        double accidentRate = phase1Data.getTotalCars() > 0
                ? ((double) phase1Data.getAccidentCount() / phase1Data.getTotalCars()) * 100
                : 0;

        Label statsText = new Label(String.format(
                "Total Cars: %d\n" +
                        "Accidents: %d\n" +
                        "Accident Rate: %.2f%%\n" +
                        "Run Time: %.1f seconds",
                phase1Data.getTotalCars(),
                phase1Data.getAccidentCount(),
                accidentRate,
                phase1Data.getRunTime()
        ));
        statsText.setFont(Font.font("Monospaced", 16));
        statsText.setStyle("-fx-text-fill: " + WHITE_TEXT + ";");

        resultsBox.getChildren().addAll(patternLabel, new Separator(), statsText);

        Button proceedButton = SettingsScreen.createStyledButton("Proceed to Phase 2 →");
        proceedButton.setOnAction(e -> callback.onProceedToPhase2());

        root.getChildren().addAll(title, resultsBox, proceedButton);

        Scene scene = new Scene(root, 800, 600);
        stage.setScene(scene);
    }
}
