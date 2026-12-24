package reeled.fishing;

import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the pull and its limits without running a Minecraft world. */
final class FishingPullTest {
    private static final double EPSILON = 1e-9;
    private static final float LARGE_COD_STRENGTH = FishingPull.strength(110, Rarity.COMMON);
    private static final double OFFSET_X = 3.0;
    private static final double OFFSET_Z = -4.0;

    @Test
    void fishAtOrBelowTheCutoffCannotMoveThePlayer() {
        for (Rarity rarity : new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE}) {
            assertEquals(0.0f, FishingPull.strength(64, rarity));
        }
        assertEquals(0.0f, FishingPull.strength(12, Rarity.COMMON));
        assertTrue(FishingPull.strength(45, Rarity.EPIC) > 0.0f);
        assertEquals(new FishingPull.Delta(0.0, 0.0),
                FishingPull.velocityDelta(-0.13, 0.0, 5.0, 0.0, 0.0f, false));
    }

    @Test
    void lengthDrivesThePullWithABonusForRarity() {
        assertTrue(FishingPull.strength(81, Rarity.COMMON) > 0.0f);
        assertEquals(6.5f / 46.0f, FishingPull.strength(90, Rarity.COMMON));
        assertEquals(0.25f, LARGE_COD_STRENGTH);
        assertEquals(FishingPull.strength(95, Rarity.COMMON) * 1.25f, FishingPull.strength(95, Rarity.RARE));
        assertTrue(FishingPull.strength(95, Rarity.RARE) > FishingPull.strength(95, Rarity.COMMON));
        assertTrue(FishingPull.strength(110, Rarity.EPIC) > FishingPull.strength(110, Rarity.RARE));
        assertEquals(1.00f, FishingPull.strength(200, Rarity.WONDROUS));
    }

    @Test
    void pullsTowardTheBobberAlongBothHorizontalAxes() {
        FishingPull.Delta delta = FishingPull.velocityDelta(0.0, 0.0, OFFSET_X, OFFSET_Z, LARGE_COD_STRENGTH, false);
        assertTrue(delta.x() > 0.0);
        assertTrue(delta.z() < 0.0);
        assertEquals(4.0 / 3.0, -delta.z() / delta.x(), EPSILON);
    }

    @Test
    void crouchingMakesThePullOneQuarterAsStrong() {
        FishingPull.Delta standing = FishingPull.velocityDelta(0.0, 0.0, OFFSET_X, OFFSET_Z, LARGE_COD_STRENGTH, false);
        FishingPull.Delta crouching = FishingPull.velocityDelta(0.0, 0.0, OFFSET_X, OFFSET_Z, LARGE_COD_STRENGTH, true);
        assertEquals(standing.x() * 0.25, crouching.x(), EPSILON);
        assertEquals(standing.z() * 0.25, crouching.z(), EPSILON);
    }

    @Test
    void continuousPullStopsAddingSpeedAtTheCapEvenWithoutFriction() {
        double standing = speedAfterContinuousPull(false);
        double crouching = speedAfterContinuousPull(true);
        assertEquals(0.015, standing, EPSILON);
        assertEquals(standing * 0.25, crouching, EPSILON);
    }

    @Test
    void pullDoesNotOverwriteWalkingMomentum() {
        double walkingAway = -0.13;
        FishingPull.Delta delta = FishingPull.velocityDelta(walkingAway, 0.2, 5.0, 0.0, LARGE_COD_STRENGTH, false);
        assertTrue(delta.x() > 0.0 && walkingAway + delta.x() < 0.0);
        assertEquals(0.0, delta.z(), EPSILON);
        assertEquals(new FishingPull.Delta(0.0, 0.0), FishingPull.velocityDelta(0.13, 0.2, 5.0, 0.0, LARGE_COD_STRENGTH, false));
    }

    @Test
    void pullTapersNearTheBobberAndStopsInsideTheSlackDistance() {
        assertEquals(0.002, FishingPull.velocityDelta(0.0, 0.0, 0.752, 0.0, LARGE_COD_STRENGTH, false).x(), EPSILON);
        assertEquals(new FishingPull.Delta(0.0, 0.0), FishingPull.velocityDelta(0.0, 0.0, 0.75, 0.0, LARGE_COD_STRENGTH, false));
        assertEquals(new FishingPull.Delta(0.0, 0.0), FishingPull.velocityDelta(0.0, 0.0, 0.0, 0.0, LARGE_COD_STRENGTH, false));
    }

    /** The shorter cutoff makes pulling catches more common, while drift acceleration increases by twenty percent. */
    @Test void shorterFishCanPullAndTheSameReferenceFishPullsTwentyPercentHarder() {
        assertTrue(FishingPull.strength(65, Rarity.COMMON) > 0);
        assertTrue(FishingPull.strength(80, Rarity.COMMON) > 0);
        assertEquals(0.006, FishingPull.velocityDelta(0, 0, 5, 0, LARGE_COD_STRENGTH, false).x(), EPSILON);
    }
    private static double speedAfterContinuousPull(boolean crouching) {
        double velocityX = 0.0;
        double velocityZ = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            FishingPull.Delta delta = FishingPull.velocityDelta(velocityX, velocityZ, OFFSET_X, OFFSET_Z, LARGE_COD_STRENGTH, crouching);
            velocityX += delta.x();
            velocityZ += delta.z();
        }
        return Math.hypot(velocityX, velocityZ);
    }
}
