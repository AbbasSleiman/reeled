package reeled.fishing;

import reeled.fishing.FishSpecies.Rarity;

/** Calculates specimen strength and the horizontal pull it applies toward a hooked bobber. */
public final class FishingPull {
    private static final int PULL_THRESHOLD_CM = 80;
    private static final int REFERENCE_LENGTH_CM = 110;
    private static final float REFERENCE_STRENGTH = 0.25f;
    private static final float MAX_STRENGTH = 0.50f;

    // Acceleration is in blocks per tick squared. The speed cap is in blocks per tick.
    private static final double ACCELERATION = 0.020;
    private static final double MAX_SPEED = 0.050;
    private static final double CROUCH_MULTIPLIER = 0.25;
    private static final double SLACK_DISTANCE = 0.75;
    private static final Delta NO_PULL = new Delta(0.0, 0.0);

    private FishingPull() {}

    /** Returns a fraction of the original pull based on the hooked specimen's measured length. */
    public static float strength(int lengthCm, Rarity rarity) {
        if (lengthCm <= PULL_THRESHOLD_CM) {
            return 0.0f;
        }
        float commonStrength = REFERENCE_STRENGTH * (lengthCm - PULL_THRESHOLD_CM)
                / (REFERENCE_LENGTH_CM - PULL_THRESHOLD_CM);
        float rarityBonus = switch (rarity) {
            case COMMON -> 1.00f;
            case UNCOMMON -> 1.10f;
            case RARE -> 1.25f;
            case EPIC -> 1.40f;
            case LEGENDARY -> 1.55f;
            case MYTHIC -> 1.70f;
            case WONDROUS -> 1.85f;
        };
        return Math.min(MAX_STRENGTH, commonStrength * rarityBonus);
    }

    /** Fastest drift the fish can add toward the bobber, in blocks per tick. */
    static double speedCap(float strength, boolean crouching) {
        return MAX_SPEED * strength * (crouching ? CROUCH_MULTIPLIER : 1.0);
    }

    /** Returns the velocity to add this tick without changing vertical or sideways movement. */
    public static Delta velocityDelta(double velocityX, double velocityZ, double offsetX, double offsetZ,
                                      float strength, boolean crouching) {
        if (strength <= 0.0f) {
            return NO_PULL;
        }
        double distance = Math.hypot(offsetX, offsetZ);
        if (distance <= SLACK_DISTANCE) {
            return NO_PULL;
        }

        double directionX = offsetX / distance;
        double directionZ = offsetZ / distance;
        double speedTowardBobber = velocityX * directionX + velocityZ * directionZ;
        double multiplier = crouching ? strength * CROUCH_MULTIPLIER : strength;

        // Cap only the added pull. Walking faster in the same direction never makes it push back.
        double speedLimit = Math.min(speedCap(strength, crouching), distance - SLACK_DISTANCE);
        double addedSpeed = Math.min(ACCELERATION * multiplier, speedLimit - speedTowardBobber);
        if (addedSpeed <= 0.0) {
            return NO_PULL;
        }
        return new Delta(directionX * addedSpeed, directionZ * addedSpeed);
    }

    /** Increment to the player's horizontal velocity in blocks per tick. */
    public record Delta(double x, double z) {}
}
