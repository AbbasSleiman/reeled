package reeled.foraging;

import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Protects finite block supplies, one-insect sweeps, and depletion across save snapshots. */
final class InsectGatheringTest {
    /** Both endpoints must be obtainable, and no scoop may produce an out-of-range stack. */
    @Test
    void repeatedScoopsReachEveryAllowedCountWithoutExceedingTheLimits() {
        Random random = new Random(20261223L);
        Set<Integer> observed = new HashSet<>();
        for (int scoop = 0; scoop < 6000; scoop++) {
            int count = InsectGathering.rollCount(random::nextInt);
            assertTrue(count >= 2 && count <= 7, "Insect stack outside 2-7: " + count);
            observed.add(count);
        }
        assertEquals(Set.of(2, 3, 4, 5, 6, 7), observed);
    }

    /** Repeated checks and canceled sweeps must not reroll or spend a block's supply. */
    @Test
    void checksKeepTheOriginalSupplyUntilSuccessfulSweepsSpendIt() {
        InsectGathering gathering = new InsectGathering();
        assertEquals(2, gathering.remaining(100L, bound -> 0));
        assertEquals(2, gathering.remaining(100L, bound -> { throw new AssertionError("Rerolled block"); }));
        assertTrue(gathering.consume(100L));
        assertEquals(1, gathering.remaining(100L, bound -> 5));
        assertTrue(gathering.consume(100L));
        assertFalse(gathering.consume(100L));
        assertEquals(0, gathering.remaining(100L, bound -> 5));
        // A separate position owns its own supply, even when the first is depleted.
        assertEquals(7, gathering.remaining(101L, bound -> bound - 1));
    }

    /** Models two players finishing at the same block: only one can take its last insect. */
    @Test
    void theLastInsectCanOnlyBeConsumedOnce() {
        InsectGathering gathering = new InsectGathering(Map.of(50L, 1));
        assertEquals(1, gathering.remaining(50L, bound -> 0));
        assertEquals(1, gathering.remaining(50L, bound -> 0));
        assertTrue(gathering.consume(50L));
        assertFalse(gathering.consume(50L));
        assertFalse(gathering.consume(999L));
    }

    /** Exhausted and partially swept blocks must survive reload without receiving fresh supplies. */
    @Test
    void saveSnapshotsRetainDepletionAndAreDetachedFromLaterSweeps() {
        InsectGathering original = new InsectGathering(Map.of(1L, 0, 2L, 3));
        Map<Long, Integer> saved = original.snapshot();
        assertTrue(original.consume(2L));
        InsectGathering restored = new InsectGathering(saved);
        assertEquals(0, restored.remaining(1L, bound -> { throw new AssertionError("Refilled exhausted block"); }));
        assertEquals(3, restored.remaining(2L, bound -> 0));
        assertFalse(restored.consume(1L));
    }
}
