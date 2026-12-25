package reeled.fishing;



/** Tracks how steadily the angler is standing from server-observed displacement. */
final class FishingGrip {
    private static final int SAMPLE_TICKS = 4;
    private static final double MOVEMENT_MARGIN = 0.035; // Blocks per tick beyond the fish's maximum drift.

    private final double[] travelByTick = new double[SAMPLE_TICKS];
    private final float pullStrength;
    private double lastX;
    private double lastY;
    private double lastZ;
    private double recentTravel;
    private int nextSample;

    FishingGrip(double x, double y, double z, float pullStrength) {
        lastX = x;
        lastY = y;
        lastZ = z;
        this.pullStrength = pullStrength;
    }

    /** Include any position received since the last tick without advancing the rolling sample. */
    boolean withNewPosition(double x, double y, double z, boolean crouching) {
        double projectedTravel = recentTravel - travelByTick[nextSample] + distanceTo(x, y, z);
        return isUnsteady(Math.max(projectedTravel, recentTravel), crouching);
    }

    boolean sample(double x, double y, double z, boolean crouching) {
        double travel = distanceTo(x, y, z);
        recentTravel += travel - travelByTick[nextSample];
        travelByTick[nextSample] = travel;
        nextSample = (nextSample + 1) % SAMPLE_TICKS;
        lastX = x;
        lastY = y;
        lastZ = z;
        return isUnsteady(recentTravel, crouching);
    }

    private boolean isUnsteady(double travel, boolean crouching) {
        // Allow for passive drift and position packets that cover more than one tick.
        double allowedSpeed = FishingPull.speedCap(pullStrength, crouching) + MOVEMENT_MARGIN;
        return travel > allowedSpeed * SAMPLE_TICKS;
    }

    private double distanceTo(double x, double y, double z) {
        double dx = x - lastX;
        double dy = y - lastY;
        double dz = z - lastZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
