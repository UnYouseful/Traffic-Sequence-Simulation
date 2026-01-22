package traffic.simulation;

public class TurnPath {
    private double arcCenterX;
    private double arcCenterY;
    private double arcRadius;
    private boolean isClockwise;
    private double startAngle;  // Starting angle on the arc (in degrees)
    private double endAngle;    // Ending angle on the arc (in degrees)
    private double totalArcAngle; // Total angle to traverse
    private boolean isStraight; // True for straight-through paths

    public TurnPath(double startX, double startY, double endX, double endY) {
        this.isStraight = true;
        // For straight paths, we don't need arc parameters
        // Just store the start and end points
        this.arcCenterX = startX;
        this.arcCenterY = startY;
        // Use arcRadius to store distance
        this.arcRadius = Math.sqrt(Math.pow(endX - startX, 2) + Math.pow(endY - startY, 2));
        // Use startAngle to store direction angle
        this.startAngle = Math.toDegrees(Math.atan2(endY - startY, endX - startX));
    }

    public TurnPath(double arcCenterX, double arcCenterY, double arcRadius,
                    boolean isClockwise, double startAngle, double endAngle) {
        this.isStraight = false;
        this.arcCenterX = arcCenterX;
        this.arcCenterY = arcCenterY;
        this.arcRadius = arcRadius;
        this.isClockwise = isClockwise;
        this.startAngle = normalizeAngle(startAngle);
        this.endAngle = normalizeAngle(endAngle);

        // Calculate total arc angle
        if (isClockwise) {
            // Clockwise: from start to end going clockwise
            if (endAngle <= startAngle) {
                totalArcAngle = startAngle - endAngle;
            } else {
                totalArcAngle = 360 - (endAngle - startAngle);
            }
        } else {
            // Counter-clockwise: from start to end going counter-clockwise
            if (endAngle >= startAngle) {
                totalArcAngle = endAngle - startAngle;
            } else {
                totalArcAngle = 360 - (startAngle - endAngle);
            }
        }
    }

    public double[] getPosition(double progress) {
        if (isStraight) {
            // For straight paths, interpolate linearly
            double angle = Math.toRadians(startAngle);
            double distance = arcRadius * progress;
            return new double[]{
                arcCenterX + distance * Math.cos(angle),
                arcCenterY + distance * Math.sin(angle)
            };
        } else {
            // Calculate current angle on the arc
            double currentAngle;
            if (isClockwise) {
                currentAngle = startAngle - (totalArcAngle * progress);
            } else {
                currentAngle = startAngle + (totalArcAngle * progress);
            }
            currentAngle = normalizeAngle(currentAngle);

            // Calculate position on the arc
            double radians = Math.toRadians(currentAngle);
            double x = arcCenterX + arcRadius * Math.cos(radians);
            double y = arcCenterY + arcRadius * Math.sin(radians);

            return new double[]{x, y};
        }
    }

    public double getTangentAngle(double progress) {
        if (isStraight) {
            // For straight paths, angle is constant
            return startAngle;
        } else {
            // Calculate current angle on the arc
            double currentAngle;
            if (isClockwise) {
                currentAngle = startAngle - (totalArcAngle * progress);
            } else {
                currentAngle = startAngle + (totalArcAngle * progress);
            }
            currentAngle = normalizeAngle(currentAngle);

            // Tangent angle is perpendicular to the radius
            // For clockwise: tangent is 90° less than radius angle
            // For counter-clockwise: tangent is 90° more than radius angle
            double tangentAngle;
            if (isClockwise) {
                tangentAngle = currentAngle - 90;
            } else {
                tangentAngle = currentAngle + 90;
            }

            return normalizeAngle(tangentAngle);
        }
    }

    private double normalizeAngle(double angle) {
        while (angle < 0) angle += 360;
        while (angle >= 360) angle -= 360;
        return angle;
    }

    public double getLength() {
        if (isStraight) {
            // For straight paths, arcRadius stores the total distance
            return arcRadius;
        } else {
            // For arc paths, calculate arc length = radius * angle (in radians)
            return arcRadius * Math.toRadians(totalArcAngle);
        }
    }

}
