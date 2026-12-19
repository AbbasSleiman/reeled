package reeled.fishing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises the float's tether across sustained swimming, reeling, and surges. */
final class FishSwimTest {
    @Test
    void swimsWithinItsTetherAcrossAllPhases() {
        checkSwim(new FishSwim(9), 0.4, 0.15);
        checkSwim(hooked(12, 0), 1.0, 0.5);
        checkSwim(hooked(110, 0.5f), 2.0, 1.2);
        checkSwim(hooked(175, 0.5f), 3.0, 1.8);
    }

    @Test
    void onlyLargeStrongFishHaveTheLongestTether() {
        assertTrue(hooked(150, 0.45f).contains(3.0, 0.0));
        assertFalse(hooked(149, 0.5f).contains(2.01, 0.0));
        assertFalse(hooked(200, 0.4f).contains(2.01, 0.0));
    }

    private static FishSwim hooked(int lengthCm, float strength) {
        FishSwim swim = new FishSwim(9);
        swim.hook(lengthCm, strength);
        return swim;
    }

    private static void checkSwim(FishSwim swim, double limit, double minTravel) {
        double x = 0;
        double z = 0;
        double furthest = 0;
        for (int tick = 0; tick < 600; tick++) {
            FishSwim.Step step = swim.step(x, z, tick % 80 >= 64, tick % 80 < 40);
            x += step.x();
            z += step.z();
            furthest = Math.max(furthest, Math.hypot(x, z));
            assertTrue(Math.hypot(step.x(), step.z()) <= 0.099);
        }
        assertTrue(furthest <= limit + 1e-8);
        assertTrue(furthest >= minTravel);
    }
}
