package reeled.fishing;

import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Keeps default bite waits significantly longer than the old 2-4 second prototype. */
final class BiteTimingTest {
    /** The lower and upper bounds are inclusive and measured at twenty ticks per second. */
    @Test
    void waitsIncludeFiveAndThirtyFiveSeconds() {
        assertEquals(100, BiteTiming.rollWaitTicks(bound -> 0));
        assertEquals(700, BiteTiming.rollWaitTicks(bound -> bound - 1));
    }

    /** Every new cast stays within the chosen wait range. */
    @Test
    void randomizedWaitsStayWithinTheDefaultRange() {
        Random random = new Random(20261223L);
        for (int cast = 0; cast < 6000; cast++) {
            int ticks = BiteTiming.rollWaitTicks(random::nextInt);
            assertTrue(ticks >= 100 && ticks <= 700);
        }
    }
}
