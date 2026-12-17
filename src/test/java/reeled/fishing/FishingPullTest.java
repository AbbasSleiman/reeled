package reeled.fishing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the pull and its limits without running a Minecraft world. */
final class FishingPullTest {
    private static final double EPSILON = 1e-9;
    private static final double OFFSET_X = 3.0;
    private static final double OFFSET_Z = -4.0;

    @Test
    void pullsTowardTheBobberAlongBothHorizontalAxes() {
        FishingPull.Delta delta = FishingPull.velocityDelta(0.0, 0.0, OFFSET_X, OFFSET_Z, false);
        assertTrue(delta.x() > 0.0);
        assertTrue(delta.z() < 0.0);
        assertEquals(4.0 / 3.0, -delta.z() / delta.x(), EPSILON);
    }

    @Test
    void crouchingMakesThePullOneQuarterAsStrong() {
        FishingPull.Delta standing = FishingPull.velocityDelta(0.0, 0.0, OFFSET_X, OFFSET_Z, false);
        FishingPull.Delta crouching = FishingPull.velocityDelta(0.0, 0.0, OFFSET_X, OFFSET_Z, true);
        assertEquals(standing.x() * 0.25, crouching.x(), EPSILON);
        assertEquals(standing.z() * 0.25, crouching.z(), EPSILON);
    }

    @Test
    void continuousPullStopsAddingSpeedAtTheCapEvenWithoutFriction() {
        double standing = speedAfterContinuousPull(false);
        double crouching = speedAfterContinuousPull(true);
        assertEquals(0.050, standing, EPSILON);
        assertEquals(standing * 0.25, crouching, EPSILON);
    }

    @Test
    void pullDoesNotOverwriteWalkingMomentum() {
        double walkingAway = -0.13;
        FishingPull.Delta delta = FishingPull.velocityDelta(walkingAway, 0.2, 5.0, 0.0, false);
        assertTrue(delta.x() > 0.0 && walkingAway + delta.x() < 0.0);
        assertEquals(0.0, delta.z(), EPSILON);
        assertEquals(new FishingPull.Delta(0.0, 0.0), FishingPull.velocityDelta(0.13, 0.2, 5.0, 0.0, false));
    }

    @Test
    void pullTapersNearTheBobberAndStopsInsideTheSlackDistance() {
        assertEquals(0.005, FishingPull.velocityDelta(0.0, 0.0, 0.755, 0.0, false).x(), EPSILON);
        assertEquals(new FishingPull.Delta(0.0, 0.0), FishingPull.velocityDelta(0.0, 0.0, 0.75, 0.0, false));
        assertEquals(new FishingPull.Delta(0.0, 0.0), FishingPull.velocityDelta(0.0, 0.0, 0.0, 0.0, false));
    }

    private static double speedAfterContinuousPull(boolean crouching) {
        double velocityX = 0.0;
        double velocityZ = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            FishingPull.Delta delta = FishingPull.velocityDelta(velocityX, velocityZ, OFFSET_X, OFFSET_Z, crouching);
            velocityX += delta.x();
            velocityZ += delta.z();
        }
        return Math.hypot(velocityX, velocityZ);
    }
}
