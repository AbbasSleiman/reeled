package reeled.fishing;

import reeled.fishing.FishSpecies.Rarity;

/** Calculates specimen strength and the horizontal pull it applies toward a hooked bobber. */
public final class FishingPull {
    private static final int PULL_THRESHOLD_CM = 64;
    private static final int REFERENCE_LENGTH_CM = 110;
    private static final float REFERENCE_STRENGTH = 0.25f;
    private static final float NORMAL_MAX_STRENGTH = 0.50f;
    private static final float HIGH_TIER_MAX_STRENGTH = 1.00f;

    // Acceleration is in blocks per tick squared. The speed cap is in blocks per tick.
    private static final double ACCELERATION = 0.024;
    private static final double MAX_SPEED = 0.060;
    private static final double CROUCH_MULTIPLIER = 0.25;
    private static final double SLACK_DISTANCE = 0.75;
    private static final Delta NO_PULL = new Delta(0.0, 0.0);

    private FishingPull() {}

    /** Returns a fraction of the original pull based on the hooked specimen's measured length. */
    public static float strength(int lengthCm, Rarity rarity) {
        float minimum = switch (rarity) {
            case EPIC -> 0.20f;
            case LEGENDARY -> 0.25f;
            case MYTHIC -> 0.30f;
            case WONDROUS -> 0.35f;
            default -> 0.0f;
        };
        float commonStrength = REFERENCE_STRENGTH * Math.max(0, lengthCm - PULL_THRESHOLD_CM)
                / (REFERENCE_LENGTH_CM - PULL_THRESHOLD_CM);
        float rarityBonus = switch (rarity) {
            case COMMON -> 1.00f;
            case UNCOMMON -> 1.10f;
            case RARE -> 1.25f;
            case EPIC -> 2.10f;
            case LEGENDARY -> 2.35f;
            case MYTHIC -> 2.60f;
            case WONDROUS -> 2.85f;
        };
        float limit = minimum > 0 ? HIGH_TIER_MAX_STRENGTH : NORMAL_MAX_STRENGTH;
        return Math.min(limit, Math.max(minimum, commonStrength * rarityBonus));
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
