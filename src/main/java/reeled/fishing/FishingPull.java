package reeled.fishing;

/** Calculates the prototype's horizontal pull toward a hooked bobber. */
public final class FishingPull {
    // Acceleration is in blocks per tick squared. The speed cap is in blocks per tick.
    private static final double ACCELERATION = 0.020;
    private static final double MAX_SPEED = 0.050;
    private static final double CROUCH_MULTIPLIER = 0.25;
    private static final double SLACK_DISTANCE = 0.75;
    private static final Delta NO_PULL = new Delta(0.0, 0.0);

    private FishingPull() {}

    /** Returns the velocity to add this tick without changing vertical or sideways movement. */
    public static Delta velocityDelta(double velocityX, double velocityZ, double offsetX, double offsetZ,
                                      boolean crouching) {
        double distance = Math.hypot(offsetX, offsetZ);
        if (distance <= SLACK_DISTANCE) {
            return NO_PULL;
        }

        double directionX = offsetX / distance;
        double directionZ = offsetZ / distance;
        double speedTowardBobber = velocityX * directionX + velocityZ * directionZ;
        double multiplier = crouching ? CROUCH_MULTIPLIER : 1.0;

        // Cap only the added pull. Walking faster in the same direction never makes it push back.
        double speedLimit = Math.min(MAX_SPEED * multiplier, distance - SLACK_DISTANCE);
        double addedSpeed = Math.min(ACCELERATION * multiplier, speedLimit - speedTowardBobber);
        if (addedSpeed <= 0.0) {
            return NO_PULL;
        }
        return new Delta(directionX * addedSpeed, directionZ * addedSpeed);
    }

    /** Increment to the player's horizontal velocity in blocks per tick. */
    public record Delta(double x, double z) {}
}
