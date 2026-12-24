package reeled.fishing;

import org.junit.jupiter.api.Test;
import reeled.spot.SpotRules;
import static org.junit.jupiter.api.Assertions.*;

/** Checks refresh boundaries, expiry, and bonus geometry independently of chunk access. */
final class SpotRulesTest {
    /** An unsuccessful interval cannot be retried merely by changing chunks or reloading its epoch. */
    @Test void eachDayHasOneRefreshOpportunity() {
        assertTrue(SpotRules.shouldRefresh(Long.MIN_VALUE, 0));
        assertFalse(SpotRules.shouldRefresh(0, 23999));
        assertTrue(SpotRules.shouldRefresh(0, 24000));
        assertFalse(SpotRules.shouldRefresh(1, 47999));
    }
    /** Every spot dies sooner than a full day, and a late spawn cannot overlap the next interval. */
    @Test void expiryIsShortLivedAndBoundedByTheNextDay() {
        for (long now = 0; now < 96000; now += 113) {
            assertTrue(SpotRules.expiry(now) > now);
            assertTrue(SpotRules.expiry(now) - now <= SpotRules.LIFETIME_TICKS);
            assertTrue(SpotRules.expiry(now) <= (SpotRules.epoch(now) + 1) * SpotRules.INTERVAL_TICKS);
        }
    }
    /** Fishing just outside the patch or far below it never receives its bonuses. */
    @Test void bonusesStayInsideTheSmallSurfaceDisc() {
        assertTrue(SpotRules.contains(0, 0, 0));
        assertTrue(SpotRules.contains(SpotRules.RADIUS, 0, 0));
        assertFalse(SpotRules.contains(SpotRules.RADIUS + 0.01, 0, 0));
        assertFalse(SpotRules.contains(0, 2, 0));
    }

    @Test void bonusBoundaryFollowsEachPatchRadius() {
        for (double radius : new double[]{1.25, 1.8, 2.25, 2.75}) {
            assertTrue(SpotRules.contains(0, 0, radius, radius));
            assertFalse(SpotRules.contains(radius + 0.01, 0, 0, radius));
            assertFalse(SpotRules.contains(0, 1.51, 0, radius));
        }
    }

    /** Arrow rotation is relative to Minecraft's south-facing zero yaw, including looking behind the player. */
    @Test void mapArrowTracksThePatchRelativeToThePlayersHeading() {
        assertEquals(0, SpotRules.arrowDegrees(0, 10, 0), 0.001);
        assertEquals(90, SpotRules.arrowDegrees(-10, 0, 0), 0.001);
        assertEquals(-90, SpotRules.arrowDegrees(10, 0, 0), 0.001);
        assertEquals(180, Math.abs(SpotRules.arrowDegrees(0, -10, 0)), 0.001);
        assertEquals(0, SpotRules.arrowDegrees(10, 0, -90), 0.001);
        assertEquals(-90, SpotRules.arrowDegrees(-10, 0, 180), 0.001);
    }

    /** Placement is a readiness clue; hooked-fish feedback reflects the bonuses actually captured at the bite. */
    @Test void bonusFeedbackDoesNotClaimUnappliedOrLostBonuses() {
        assertEquals(SpotRules.BONUS_NONE, SpotRules.bonusStatus(false, false, false));
        assertEquals(SpotRules.BONUS_READY, SpotRules.bonusStatus(false, true, false));
        assertEquals(SpotRules.BONUS_APPLIED, SpotRules.bonusStatus(true, true, true));
        assertEquals(SpotRules.BONUS_APPLIED, SpotRules.bonusStatus(true, false, true));
        assertEquals(SpotRules.BONUS_NONE, SpotRules.bonusStatus(true, true, false));
    }
}
