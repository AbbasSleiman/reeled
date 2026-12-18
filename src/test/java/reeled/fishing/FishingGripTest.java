package reeled.fishing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks server motion sampling without a game world or network connection. */
final class FishingGripTest {
    @Test
    void fishDriftDoesNotLoosenGripEvenWhenPositionUpdatesArriveInPairs() {
        FishingGrip grip = new FishingGrip(0, 0, 0, 0.5f);
        double drift = FishingPull.speedCap(0.5f, false);
        for (int tick = 1; tick <= 20; tick++) {
            int reportedTick = tick / 2 * 2;
            assertFalse(grip.sample(reportedTick * drift, 0, 0, false));
        }
    }

    @Test
    void walkingLoosensGripAndStoppingRestoresIt() {
        FishingGrip grip = new FishingGrip(0, 0, 0, 0.5f);
        assertFalse(grip.sample(0.1, 0, 0, false));
        assertFalse(grip.sample(0.2, 0, 0, false));
        assertTrue(grip.sample(0.3, 0, 0, false));

        for (int tick = 0; tick < 4; tick++) {
            grip.sample(0.3, 0, 0, false);
        }
        assertFalse(grip.withNewPosition(0.3, 0, 0, false));
    }

    @Test
    void pendingJumpCountsBeforeTheNextServerTick() {
        FishingGrip grip = new FishingGrip(0, 0, 0, 0.5f);
        assertTrue(grip.withNewPosition(0, 0.4, 0, false));
        assertFalse(grip.withNewPosition(0, 0, 0, false));
    }
}
