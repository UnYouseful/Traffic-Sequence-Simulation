package traffic.simulation;

public class BoundingBox {
    private double x;      // Center x
    private double y;      // Center y
    private double width;
    private double height;
    private double angle;  // Rotation angle in degrees

    public BoundingBox(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width + 8;
        this.height = height + 8;
        this.angle = 0;
    }

    public BoundingBox(double x, double y, double width, double height, double angle) {
        this.x = x;
        this.y = y;
        this.width = width + 8;
        this.height = height + 8;
        this.angle = angle;
    }

    /**
     * Proper AABB (Axis-Aligned Bounding Box) intersection test.
     * Returns true if this box overlaps with the other box.
     */
    public boolean intersects(BoundingBox other) {
        double halfWidth1 = this.width / 2;
        double halfHeight1 = this.height / 2;
        double halfWidth2 = other.width / 2;
        double halfHeight2 = other.height / 2;

        // Check if rectangles overlap on both X and Y axes
        return Math.abs(this.x - other.x) < (halfWidth1 + halfWidth2) &&
               Math.abs(this.y - other.y) < (halfHeight1 + halfHeight2);
    }

    /**
     * Check if another bounding box is within a certain proximity distance.
     * Used for collision avoidance - slow down when vehicles are close.
     */
    public boolean isNearby(BoundingBox other, double proximityDistance) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double distance = Math.sqrt(dx * dx + dy * dy);

        return distance < proximityDistance;
    }

    /**
     * Get the distance to another bounding box (center to center).
     */
    public double distanceTo(BoundingBox other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }


    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public double getAngle() { return angle; }

    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }

    /**
     * Get the left edge of the bounding box (minimum X)
     */
    public double getX1() {
        return x - width / 2;
    }

    /**
     * Get the right edge of the bounding box (maximum X)
     */
    public double getX2() {
        return x + width / 2;
    }

    /**
     * Get the top edge of the bounding box (minimum Y)
     */
    public double getY1() {
        return y - height / 2;
    }

    /**
     * Get the bottom edge of the bounding box (maximum Y)
     */
    public double getY2() {
        return y + height / 2;
    }

    /**
     * Get the 4 corners of the rotated bounding box.
     * Returns array of 4 points [topLeft, topRight, bottomRight, bottomLeft]
     * Each point is [x, y]
     */
    public double[][] getRotatedCorners() {
        double halfW = width / 2;
        double halfH = height / 2;

        // Corners in local space (before rotation)
        double[][] localCorners = {
            {-halfW, -halfH},  // Top-left
            {halfW, -halfH},   // Top-right
            {halfW, halfH},    // Bottom-right
            {-halfW, halfH}    // Bottom-left
        };

        // Rotate and translate to world space
        double angleRad = Math.toRadians(angle);
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);

        double[][] worldCorners = new double[4][2];
        for (int i = 0; i < 4; i++) {
            double localX = localCorners[i][0];
            double localY = localCorners[i][1];

            // Rotate
            double rotatedX = localX * cos - localY * sin;
            double rotatedY = localX * sin + localY * cos;

            // Translate to world position
            worldCorners[i][0] = x + rotatedX;
            worldCorners[i][1] = y + rotatedY;
        }

        return worldCorners;
    }

    /**
     * Check if this oriented bounding box intersects with another oriented bounding box.
     * Uses Separating Axis Theorem (SAT) for accurate rotated rectangle collision.
     */
    public boolean intersectsOBB(BoundingBox other, double threshold) {
        // Get corners of both rectangles
        double[][] corners1 = this.getRotatedCorners();
        double[][] corners2 = other.getRotatedCorners();

        // Test separation on all 4 axes (2 per rectangle)
        // Axes are perpendicular to the edges of each rectangle
        return !isSeparated(corners1, corners2, this.angle, threshold) &&
               !isSeparated(corners1, corners2, this.angle + 90, threshold) &&
               !isSeparated(corners1, corners2, other.angle, threshold) &&
               !isSeparated(corners1, corners2, other.angle + 90, threshold);
    }

    /**
     * Check if two sets of corners are separated along a given axis.
     */
    private boolean isSeparated(double[][] corners1, double[][] corners2, double axisAngle, double threshold) {
        double axisRad = Math.toRadians(axisAngle);
        double axisX = Math.cos(axisRad);
        double axisY = Math.sin(axisRad);

        // Project all corners onto the axis
        double min1 = Double.POSITIVE_INFINITY;
        double max1 = Double.NEGATIVE_INFINITY;
        for (double[] corner : corners1) {
            double projection = corner[0] * axisX + corner[1] * axisY;
            min1 = Math.min(min1, projection);
            max1 = Math.max(max1, projection);
        }

        double min2 = Double.POSITIVE_INFINITY;
        double max2 = Double.NEGATIVE_INFINITY;
        for (double[] corner : corners2) {
            double projection = corner[0] * axisX + corner[1] * axisY;
            min2 = Math.min(min2, projection);
            max2 = Math.max(max2, projection);
        }

        // Apply threshold - shrink each range by threshold/2
        min1 += threshold / 2;
        max1 -= threshold / 2;
        min2 += threshold / 2;
        max2 -= threshold / 2;

        // Check if projections overlap
        return max1 < min2 || max2 < min1;
    }
}
