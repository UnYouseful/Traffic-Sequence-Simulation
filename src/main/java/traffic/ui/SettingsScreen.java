package traffic.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import traffic.controllers.TrafficLightController;

/**
 * Modern settings screen with road-themed styling
 */
public class SettingsScreen {
    // Color scheme
    private static final String DARK_GREEN = "#2D5016";
    private static final String ROAD_YELLOW = "#FFD700";
    private static final String DARK_BG = "#1a1a1a";
    private static final String BRIGHT_GREEN = "#4CAF50";
    private static final String WHITE_TEXT = "#FFFFFF";
    private static final String GRAY_BG = "#2a2a2a";
    
    private Stage stage;
    private boolean useCarCount = false;
    private int settingsValue = 60;
    
    public interface SettingsCallback {
        void onStartPhase1(boolean useCarCount, int value);
    }
    
    public SettingsScreen(Stage stage) {
        this.stage = stage;
    }
    
    public void show(SettingsCallback callback) {
        VBox root = new VBox(30);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: " + DARK_BG + "; -fx-padding: 50;");
        
        // Title
        Label titleLabel = new Label("Traffic Simulation Setup");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 32));
        titleLabel.setStyle("-fx-text-fill: " + ROAD_YELLOW + ";");
        
        // Container for settings
        VBox settingsBox = new VBox(20);
        settingsBox.setAlignment(Pos.CENTER);
        settingsBox.setStyle(
            "-fx-background-color: " + GRAY_BG + ";" +
            "-fx-border-color: " + ROAD_YELLOW + ";" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 15;" +
            "-fx-background-radius: 15;" +
            "-fx-padding: 30;"
        );
        settingsBox.setMaxWidth(500);
        
        // Mode selection
        Label modeLabel = new Label("Simulation Mode:");
        modeLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        modeLabel.setStyle("-fx-text-fill: " + WHITE_TEXT + ";");
        
        ToggleGroup modeGroup = new ToggleGroup();
        
        RadioButton durationMode = new RadioButton("Limit by Duration (seconds)");
        durationMode.setToggleGroup(modeGroup);
        durationMode.setSelected(true);
        durationMode.setStyle("-fx-text-fill: " + WHITE_TEXT + "; -fx-font-size: 14;");
        
        RadioButton carCountMode = new RadioButton("Limit by Number of Cars");
        carCountMode.setToggleGroup(modeGroup);
        carCountMode.setStyle("-fx-text-fill: " + WHITE_TEXT + "; -fx-font-size: 14;");
        
        // Input field
        Label inputLabel = new Label("Duration (seconds):");
        inputLabel.setFont(Font.font("System", 14));
        inputLabel.setStyle("-fx-text-fill: " + BRIGHT_GREEN + ";");
        
        TextField inputField = new TextField("120");
        inputField.setStyle(
            "-fx-background-color: " + DARK_BG + ";" +
            "-fx-text-fill: " + WHITE_TEXT + ";" +
            "-fx-border-color: " + BRIGHT_GREEN + ";" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 10;" +
            "-fx-background-radius: 10;" +
            "-fx-padding: 10;" +
            "-fx-font-size: 16;"
        );
        inputField.setMaxWidth(200);
        
        // Update label when mode changes
        modeGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == durationMode) {
                inputLabel.setText("Duration (seconds):");
                inputField.setPromptText("e.g., 120");
                useCarCount = true;
            } else {
                inputLabel.setText("Number of Cars:");
                inputField.setPromptText("e.g., 100");
                useCarCount = true;
            }
        });
        
        // Start button
        Button startButton = createStyledButton("Start Phase 1 →");
        startButton.setOnAction(e -> {
            try {
                settingsValue = Integer.parseInt(inputField.getText());
                if (settingsValue <= 0) {
                    showError("Please enter a positive number");
                    return;
                }
                callback.onStartPhase1(useCarCount, settingsValue);
            } catch (NumberFormatException ex) {
                showError("Please enter a valid number");
            }
        });
        
        settingsBox.getChildren().addAll(
            modeLabel,
            durationMode,
            carCountMode,
            new Region() {{ setPrefHeight(10); }},
            inputLabel,
            inputField,
            new Region() {{ setPrefHeight(20); }},
            startButton
        );
        
        root.getChildren().addAll(titleLabel, settingsBox);
        
        Scene scene = new Scene(root, 800, 600);
        stage.setScene(scene);
        stage.setTitle("Traffic Simulation");
        stage.show();
    }
    
    public static Button createStyledButton(String text) {
        Button button = new Button(text);
        String normalStyle = 
            "-fx-background-color: linear-gradient(to bottom, #FFD700, #FFA500);" +
            "-fx-text-fill: #1a1a1a;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 16;" +
            "-fx-background-radius: 25;" +
            "-fx-padding: 12 30;" +
            "-fx-cursor: hand;";
        
        String hoverStyle =
            "-fx-background-color: linear-gradient(to bottom, #FFED4E, #FFB84D);" +
            "-fx-text-fill: #1a1a1a;" +
            "-fx-font-weight: bold;" +
            "-fx-font-size: 16;" +
            "-fx-background-radius: 25;" +
            "-fx-padding: 12 30;" +
            "-fx-cursor: hand;";
        
        button.setStyle(normalStyle);
        button.setOnMouseEntered(e -> button.setStyle(hoverStyle));
        button.setOnMouseExited(e -> button.setStyle(normalStyle));
        
        return button;
    }
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
