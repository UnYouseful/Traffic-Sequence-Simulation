package traffic.vehicles;

import javafx.scene.paint.Color;
import traffic.simulation.BoundingBox;
import traffic.simulation.TurnPath;
import traffic.simulation.TrafficBehavior;
import traffic.drivers.Driver;

public abstract class Vehicle {
    private String id; // Unique identifier for the vehicle
    private Driver driver;  // The driver of this vehicle (null for emergency vehicles)
    protected double x;
    protected double y;
    protected double angle; // Direction the vehicle is facing (in degrees)
    protected double speed;
    protected Color color;
    protected VehicleType type;
    protected Lane currentLane;
    protected int trafficLightNumber; // Which traffic light (1-4) this vehicle belongs to
    protected TurnDirection intendedTurn; // Which direction the vehicle will turn
    protected String imagePath; // Path to vehicle sprite image

    // Peripheral view parameters
    protected double viewDistance = 100; // How far the vehicle can see
    protected double viewAngle = 120; // Field of view in degrees

    // Vehicle dimensions for rendering
    protected double width = 30;
    protected double height = 20;

    // Danger detection
    protected boolean inDanger = false; // True when another vehicle is in red sector

    // Turning state
    protected boolean isTurning = false; // True when vehicle is executing a turn
    protected double turnProgress = 0.0; // Progress through the turn (0.0 to 1.0)
    protected TurnPath turnPath; // The arc path to follow during turn

    // Store initial state when turn starts for logging
    protected double initialX = 0.0;
    protected double initialY = 0.0;
    protected double initialAngle = 0.0;
    protected Lane initialLane = null;

    // Intersection lifecycle
    // When true, this vehicle has already passed the current intersection and must not re-trigger it
    protected boolean passedIntersection = false;
    // When true, this vehicle has initiated its turn and should execute it
    protected boolean turnInitiated = false;

    public enum VehicleType {
        NORMAL, RECKLESS, FIRETRUCK, AMBULANCE, POLICE
    }

    public enum Lane {
        LANE_1, LANE_2, LANE_3  // Three lanes in the same direction
    }

    public enum TurnDirection {
        U_TURN, LEFT, STRAIGHT, RIGHT
    }

    public Vehicle(double x, double y, Color color, VehicleType type, Lane lane, int trafficLightNumber, java.util.Random random) {
        this.x = x;
        this.y = y;
        this.color = color;
        this.type = type;
        this.currentLane = lane;
        this.trafficLightNumber = trafficLightNumber;
        this.speed = 2.0;
        this.angle = 0;
        this.passedIntersection = false;
        this.turnInitiated = false;
        determineIntendedTurn(random);

        this.id = java.util.UUID.randomUUID().toString();
    }

    private void determineIntendedTurn(java.util.Random random) {
        switch (currentLane) {
            case LANE_1:  // Outermost lane (right lane)
                // Can ONLY turn right
                intendedTurn = TurnDirection.RIGHT;
                break;
            case LANE_2:  // Middle lane
                // Can ONLY go straight
                intendedTurn = TurnDirection.STRAIGHT;
                break;
            case LANE_3:  // Innermost lane (left lane)
                // Can U-turn or left turn
                intendedTurn = random.nextDouble() < 0.5 ? TurnDirection.U_TURN : TurnDirection.LEFT;
                break;
        }
    }

    public boolean canCrossRedLight() {
        // Emergency vehicles always can cross red lights
        if (type == VehicleType.FIRETRUCK || type == VehicleType.AMBULANCE || type == VehicleType.POLICE) {
            return true;
        }

        // Delegate to driver if present
        if (driver != null) {
            return driver.canCrossRedLight();
        }

        // Default: cannot cross (safe behavior)
        return false;
    }

    public boolean canCrossRedLightNow(double timeSinceLightTurnedRed) {
        // Normal drivers can NEVER cross red lights - no exceptions
        if (!canCrossRedLight()) {
            return false;
        }

        // For emergency/reckless vehicles: 8-second grace period ONLY
        // They can cross red lights ONLY during the first 8 seconds after it turned red
        // After 8 seconds, they must STOP and wait like everyone else
        if (timeSinceLightTurnedRed < 8.0) {
            return true; // Within grace period - can cross
        }

        // After grace period - must stop, cannot cross red light anymore
        return false;
    }

    public void update(double deltaTime) {
        // Movement logic - vehicles move in the direction they're facing
        double radians = Math.toRadians(angle);
        double deltaX = Math.cos(radians) * speed * deltaTime * 50; // Scale by 50 for reasonable speed
        double deltaY = Math.sin(radians) * speed * deltaTime * 50;

        x += deltaX;
        y += deltaY;
    }

    public boolean canSee(Vehicle other) {
        // Calculate distance to other vehicle
        double dx = other.x - this.x;
        double dy = other.y - this.y;
        double distance = Math.sqrt(dx * dx + dy * dy);

        // Smaller awareness distance for perpendicular blind spots
        // 0.8x car length - allows blind spot collisions but still catches close threats
        double awarenessDistance = this.height * 0.8;
        if (distance > awarenessDistance) {
            return false; // Too far away - can't see
        }

        // Calculate angle to other vehicle
        double angleToOther = Math.toDegrees(Math.atan2(dy, dx));
        double angleDifference = Math.abs(normalizeAngle(angleToOther - this.angle));

        // Check if within 70° awareness sector
        double AWARENESS_SECTOR_ANGLE = 70.0;
        return angleDifference <= AWARENESS_SECTOR_ANGLE / 2.0;
    }

    private double normalizeAngle(double angle) {
        while (angle > 180) angle -= 360;
        while (angle < -180) angle += 360;
        return angle;
    }

    public BoundingBox getBoundingBox() {
        double reducedWidth = width * 0.8;
        double reducedHeight = height * 0.95;
        // UI rotates by angle + 90 (images point north by default)
        // So bounding box must also rotate by angle + 90 to match visual representation
        return new BoundingBox(x, y, reducedWidth, reducedHeight, angle + 90);
    }

    public void startTurn(double centerX, double centerY, double laneWidth) {
        isTurning = true;
        turnProgress = 0.0;

        // Store initial state for comparison at end of turn
        this.initialX = this.x;
        this.initialY = this.y;
        this.initialAngle = this.angle;
        this.initialLane = this.currentLane;

        // Calculate exact arc parameters based on the drawn arcs
        double[] arcParams = calculateArcParameters(centerX, centerY, laneWidth);

        // Get arc details for logging
        double arcCenterX = arcParams[0];
        double arcCenterY = arcParams[1];
        double arcRadius = arcParams[2];
        boolean isClockwise = arcParams[3] == 1.0;
        double startAngle = arcParams[4];
        double endAngle = arcParams[5];

        if (intendedTurn == TurnDirection.STRAIGHT) {
            // Create straight path through intersection
            // Use vehicle's CURRENT position as start, not the calculated entry point
            double[] exit = calculateTurnExit(centerX, centerY, laneWidth);
            turnPath = new TurnPath(this.x, this.y, exit[0], exit[1]);
        } else {
            // Create arc-based turn path using the already extracted parameters
            turnPath = new TurnPath(arcCenterX, arcCenterY, arcRadius, isClockwise, startAngle, endAngle);

            // Align facing to the arc tangent at the official start immediately
            double tangentAngle = isClockwise ? startAngle - 90.0 : startAngle + 90.0;
            this.angle = normalizeAngle(tangentAngle);
        }
    }

    private double[] calculateArcParameters(double centerX, double centerY, double laneWidth) {
        double arcCenterX = 0, arcCenterY = 0, arcRadius = 0;
        double isClockwise = 0.0;
        double startAngle = 0, endAngle = 0;
        double roadHalfWidth = laneWidth * 3;

        switch (intendedTurn) {
            case U_TURN:
                // U-turn radius from SimulationView:508-542
                arcRadius = laneWidth * 0.5;

                switch (trafficLightNumber) {
                    case 1: // Northbound (coming from top, angle=90)
                        arcCenterX = centerX;
                        arcCenterY = centerY - roadHalfWidth - arcRadius;
                        startAngle = 180;
                        endAngle = 0;
                        isClockwise = 1.0;
                        break;
                    case 2: // Eastbound (coming from right, angle=180)
                        arcCenterX = centerX + roadHalfWidth;
                        arcCenterY = centerY;
                        startAngle = 270;
                        endAngle = 90;
                        isClockwise = 1.0;
                        break;
                    case 3: // Southbound (coming from bottom, angle=270)
                        arcCenterX = centerX;
                        arcCenterY = centerY + roadHalfWidth;
                        startAngle = 0;
                        endAngle = 180;
                        isClockwise = 1.0;
                        break;
                    case 4: // Westbound (coming from left, angle=0)
                        arcCenterX = centerX - roadHalfWidth - arcRadius;
                        arcCenterY = centerY;
                        startAngle = 90;
                        endAngle = 270;
                        isClockwise = 1.0;
                        break;
                }
                break;

            case LEFT:
                // Left turn radius from SimulationView:554-594
                arcRadius = roadHalfWidth + (laneWidth / 2);
                isClockwise = 1.0; // LEFT turns are COUNTER-CLOCKWISE

                switch (trafficLightNumber) {
                    case 1: // Northbound turning left (east) - Top-Right quadrant
                        arcCenterX = centerX + roadHalfWidth;
                        arcCenterY = centerY - roadHalfWidth;
                        startAngle = 180;
                        endAngle = 90;
                        break;
                    case 2: // Eastbound turning left (south) - Bottom-Right quadrant
                        arcCenterX = centerX + roadHalfWidth;
                        arcCenterY = centerY + roadHalfWidth;
                        // Start at the middle of Lane 3 on the intersection edge
                        startAngle = 270;
                        endAngle = 180;
                        break;
                    case 3: // Southbound turning left (west) - Bottom-Left quadrant
                        arcCenterX = centerX - roadHalfWidth;
                        arcCenterY = centerY + roadHalfWidth;
                        startAngle = 0;
                        endAngle = 270;
                        break;
                    case 4: // Westbound turning left (north) - Top-Left quadrant
                        arcCenterX = centerX - roadHalfWidth;
                        arcCenterY = centerY - roadHalfWidth;
                        // Start at the middle of Lane 3 on the intersection edge
                        startAngle = 90;
                        endAngle = 0;
                        break;
                }
                break;

            case RIGHT:
                // Right turn radius from SimulationView:685-725
                arcRadius = laneWidth / 2;
                isClockwise = 0.0; // RIGHT turns are CLOCKWISE

                switch (trafficLightNumber) {
                    case 1: // Northbound turning right (west) - Top-Left corner
                        arcCenterX = centerX - roadHalfWidth;
                        arcCenterY = centerY - roadHalfWidth;
                        // Start at middle of Lane 1 on the intersection edge
                        startAngle = 0;
                        endAngle = 90;
                        break;
                    case 2: // Eastbound turning right (north) - Top-Right corner
                        arcCenterX = centerX + roadHalfWidth;
                        arcCenterY = centerY - roadHalfWidth;
                        // Start at middle of Lane 1 on the intersection edge
                        startAngle = 90;
                        endAngle = 180;
                        break;
                    case 3: // Southbound turning right (east) - Bottom-Right corner
                        arcCenterX = centerX + roadHalfWidth;
                        arcCenterY = centerY + roadHalfWidth;
                        // Start at middle of Lane 1 on the intersection edge
                        startAngle = 180;
                        endAngle = 270;
                        break;
                    case 4: // Westbound turning right (south) - Bottom-Left corner
                        arcCenterX = centerX - roadHalfWidth;
                        arcCenterY = centerY + roadHalfWidth;
                        // Start at middle of Lane 1 on the intersection edge
                        startAngle = 270;
                        endAngle = 0;
                        break;
                }
                break;
        }

        return new double[]{arcCenterX, arcCenterY, arcRadius, isClockwise, startAngle, endAngle};
    }

    public double[] getArcStartPoint(double centerX, double centerY, double laneWidth) {
        if (intendedTurn == TurnDirection.STRAIGHT) return null;
        double[] p = calculateArcParameters(centerX, centerY, laneWidth);
        double cx = p[0], cy = p[1], r = p[2], start = p[4];
        double rad = Math.toRadians(start);
        double sx = cx + r * Math.cos(rad);
        double sy = cy + r * Math.sin(rad);
        return new double[]{sx, sy};
    }

    private double[] calculateTurnExit(double centerX, double centerY, double laneWidth) {
        double roadHalfWidth = laneWidth * 3;
        double lane2Offset = laneWidth * 1.5; // Middle lane offset
        double offScreenDistance = 600; // Far off-screen so vehicle is removed before turn completes
        double x = 0, y = 0;

        y = switch (trafficLightNumber) {
            case 1 -> {
                // Northbound (going south) - exit far below
                x = centerX - lane2Offset;
                yield centerY + offScreenDistance;
            }
            case 2 -> {
                // Eastbound (going west) - exit far left
                x = centerX - offScreenDistance;
                yield centerY - lane2Offset;
            }
            case 3 -> {
                // Southbound (going north) - exit far above
                x = centerX + lane2Offset;
                yield centerY - offScreenDistance;
            }
            case 4 -> {
                // Westbound (going east) - exit far right
                x = centerX + offScreenDistance;
                yield centerY + lane2Offset;
            }
            default -> y;
        };

        return new double[]{x, y};
    }

    public boolean executeTurn(double deltaTime, double centerX, double centerY) {
        if (!isTurning || turnPath == null) return true;

        // Mark that this vehicle has passed the intersection to prevent re-triggering
        this.passedIntersection = true;

        double normalSpeed = 2.0;
        double pathLength = turnPath.getLength();

        // Calculate progress increment using deltaTime * 50 (same scale as update() method)
        // This ensures consistent speed: distance = speed * deltaTime * 50
        double distanceThisFrame = normalSpeed * deltaTime * 50;
        double progressIncrement = distanceThisFrame / pathLength;

        turnProgress += progressIncrement;

        // Check if turn is complete
        if (turnProgress >= 1.0) {
            turnProgress = 1.0;
            isTurning = false;

            // Get final position and angle
            double[] finalPos = turnPath.getPosition(1.0);
            this.x = finalPos[0];
            this.y = finalPos[1];
            this.angle = turnPath.getTangentAngle(1.0);

            // Calculate distance traveled and angle change
            double distanceTraveled = Math.sqrt(Math.pow(this.x - initialX, 2) + Math.pow(this.y - initialY, 2));
            double angleChange = this.angle - initialAngle;
            // Normalize angle change to -180 to 180 range
            while (angleChange > 180) angleChange -= 360;
            while (angleChange < -180) angleChange += 360;

            return true; // Turn complete
        }

        // Update position and angle based on current progress
        double[] currentPos = turnPath.getPosition(turnProgress);
        this.x = currentPos[0];
        this.y = currentPos[1];
        this.angle = turnPath.getTangentAngle(turnProgress);

        return false; // Turn still in progress
    }


    // Getters and setters
    public double getX() { return x; }
    public double getY() { return y; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public double getAngle() { return angle; }
    public void setAngle(double angle) { this.angle = angle; }
    public double getSpeed() { return speed; }
    public void setSpeed(double speed) { this.speed = speed; }
    public Color getColor() { return color; }
    public VehicleType getType() { return type; }
    public Lane getCurrentLane() { return currentLane; }
    public int getTrafficLightNumber() { return trafficLightNumber; }
    public TurnDirection getIntendedTurn() { return intendedTurn; }
    public void setIntendedTurn(TurnDirection turn) { this.intendedTurn = turn; }
    public String getImagePath() { return imagePath; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public boolean isInDanger() { return inDanger; }
    public void setInDanger(boolean inDanger) { this.inDanger = inDanger; }
    public boolean isTurning() { return isTurning; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; } // For Phase 2 replay

    public boolean hasPassedIntersection() { return passedIntersection; }
    public boolean isTurnInitiated() { return turnInitiated; }
    public void setTurnInitiated(boolean initiated) { this.turnInitiated = initiated; }

    // Driver management methods
    public void setDriver(Driver driver) { this.driver = driver; }
    public Driver getDriver() { return driver; }
    public boolean hasDriver() { return driver != null; }

    @Override
    public String toString() {
        return "Vehicle{" +
                "id='" + id + '\'' +
                ", type=" + type +
                ", x=" + x +
                ", y=" + y +
                ", angle=" + angle +
                ", speed=" + speed +
                ", trafficLightNumber=" + trafficLightNumber +
                ", intendedTurn=" + intendedTurn +
                '}';
    }
}
