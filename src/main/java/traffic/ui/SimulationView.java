package traffic.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import traffic.TrafficSimulation;
import traffic.controllers.TrafficLight;
import traffic.controllers.TrafficLightController;
import traffic.simulation.BoundingBox;
import traffic.simulation.SimulationData;
import traffic.simulation.VehicleSpawnSnapshot;
import traffic.simulation.SpawnScheduleGenerator;
import traffic.simulation.VehicleSpawner;
import traffic.vehicles.Vehicle;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static javafx.scene.shape.ArcType.OPEN;


public class SimulationView {
    private Stage stage;
    private Canvas canvas;
    private GraphicsContext gc;
    private TrafficSimulation simulation;
    private AnimationTimer animationTimer;
    private long lastUpdate;

    private Label statsLabel;
    private Label phaseLabel;
    private Button restartButton;
    private MenuBar menuBar;
    private TrafficLightController.Phase currentPhase;
    private int currentNumCars;
    private double currentDuration;
    private double simulationSpeed = 1.0;

    private SimulationData phase1Data = null;
    private SimulationData phase2Data = null;
    private boolean useCarCount = false;
    private int settingsValue = 60;
    private long simulationSeed;
    private List<VehicleSpawnSnapshot> preGeneratedSpawns;

    private Map<String, Image> imageCache;

    private boolean showAwarenessCircle = false;
    private boolean showRedSector = false;
    private boolean showBoundingBox = true;
    private boolean showTurnArrows = false;
    private boolean showUTurnLines = false;
    private boolean showLeftTurnLines = false;
    private boolean showStraightLines = false;
    private boolean showRightTurnLines = false;
    private boolean showLaneMarkings = true;
    private boolean showCrosswalk = false;

    private boolean isPaused = false;

    private static final double CANVAS_WIDTH = 1000;
    private static final double CANVAS_HEIGHT = 1000;

    private long flashTimer = 0;

    private Set<String> spawnedVehicleIds = new HashSet<>();
    private int spawnedCarsSoFar = 0;

    public SimulationView(Stage stage) {
        this.stage = stage;
        this.lastUpdate = System.nanoTime();
        this.imageCache = new HashMap<>();
    }

    public void showSettings() {
        SettingsScreen settingsScreen = new SettingsScreen(stage);
        settingsScreen.show((useCarCount, value) -> {
            this.useCarCount = useCarCount;
            this.settingsValue = value;
            startPhase1();
        });
    }

    private void startPhase1() {
        simulationSeed = System.currentTimeMillis();

        if (useCarCount) {
            preGeneratedSpawns = SpawnScheduleGenerator.generateScheduleByCarCount(settingsValue, simulationSeed);
            simulation = new TrafficSimulation(TrafficLightController.Phase.PHASE_1,
                    preGeneratedSpawns,
                    TrafficSimulation.SimulationMode.CAR_COUNT);
        } else {
            preGeneratedSpawns = SpawnScheduleGenerator.generateScheduleByDuration(settingsValue, simulationSeed);
            simulation = new TrafficSimulation(TrafficLightController.Phase.PHASE_1,
                    preGeneratedSpawns,
                    settingsValue);
        }

        System.out.printf("PRE-GENERATED %d vehicles for both phases\n", preGeneratedSpawns.size());

        currentPhase = TrafficLightController.Phase.PHASE_1;

        spawnedVehicleIds.clear();
        spawnedCarsSoFar = 0;

        startSimulationView(TrafficLightController.Phase.PHASE_1);
    }

    private void startPhase2() {
        if (preGeneratedSpawns != null && !preGeneratedSpawns.isEmpty()) {
            if (useCarCount) {
                simulation = new TrafficSimulation(TrafficLightController.Phase.PHASE_2,
                        preGeneratedSpawns,
                        TrafficSimulation.SimulationMode.CAR_COUNT);
            } else {
                simulation = new TrafficSimulation(TrafficLightController.Phase.PHASE_2,
                        preGeneratedSpawns,
                        settingsValue);
            }

            System.out.printf("REUSING %d pre-generated vehicles for Phase 2\n", preGeneratedSpawns.size());
        } else {
            throw new IllegalStateException("No pre-generated spawns available for Phase 2");
        }

        currentPhase = TrafficLightController.Phase.PHASE_2;

        spawnedVehicleIds.clear();
        spawnedCarsSoFar = 0;

        startSimulationView(TrafficLightController.Phase.PHASE_2);
    }

    private void startSimulationView(TrafficLightController.Phase phase) {
        stopAnimationLoop();

        Scene currentScene = stage.getScene();
        BorderPane mainRoot = new BorderPane();

        createMenuBar();
        mainRoot.setTop(menuBar);

        canvas = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
        gc = canvas.getGraphicsContext2D();
        mainRoot.setCenter(canvas);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: #e0e0e0;");

        VBox statsPanel = new VBox(10);
        statsPanel.setStyle("-fx-padding: 10; -fx-background-color: #e0e0e0;");
        statsPanel.setPrefWidth(280);

        Label timeControlLabel = new Label("Time Controls");
        timeControlLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        timeControlLabel.setStyle("-fx-text-fill: #0066cc;");

        HBox timeButtonBox = new HBox(5);
        Button playPauseButton = new Button(isPaused ? "▶ Play" : "⏸ Pause");
        playPauseButton.setStyle("-fx-font-size: 12; -fx-padding: 5 10;");
        playPauseButton.setOnAction(e -> {
            isPaused = !isPaused;
            playPauseButton.setText(isPaused ? "▶ Play" : "⏸ Pause");
        });

        Label speedLabel = new Label("Speed: 1.0x");
        speedLabel.setFont(Font.font("Arial", 12));
        Slider speedSlider = new Slider(0.25, 20.0, 1.0);
        speedSlider.setShowTickMarks(true);
        speedSlider.setShowTickLabels(true);
        speedSlider.setMajorTickUnit(0.5);
        speedSlider.setBlockIncrement(0.25);
        speedSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            simulationSpeed = newVal.doubleValue();
            speedLabel.setText(String.format("Speed: %.2fx", simulationSpeed));
        });

        timeButtonBox.getChildren().addAll(playPauseButton);

        Label statsTitle = new Label("Statistics");
        statsTitle.setFont(Font.font("Arial", FontWeight.BOLD, 16));

        phaseLabel = new Label("Phase: " + (phase == TrafficLightController.Phase.PHASE_1 ? "1 {N,W,S,E}" : "2 {N,S,W,E}"));
        phaseLabel.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        phaseLabel.setStyle("-fx-text-fill: #0066cc;");

        statsLabel = new Label();
        statsLabel.setFont(Font.font("Arial", 11));

        restartButton = new Button("Restart Simulation");
        restartButton.setStyle("-fx-font-size: 13; -fx-padding: 8 16;");
        restartButton.setMaxWidth(Double.MAX_VALUE);
        restartButton.setOnAction(e -> restartSimulation());

        Label vehicleVisLabel = new Label("Vehicle Visualization");
        vehicleVisLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        vehicleVisLabel.setStyle("-fx-padding: 10 0 5 0;");

        CheckBox awarenessCircleCheck = new CheckBox("Awareness Circle");
        awarenessCircleCheck.setSelected(showAwarenessCircle);
        awarenessCircleCheck.setOnAction(e -> showAwarenessCircle = awarenessCircleCheck.isSelected());

        CheckBox redSectorCheck = new CheckBox("Detection Sector");
        redSectorCheck.setSelected(showRedSector);
        redSectorCheck.setOnAction(e -> showRedSector = redSectorCheck.isSelected());

        CheckBox boundingBoxCheck = new CheckBox("Bounding Box");
        boundingBoxCheck.setSelected(showBoundingBox);
        boundingBoxCheck.setOnAction(e -> showBoundingBox = boundingBoxCheck.isSelected());

        CheckBox turnArrowsCheck = new CheckBox("Turn Arrows");
        turnArrowsCheck.setSelected(showTurnArrows);
        turnArrowsCheck.setOnAction(e -> showTurnArrows = turnArrowsCheck.isSelected());

        Label lineVisLabel = new Label("Road Line Visualization");
        lineVisLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        lineVisLabel.setStyle("-fx-padding: 10 0 5 0;");

        CheckBox laneMarkingsCheck = new CheckBox("Lane Markings");
        laneMarkingsCheck.setSelected(showLaneMarkings);
        laneMarkingsCheck.setOnAction(e -> showLaneMarkings = laneMarkingsCheck.isSelected());

        CheckBox crosswalkCheck = new CheckBox("Crosswalk");
        crosswalkCheck.setSelected(showCrosswalk);
        crosswalkCheck.setOnAction(e -> showCrosswalk = crosswalkCheck.isSelected());

        CheckBox uTurnLinesCheck = new CheckBox("U-Turn Paths");
        uTurnLinesCheck.setSelected(showUTurnLines);
        uTurnLinesCheck.setOnAction(e -> showUTurnLines = uTurnLinesCheck.isSelected());

        CheckBox leftTurnLinesCheck = new CheckBox("Left Turn Paths");
        leftTurnLinesCheck.setSelected(showLeftTurnLines);
        leftTurnLinesCheck.setOnAction(e -> showLeftTurnLines = leftTurnLinesCheck.isSelected());

        CheckBox straightLinesCheck = new CheckBox("Straight Paths");
        straightLinesCheck.setSelected(showStraightLines);
        straightLinesCheck.setOnAction(e -> showStraightLines = straightLinesCheck.isSelected());

        CheckBox rightTurnLinesCheck = new CheckBox("Right Turn Paths");
        rightTurnLinesCheck.setSelected(showRightTurnLines);
        rightTurnLinesCheck.setOnAction(e -> showRightTurnLines = rightTurnLinesCheck.isSelected());

        HBox quickToggleBox = new HBox(5);
        Button showAllButton = new Button("Show All");
        showAllButton.setStyle("-fx-font-size: 11; -fx-padding: 4 8;");
        showAllButton.setOnAction(e -> {
            showAwarenessCircle = true;
            showRedSector = true;
            showBoundingBox = true;
            showTurnArrows = true;
            showUTurnLines = true;
            showLeftTurnLines = true;
            showStraightLines = true;
            showRightTurnLines = true;
            showLaneMarkings = true;
            showCrosswalk = true;
            awarenessCircleCheck.setSelected(true);
            redSectorCheck.setSelected(true);
            boundingBoxCheck.setSelected(true);
            turnArrowsCheck.setSelected(true);
            uTurnLinesCheck.setSelected(true);
            leftTurnLinesCheck.setSelected(true);
            straightLinesCheck.setSelected(true);
            rightTurnLinesCheck.setSelected(true);
            laneMarkingsCheck.setSelected(true);
            crosswalkCheck.setSelected(true);
        });

        Button hideAllButton = new Button("Hide All");
        hideAllButton.setStyle("-fx-font-size: 11; -fx-padding: 4 8;");
        hideAllButton.setOnAction(e -> {
            showAwarenessCircle = false;
            showRedSector = false;
            showBoundingBox = false;
            showTurnArrows = false;
            showUTurnLines = false;
            showLeftTurnLines = false;
            showStraightLines = false;
            showRightTurnLines = false;
            showLaneMarkings = false;
            showCrosswalk = false;
            awarenessCircleCheck.setSelected(false);
            redSectorCheck.setSelected(false);
            boundingBoxCheck.setSelected(false);
            turnArrowsCheck.setSelected(false);
            uTurnLinesCheck.setSelected(false);
            leftTurnLinesCheck.setSelected(false);
            straightLinesCheck.setSelected(false);
            rightTurnLinesCheck.setSelected(false);
            laneMarkingsCheck.setSelected(false);
            crosswalkCheck.setSelected(false);
        });

        quickToggleBox.getChildren().addAll(showAllButton, hideAllButton);

        statsPanel.getChildren().addAll(
                timeControlLabel, timeButtonBox, speedLabel, speedSlider,
                new Separator(),
                statsTitle, phaseLabel, new Separator(),
                statsLabel,
                new Separator(),
                restartButton,
                new Separator(),
                vehicleVisLabel, awarenessCircleCheck, redSectorCheck, boundingBoxCheck, turnArrowsCheck,
                new Separator(),
                lineVisLabel, laneMarkingsCheck, crosswalkCheck, uTurnLinesCheck, leftTurnLinesCheck, straightLinesCheck, rightTurnLinesCheck,
                new Separator(),
                quickToggleBox
        );

        scrollPane.setContent(statsPanel);
        mainRoot.setRight(scrollPane);

        currentScene.setRoot(mainRoot);
        stage.setFullScreen(true);
        stage.setFullScreenExitHint("Press ESC to exit fullscreen");

        startAnimationLoop();
    }

    private void createMenuBar() {
        menuBar = new MenuBar();

        Menu menu = new Menu("Navigation");

        MenuItem mainMenuItem = new MenuItem("Main Menu");
        mainMenuItem.setOnAction(e -> {
            stopAnimationLoop();
            showSettings();
        });

        MenuItem compareItem = new MenuItem("View Comparison");
        compareItem.setOnAction(e -> {
            if (phase1Data != null && phase2Data != null) {
                stopAnimationLoop();
                ComparisonScreen comparisonScreen = new ComparisonScreen(stage);
                comparisonScreen.show(phase1Data, phase2Data, useCarCount, settingsValue, () -> {
                    phase1Data = null;
                    phase2Data = null;
                    showSettings();
                });
            }
        });

        menu.getItems().addAll(mainMenuItem, new SeparatorMenuItem(), compareItem);
        menuBar.getMenus().add(menu);
    }

    private void startAnimationLoop() {
        lastUpdate = System.nanoTime();

        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                double deltaTime = (now - lastUpdate) / 1_000_000_000.0;
                lastUpdate = now;

                if (!isPaused) {
                    simulation.update(deltaTime * simulationSpeed);
                }

                draw();
                updateStats();

                if (!simulation.isRunning()) {
                    stop();
                    onSimulationComplete();
                }
            }
        };

        animationTimer.start();
    }

    private void onSimulationComplete() {
        if (currentPhase == TrafficLightController.Phase.PHASE_1) {
            phase1Data = simulation.getData();
            ResultsScreen resultsScreen = new ResultsScreen(stage);
            resultsScreen.show(phase1Data, () -> startPhase2());
        } else {
            phase2Data = simulation.getData();
            ComparisonScreen comparisonScreen = new ComparisonScreen(stage);
            comparisonScreen.show(phase1Data, phase2Data, useCarCount, settingsValue, () -> {
                phase1Data = null;
                phase2Data = null;
                showSettings();
            });
        }
    }

    private void stopAnimationLoop() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
    }

    private void draw() {
        flashTimer++;

        gc.setFill(Color.LIGHTGREEN);
        gc.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        drawRoads();
        drawIntersection();
        drawTrafficLights();
        drawVehicles();

        if (simulation.isShowingCollision()) {
            drawCollisionFlash();
        }
    }

    private void drawRoads() {
        gc.setFill(Color.LIGHTGREEN);
        gc.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        double centerX = CANVAS_WIDTH / 2;
        double centerY = CANVAS_HEIGHT / 2;
        double laneWidth = TrafficSimulation.LANE_WIDTH;
        double roadWidth = laneWidth * 6;

        gc.setFill(Color.DARKGRAY);
        gc.fillRect(centerX - roadWidth / 2, 0, roadWidth, CANVAS_HEIGHT);
        gc.fillRect(0, centerY - roadWidth / 2, CANVAS_WIDTH, roadWidth);

        if (showLaneMarkings) {
            gc.setStroke(Color.YELLOW);
            gc.setLineWidth(3);
            gc.strokeLine(centerX - 1.5, 0, centerX - 1.5, CANVAS_HEIGHT);
            gc.strokeLine(centerX + 1.5, 0, centerX + 1.5, CANVAS_HEIGHT);
            gc.strokeLine(0, centerY - 1.5, CANVAS_WIDTH, centerY - 1.5);
            gc.strokeLine(0, centerY + 1.5, CANVAS_WIDTH, centerY + 1.5);

            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            gc.setLineDashes(10, 10);

            gc.strokeLine(centerX + laneWidth, 0, centerX + laneWidth, CANVAS_HEIGHT);
            gc.strokeLine(centerX + laneWidth * 2, 0, centerX + laneWidth * 2, CANVAS_HEIGHT);
            gc.strokeLine(centerX - laneWidth, 0, centerX - laneWidth, CANVAS_HEIGHT);
            gc.strokeLine(centerX - laneWidth * 2, 0, centerX - laneWidth * 2, CANVAS_HEIGHT);

            gc.strokeLine(0, centerY + laneWidth, CANVAS_WIDTH, centerY + laneWidth);
            gc.strokeLine(0, centerY + laneWidth * 2, CANVAS_WIDTH, centerY + laneWidth * 2);
            gc.strokeLine(0, centerY - laneWidth, CANVAS_WIDTH, centerY - laneWidth);
            gc.strokeLine(0, centerY - laneWidth * 2, CANVAS_WIDTH, centerY - laneWidth * 2);
        }

        gc.setLineDashes(0);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(4);
        gc.setLineDashes(0);

        gc.strokeLine(centerX - roadWidth / 2, 0, centerX - roadWidth / 2, CANVAS_HEIGHT);
        gc.strokeLine(centerX + roadWidth / 2, 0, centerX + roadWidth / 2, CANVAS_HEIGHT);
        gc.strokeLine(0, centerY - roadWidth / 2, CANVAS_WIDTH, centerY - roadWidth / 2);
        gc.strokeLine(0, centerY + roadWidth / 2, CANVAS_WIDTH, centerY + roadWidth / 2);
    }


    private void drawIntersection() {
        double centerX = CANVAS_WIDTH / 2;
        double centerY = CANVAS_HEIGHT / 2;
        double laneWidth = TrafficSimulation.LANE_WIDTH;
        double roadHalfWidth = laneWidth * 3;

        gc.setFill(Color.GRAY);
        gc.fillRect(centerX - roadHalfWidth, centerY - roadHalfWidth,
                roadHalfWidth * 2, roadHalfWidth * 2);

        if (showCrosswalk) {
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(6);

            int numStripes = 8;
            double stripeSpacing = (roadHalfWidth * 2) / numStripes;
            double crosswalkWidth = 15;

            for (int i = 0; i < numStripes; i++) {
                double offset = i * stripeSpacing;
                gc.strokeLine(centerX - roadHalfWidth + offset,
                        centerY - roadHalfWidth - crosswalkWidth,
                        centerX - roadHalfWidth + offset,
                        centerY - roadHalfWidth);
                gc.strokeLine(centerX - roadHalfWidth + offset,
                        centerY + roadHalfWidth,
                        centerX - roadHalfWidth + offset,
                        centerY + roadHalfWidth + crosswalkWidth);
                gc.strokeLine(centerX - roadHalfWidth - crosswalkWidth,
                        centerY - roadHalfWidth + offset,
                        centerX - roadHalfWidth,
                        centerY - roadHalfWidth + offset);
                gc.strokeLine(centerX + roadHalfWidth,
                        centerY - roadHalfWidth + offset,
                        centerX + roadHalfWidth + crosswalkWidth,
                        centerY - roadHalfWidth + offset);
            }
        }

        if (showUTurnLines) {
            drawUTurnsAroundRoundabout(centerX, centerY, laneWidth);
        }
        if (showLeftTurnLines) {
            drawInnerLaneLeftTurns(centerX, centerY, laneWidth);
        }
        if (showStraightLines) {
            drawStraightThroughPathsMiddleLane(centerX, centerY, laneWidth);
        }
        if (showRightTurnLines) {
            drawOuterLaneRightTurns(centerX, centerY, laneWidth);
        }
    }

    private void drawUTurnsAroundRoundabout(double centerX, double centerY, double laneWidth) {
        double roadHalfWidth = laneWidth * 3;
        double arcRadius = laneWidth * 0.5;

        gc.setLineWidth(2);

        gc.setStroke(getTurnIndicatorColor(1, Vehicle.TurnDirection.U_TURN));
        gc.strokeArc(centerX - arcRadius,
                centerY - roadHalfWidth - arcRadius,
                arcRadius * 2, arcRadius * 2,
                180, 180, OPEN);

        gc.setStroke(getTurnIndicatorColor(2, Vehicle.TurnDirection.U_TURN));
        gc.strokeArc(centerX + roadHalfWidth - arcRadius,
                centerY - arcRadius,
                arcRadius * 2, arcRadius * 2,
                90, 180, OPEN);

        gc.setStroke(getTurnIndicatorColor(3, Vehicle.TurnDirection.U_TURN));
        gc.strokeArc(centerX - arcRadius,
                centerY + roadHalfWidth - arcRadius,
                arcRadius * 2, arcRadius * 2,
                0, 180, OPEN);

        gc.setStroke(getTurnIndicatorColor(4, Vehicle.TurnDirection.U_TURN));
        gc.strokeArc(centerX - roadHalfWidth - arcRadius,
                centerY - arcRadius,
                arcRadius * 2, arcRadius * 2,
                270, 180, OPEN);
    }

    private void drawInnerLaneLeftTurns(double centerX, double centerY, double laneWidth) {
        double roadHalfWidth = laneWidth * 3;
        double circleRadius = roadHalfWidth + (laneWidth / 2);

        gc.setLineWidth(2);

        double cornerX, cornerY;

        cornerX = centerX - roadHalfWidth;
        cornerY = centerY + roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(3, Vehicle.TurnDirection.LEFT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                0, 90, OPEN);

        cornerX = centerX - roadHalfWidth;
        cornerY = centerY - roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(4, Vehicle.TurnDirection.LEFT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                270, 90, OPEN);

        cornerX = centerX + roadHalfWidth;
        cornerY = centerY - roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(1, Vehicle.TurnDirection.LEFT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                180, 90, OPEN);

        cornerX = centerX + roadHalfWidth;
        cornerY = centerY + roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(2, Vehicle.TurnDirection.LEFT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                90, 90, OPEN);
    }

    private void drawStraightThroughPathsMiddleLane(double centerX, double centerY, double laneWidth) {
        double roadHalfWidth = laneWidth * 3;
        double lane2Offset = laneWidth * 1.5;

        gc.setLineWidth(2);

        Color leftVerticalColor = Color.YELLOW;
        for (Vehicle v : simulation.getVehicles()) {
            if ((v.getTrafficLightNumber() == 1 || v.getTrafficLightNumber() == 3) &&
                    v.getIntendedTurn() == Vehicle.TurnDirection.STRAIGHT && v.getX() < centerX) {
                double dist = Math.sqrt(Math.pow(v.getX() - centerX, 2) + Math.pow(v.getY() - centerY, 2));
                if (dist < 250) {
                    leftVerticalColor = (flashTimer % 20 < 10) ? Color.RED : Color.YELLOW;
                    break;
                }
            }
        }
        gc.setStroke(leftVerticalColor);
        gc.strokeLine(centerX - lane2Offset, centerY - roadHalfWidth,
                centerX - lane2Offset, centerY + roadHalfWidth);

        Color rightVerticalColor = Color.YELLOW;
        for (Vehicle v : simulation.getVehicles()) {
            if ((v.getTrafficLightNumber() == 1 || v.getTrafficLightNumber() == 3) &&
                    v.getIntendedTurn() == Vehicle.TurnDirection.STRAIGHT && v.getX() > centerX) {
                double dist = Math.sqrt(Math.pow(v.getX() - centerX, 2) + Math.pow(v.getY() - centerY, 2));
                if (dist < 250) {
                    rightVerticalColor = (flashTimer % 20 < 10) ? Color.RED : Color.YELLOW;
                    break;
                }
            }
        }
        gc.setStroke(rightVerticalColor);
        gc.strokeLine(centerX + lane2Offset, centerY - roadHalfWidth,
                centerX + lane2Offset, centerY + roadHalfWidth);

        Color topHorizontalColor = Color.YELLOW;
        for (Vehicle v : simulation.getVehicles()) {
            if ((v.getTrafficLightNumber() == 2 || v.getTrafficLightNumber() == 4) &&
                    v.getIntendedTurn() == Vehicle.TurnDirection.STRAIGHT && v.getY() < centerY) {
                double dist = Math.sqrt(Math.pow(v.getX() - centerX, 2) + Math.pow(v.getY() - centerY, 2));
                if (dist < 250) {
                    topHorizontalColor = (flashTimer % 20 < 10) ? Color.RED : Color.YELLOW;
                    break;
                }
            }
        }
        gc.setStroke(topHorizontalColor);
        gc.strokeLine(centerX - roadHalfWidth, centerY - lane2Offset,
                centerX + roadHalfWidth, centerY - lane2Offset);

        Color bottomHorizontalColor = Color.YELLOW;
        for (Vehicle v : simulation.getVehicles()) {
            if ((v.getTrafficLightNumber() == 2 || v.getTrafficLightNumber() == 4) &&
                    v.getIntendedTurn() == Vehicle.TurnDirection.STRAIGHT && v.getY() > centerY) {
                double dist = Math.sqrt(Math.pow(v.getX() - centerX, 2) + Math.pow(v.getY() - centerY, 2));
                if (dist < 250) {
                    bottomHorizontalColor = (flashTimer % 20 < 10) ? Color.RED : Color.YELLOW;
                    break;
                }
            }
        }
        gc.setStroke(bottomHorizontalColor);
        gc.strokeLine(centerX - roadHalfWidth, centerY + lane2Offset,
                centerX + roadHalfWidth, centerY + lane2Offset);
    }

    private void drawOuterLaneRightTurns(double centerX, double centerY, double laneWidth) {
        double roadHalfWidth = laneWidth * 3;
        double circleRadius = laneWidth / 2;

        gc.setLineWidth(2);

        double cornerX, cornerY;

        cornerX = centerX - roadHalfWidth;
        cornerY = centerY - roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(1, Vehicle.TurnDirection.RIGHT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                270, 90, OPEN);

        cornerX = centerX + roadHalfWidth;
        cornerY = centerY - roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(2, Vehicle.TurnDirection.RIGHT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                180, 90, OPEN);

        cornerX = centerX + roadHalfWidth;
        cornerY = centerY + roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(3, Vehicle.TurnDirection.RIGHT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                90, 90, OPEN);

        cornerX = centerX - roadHalfWidth;
        cornerY = centerY + roadHalfWidth;
        gc.setStroke(getTurnIndicatorColor(4, Vehicle.TurnDirection.RIGHT));
        gc.strokeArc(cornerX - circleRadius, cornerY - circleRadius,
                circleRadius * 2, circleRadius * 2,
                0, 90, OPEN);
    }


    private void drawTrafficLights() {
        TrafficLight[] lights = simulation.getLightController().getAllLights();
        double centerX = CANVAS_WIDTH / 2;
        double centerY = CANVAS_HEIGHT / 2;
        double laneWidth = TrafficSimulation.LANE_WIDTH;
        double roadHalfWidth = laneWidth * 3;

        drawTrafficLight(lights[0], centerX - roadHalfWidth - 30, centerY - roadHalfWidth - 70);
        drawTrafficLight(lights[1], centerX + roadHalfWidth + 30, centerY - roadHalfWidth - 70);
        drawTrafficLight(lights[2], centerX - roadHalfWidth - 30, centerY + roadHalfWidth + 60);
        drawTrafficLight(lights[3], centerX + roadHalfWidth + 30, centerY + roadHalfWidth + 60);
    }


    private void drawTrafficLight(TrafficLight light, double x, double y) {
        gc.setFill(Color.BLACK);
        gc.fillRoundRect(x - 20, y - 50, 40, 110, 10, 10);

        TrafficLight.LightState state = light.getState();

        gc.setFill(state == TrafficLight.LightState.RED ? Color.RED : Color.DARKRED);
        gc.fillOval(x - 15, y - 45, 30, 30);

        gc.setFill(state == TrafficLight.LightState.YELLOW ? Color.YELLOW : Color.OLIVE);
        gc.fillOval(x - 15, y - 10, 30, 30);

        gc.setFill(state == TrafficLight.LightState.GREEN ? Color.LIME : Color.DARKGREEN);
        gc.fillOval(x - 15, y + 25, 30, 30);
    }

    private void drawVehicles() {
        for (Vehicle vehicle : simulation.getVehicles()) {
            gc.save();

            gc.translate(vehicle.getX(), vehicle.getY());

            double circleRadius = vehicle.getHeight() * 2;
            if (showAwarenessCircle) {
                gc.setStroke(Color.YELLOW);
                gc.setLineWidth(2);
                gc.strokeOval(-circleRadius, -circleRadius, circleRadius * 2, circleRadius * 2);
            }

            if (showRedSector) {
                gc.rotate(vehicle.getAngle());

                double sectorRadius = (circleRadius - 5) / 2;
                double sectorAngle = 70;

                gc.setFill(Color.rgb(255, 0, 0, 0.3));
                gc.fillArc(-sectorRadius, -sectorRadius, sectorRadius * 2, sectorRadius * 2, -sectorAngle / 2, sectorAngle, javafx.scene.shape.ArcType.ROUND);

                double collisionRadius = (vehicle.getHeight() + 20) / 2;

                gc.setFill(Color.rgb(200, 0, 0, 0.5));
                gc.fillArc(-collisionRadius, -collisionRadius, collisionRadius * 2, collisionRadius * 2, -sectorAngle / 2, sectorAngle, javafx.scene.shape.ArcType.ROUND);

                gc.setFill(Color.rgb(0, 0, 255, 0.1));
                gc.fillArc(-sectorRadius, -sectorRadius, sectorRadius * 2, sectorRadius * 2, sectorAngle / 2, 360 - sectorAngle, javafx.scene.shape.ArcType.ROUND);

                gc.setFill(Color.rgb(0, 0, 255, 0.2));
                gc.fillArc(-collisionRadius, -collisionRadius, collisionRadius * 2, collisionRadius * 2, sectorAngle / 2, 360 - sectorAngle, javafx.scene.shape.ArcType.ROUND);

                gc.rotate(-vehicle.getAngle());
            }

            gc.rotate(vehicle.getAngle() + 90);

            String imagePath = vehicle.getImagePath();
            if (imagePath != null && !imagePath.isEmpty()) {
                Image image = getImage(imagePath);
                if (image != null) {
                    double width = vehicle.getWidth();
                    double height = vehicle.getHeight();
                    gc.drawImage(image, -width / 2, -height / 2, width, height);
                } else {
                    drawVehicleRectangle(vehicle);
                }
            } else {
                drawVehicleRectangle(vehicle);
            }

            if (showBoundingBox) {
                drawBoundingBox(vehicle);
            }

            if (showTurnArrows) {
                drawTurnArrow(vehicle);
            }

            gc.setFill(Color.WHITE);
            gc.setFont(javafx.scene.text.Font.font("Monospaced", 10));
            String shortId = vehicle.getId().substring(0, 5);
            gc.fillText(shortId, -16, -vehicle.getHeight() / 2 - 5);

            gc.restore();
        }
    }

    private void drawBoundingBox(Vehicle vehicle) {
        BoundingBox bbox = vehicle.getBoundingBox();
        double halfWidth = bbox.getWidth() / 2;
        double halfHeight = bbox.getHeight() / 2;

        Color fillColor;
        Color strokeColor;

        if (vehicle.hasDriver()) {
            traffic.drivers.Driver driver = vehicle.getDriver();
            traffic.drivers.Driver.BoundingBoxColor boxColor = driver.getBoundingBoxColor();

            switch (boxColor) {
                case RED:
                    fillColor = Color.rgb(255, 0, 0, 0.2);
                    strokeColor = Color.rgb(255, 0, 0, 0.6);
                    break;
                case GREEN:
                    fillColor = Color.rgb(0, 255, 0, 0.2);
                    strokeColor = Color.rgb(0, 255, 0, 0.6);
                    break;
                case BLUE:
                default:
                    fillColor = Color.rgb(0, 100, 255, 0.2);
                    strokeColor = Color.rgb(0, 100, 255, 0.6);
                    break;
            }
        } else {
            fillColor = Color.rgb(0, 100, 255, 0.2);
            strokeColor = Color.rgb(0, 100, 255, 0.6);
        }

        gc.setFill(fillColor);
        gc.fillRect(-halfWidth, -halfHeight, bbox.getWidth(), bbox.getHeight());
        gc.setStroke(strokeColor);
        gc.setLineWidth(1.5);
        gc.strokeRect(-halfWidth, -halfHeight, bbox.getWidth(), bbox.getHeight());
    }

    private void drawTurnArrow(Vehicle vehicle) {
        Vehicle.TurnDirection direction = vehicle.getIntendedTurn();

        double arrowY = -vehicle.getHeight() / 2 - 15;

        gc.setStroke(Color.rgb(255, 200, 0));
        gc.setFill(Color.rgb(255, 200, 0, 0.8));
        gc.setLineWidth(3);

        switch (direction) {
            case STRAIGHT:
                drawArrowUp(0, arrowY);
                break;
            case LEFT:
                drawArrowLeft(-15, arrowY);
                break;
            case RIGHT:
                drawArrowRight(15, arrowY);
                break;
            case U_TURN:
                drawUTurnArrow(0, arrowY);
                break;
        }
    }

    private void drawArrowUp(double x, double y) {
        gc.strokeLine(x, y + 10, x, y - 10);
        gc.strokeLine(x, y - 10, x - 5, y - 5);
        gc.strokeLine(x, y - 10, x + 5, y - 5);
    }

    private void drawArrowLeft(double x, double y) {
        gc.strokeLine(x + 10, y, x - 10, y);
        gc.strokeLine(x - 10, y, x - 5, y - 5);
        gc.strokeLine(x - 10, y, x - 5, y + 5);
    }

    private void drawArrowRight(double x, double y) {
        gc.strokeLine(x - 10, y, x + 10, y);
        gc.strokeLine(x + 10, y, x + 5, y - 5);
        gc.strokeLine(x + 10, y, x + 5, y + 5);
    }

    private void drawUTurnArrow(double x, double y) {
        gc.strokeArc(x - 8, y - 5, 16, 10, 0, 180, OPEN);
        gc.strokeLine(x - 8, y, x - 6, y - 5);
        gc.strokeLine(x - 8, y, x - 6, y + 3);
    }

    private void drawVehicleRectangle(Vehicle vehicle) {
        gc.setFill(vehicle.getColor());
        gc.fillRect(-15, -8, 30, 16);
        gc.setStroke(Color.BLACK);
        gc.strokeRect(-15, -8, 30, 16);
    }

    private Image getImage(String path) {
        if (!imageCache.containsKey(path)) {
            try {
                Image image = new Image(Objects.requireNonNull(getClass().getResourceAsStream(path)));
                if (!image.isError()) {
                    imageCache.put(path, image);
                } else {
                    System.err.println("Error loading image: " + path);
                    return null;
                }
            } catch (Exception e) {
                System.err.println("Failed to load image: " + path + " - " + e.getMessage());
                return null;
            }
        }
        return imageCache.get(path);
    }

    private void drawCollisionFlash() {
        double alpha = simulation.getCollisionFlashTimer() / 2.0;
        gc.setFill(Color.rgb(255, 0, 0, Math.min(0.7, alpha)));
        gc.fillOval(simulation.getCollisionX() - 30, simulation.getCollisionY() - 30, 60, 60);

        gc.setStroke(Color.RED);
        gc.setLineWidth(4);
        gc.strokeOval(simulation.getCollisionX() - 30, simulation.getCollisionY() - 30, 60, 60);
    }

    private void trackSpawnedCars() {
        for (Vehicle v : simulation.getVehicles()) {
            String id = v.getId();
            if (spawnedVehicleIds.add(id)) {
                spawnedCarsSoFar++;
            }
        }
    }

    private void updateStats() {
        trackSpawnedCars();

        SimulationData data = simulation.getData();
        String status = simulation.isRunning() ? "Running..." : "COMPLETED";

        StringBuilder display = new StringBuilder();
        display.append("Status: ").append(status).append("\n");

        if (useCarCount) {
            int totalCars = settingsValue;
            display.append(String.format("Cars spawned: %d / %d\n", spawnedCarsSoFar, totalCars));
        } else {
            display.append(String.format("Time: %.1f / %d s\n", data.getRunTime(), settingsValue));
            display.append(String.format("Cars spawned: %d\n", spawnedCarsSoFar));
        }

        display.append("\n").append(data.getSummary());
        statsLabel.setText(display.toString());
    }

    private void restartSimulation() {
        stopAnimationLoop();
        if (currentPhase == TrafficLightController.Phase.PHASE_1) {
            startPhase1();
        } else {
            startPhase2();
        }
    }

    private Color getTurnIndicatorColor(int trafficLightNumber, Vehicle.TurnDirection turnDirection) {
        for (Vehicle v : simulation.getVehicles()) {
            if (v.getTrafficLightNumber() == trafficLightNumber && v.getIntendedTurn() == turnDirection) {
                double dist = Math.sqrt(Math.pow(v.getX() - CANVAS_WIDTH / 2, 2) + Math.pow(v.getY() - CANVAS_HEIGHT / 2, 2));
                if (dist < 250) {
                    return (flashTimer % 20 < 10) ? Color.RED : Color.YELLOW;
                }
            }
        }
        return Color.YELLOW;
    }
}
