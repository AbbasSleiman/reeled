package reeled.fishing;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import reeled.spot.SpotRules;
import static org.junit.jupiter.api.Assertions.*;

/** Regression checks for land-only logins, existing saves, and bounded placement coverage. */
final class SpotSpawnRegressionTest {
    /** Arriving on land must leave the pending day available when a player later reaches water. */
    @Test void dryLoginDefersTheSingleDailySearch() {
        long last = Long.MIN_VALUE;
        assertFalse(SpotRules.shouldSearch(last, 20, false));
        assertFalse(SpotRules.shouldSearch(last, 300, false));
        assertTrue(SpotRules.shouldSearch(last, 900, true));
        last = SpotRules.epoch(900);
        assertFalse(SpotRules.shouldSearch(last, 901, true));
        assertFalse(SpotRules.shouldSearch(last, 23999, true));
        assertFalse(SpotRules.shouldSearch(last, 24000, false));
        assertTrue(SpotRules.shouldSearch(last, 24000, true));
    }

    /** Only unversioned empty saves regain a search; chance omissions cannot be rerolled by reconnecting. */
    @Test void legacyDryOmissionsAreRepairedOnce() {
        assertEquals(Long.MIN_VALUE, SpotRules.restoredEpoch(10, false, 0));
        assertEquals(10, SpotRules.restoredEpoch(10, true, 0));
        assertEquals(10, SpotRules.restoredEpoch(10, false, 1));
        assertEquals(10, SpotRules.restoredEpoch(10, true, 1));
    }

    /** Every rotation covers the inset chunk broadly and tries the known water before unrelated columns. */
    @Test void candidatesStartAtWaterAndStayInTheLoadedChunk() {
        for (int rotation = 0; rotation < SpotRules.SEARCH_ATTEMPTS; rotation++) {
            var seen = new HashSet<SpotRules.Position>();
            assertEquals(new SpotRules.Position(7, 8), SpotRules.candidate(0, 7, 8, rotation));
            for (int attempt = 0; attempt < SpotRules.SEARCH_ATTEMPTS; attempt++) {
                var pos = SpotRules.candidate(attempt, 7, 8, rotation);
                assertTrue(pos.x() >= 3 && pos.x() <= 12);
                assertTrue(pos.z() >= 3 && pos.z() <= 12);
                seen.add(pos);
            }
            assertEquals(SpotRules.SEARCH_ATTEMPTS, seen.size());
        }
        assertEquals(new SpotRules.Position(3, 12), SpotRules.candidate(0, 0, 15, 0));
    }
}
