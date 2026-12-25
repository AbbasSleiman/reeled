package reeled.spot;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Checks daylight boundaries and bonus geometry independently of chunk access. */
final class SpotRulesTest {
    /** A natural sunrise and a sleep skip resolve to the same new placement day. */
    @Test void daylightClockAdvancesAtSunriseOrAfterSleep() {
        assertEquals(0, SpotRules.day(0));
        assertEquals(0, SpotRules.day(23_999));
        assertEquals(1, SpotRules.day(24_000));
        assertEquals(1, SpotRules.day(37_000));
        assertEquals(2, SpotRules.day(48_000));
    }
    /** Fishing just outside the patch or far below it never receives its bonuses. */
    @Test void bonusesStayInsideTheSmallSurfaceDisc() {
        assertTrue(SpotRules.contains(0, 0, 0, SpotRules.MAX_RADIUS));
        assertTrue(SpotRules.contains(SpotRules.MAX_RADIUS, 0, 0, SpotRules.MAX_RADIUS));
        assertFalse(SpotRules.contains(SpotRules.MAX_RADIUS + 0.01, 0, 0, SpotRules.MAX_RADIUS));
        assertFalse(SpotRules.contains(0, 2, 0, SpotRules.MAX_RADIUS));
    }

    @Test void bonusBoundaryFollowsEachPatchRadius() {
        for (double radius : new double[]{1.25, 1.8, 2.25, 2.75}) {
            assertTrue(SpotRules.contains(0, 0, radius, radius));
            assertFalse(SpotRules.contains(radius + 0.01, 0, 0, radius));
            assertFalse(SpotRules.contains(0, 1.51, 0, radius));
        }
    }

    @Test void largePatchesCheckMoreWaterThanTheThreeByThreeMinimum() {
        assertTrue(SpotRules.coversBlock(-1, 1, SpotRules.MIN_RADIUS));
        assertFalse(SpotRules.coversBlock(2, 0, SpotRules.MIN_RADIUS));
        assertTrue(SpotRules.coversBlock(-3, 0, SpotRules.MAX_RADIUS));
        assertTrue(SpotRules.coversBlock(2, 2, SpotRules.MAX_RADIUS));
        assertFalse(SpotRules.coversBlock(3, 3, SpotRules.MAX_RADIUS));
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
