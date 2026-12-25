package reeled.fishing;

import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fish.FishSpecies.Rarity;
import reeled.fishing.FishingPackets.Phase;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import reeled.rod.RodType;

/** Exercises the hold and release strategy and the final timing check without a Minecraft world. */
final class ReelFightTest {
    private static final int BOBBER_ID = 9;
    private static final float SPECIMEN_PULL = 0.25f;

    @Test
    void ironTiresTheFishFasterUnderTheSameTension() {
        ReelFight basic = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        ReelFight iron = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE, RodType.IRON);

        for (int tick = 0; tick < 12; tick++) {
            tick(basic, true);
            tick(iron, true);
        }

        assertTrue(view(iron).stamina() < view(basic).stamina());
        assertEquals(view(basic).tension(), view(iron).tension());
        assertEquals(basic.phase(), iron.phase());
    }

    @Test
    void legendaryAndMythicRequireTheRolledNumberOfHitsWithoutRestartingTheSweep() {
        for (Rarity rarity : new Rarity[]{Rarity.LEGENDARY, Rarity.MYTHIC}) {
            ReelFight fight = new ReelFight(new Random(21), SPECIMEN_PULL, rarity);
            var first = tireFish(fight);
            int required = first.landing().required();
            assertTrue(required >= 3 && required <= (rarity == Rarity.LEGENDARY ? 5 : 6));
            assertTrue(first.landing().outwardTicks() < first.landing().returnTicks());
            for (int hit = 0; hit < required; hit++) {
                var view = view(fight);
                assertEquals(hit, view.landing().completed());
                assertTrue(view.landing().starts().size() <= 2);
                assertEquals(first.phaseStartTick(), view.phaseStartTick());
                int shown = tickToTargetCenter(fight, view);
                assertEquals(hit + 1 == required ? ReelFight.Outcome.CAUGHT : ReelFight.Outcome.ONGOING,
                        fight.click(view.phaseStartTick(), shown));
                if (hit + 1 < required) {
                    assertEquals(ReelFight.Outcome.ONGOING, fight.click(view.phaseStartTick(), shown));
                    assertEquals(hit + 1, view(fight).landing().completed());
                }
            }
        }
    }

    @Test
    void targetsNarrowWithEachRarityAndCarryOnlyTheFishRarity() {
        float previous = TimingBar.SWEEP_TICKS;
        for (Rarity rarity : Rarity.values()) {
            var landing = tireFish(new ReelFight(new Random(23), SPECIMEN_PULL, rarity)).landing();
            assertEquals(rarity, landing.rarity());
            assertTrue(landing.width() < previous);
            previous = landing.width();
        }
    }

    @Test
    void wondrousAcceptsAnyVisibleTargetWithoutRestartingTheSweep() {
        ReelFight fight = new ReelFight(new Random(22), SPECIMEN_PULL, Rarity.WONDROUS);
        var first = tireFish(fight);
        int required = first.landing().required();
        assertTrue(required >= 5 && required <= 7);
        assertEquals(3, first.landing().starts().size());
        int chosen = first.landing().starts().get(1);
        int shownFirst = tickToTargetCenter(fight, first, chosen);
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(first.phaseStartTick(), shownFirst));
        assertEquals(1, view(fight).landing().completed());
        assertEquals(3, view(fight).landing().starts().size());
        assertFalse(view(fight).landing().starts().contains(chosen));
        assertTrue(view(fight).landing().starts().contains(first.landing().starts().get(0)));

        for (int hit = 1; hit < required; hit++) {
            var target = view(fight);
            assertEquals(first.phaseStartTick(), target.phaseStartTick());
            assertEquals(Math.min(3, required - hit), target.landing().starts().size());
            for (int i = 0; i < target.landing().starts().size(); i++) {
                for (int j = i + 1; j < target.landing().starts().size(); j++) {
                    assertTrue(Math.abs(target.landing().starts().get(i) - target.landing().starts().get(j))
                            >= target.landing().width() + 1);
                }
            }
            int shown = tickToTargetCenter(fight, target);
            assertEquals(hit + 1 == required ? ReelFight.Outcome.CAUGHT : ReelFight.Outcome.ONGOING,
                    fight.click(target.phaseStartTick(), shown));
        }
    }

    @Test
    void epicCanReturnToLandingRepeatedlyEvenAfterTheOldFightDeadline() {
        ReelFight fight = new ReelFight(new Random(21), SPECIMEN_PULL, Rarity.EPIC);
        for (int i = 0; i < 550; i++) tick(fight, false);
        for (int attempt = 0; attempt < 4; attempt++) {
            var landing = tireFish(fight);
            if (attempt == 0) {
                for (int i = 0; i < 100 && fight.phase() == Phase.LANDING; i++) tick(fight, false);
            } else {
                assertEquals(ReelFight.Outcome.ONGOING, fight.click(landing.phaseStartTick(), landing.phaseStartTick()));
            }
            assertEquals(Phase.SURGE, fight.phase());
        }
        var landing = tireFish(fight);
        int shown = tickToTargetCenter(fight, landing);
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(landing.phaseStartTick(), shown));
        var second = view(fight);
        assertEquals(ReelFight.Outcome.CAUGHT, fight.click(second.phaseStartTick(), tickToTargetCenter(fight, second)));
    }

    @Test
    void commonFishStartAtFullDisplayedStaminaAndTireBeforeTheFirstSurge() {
        ReelFight common = new ReelFight(new Random(27), 0.0f, Rarity.COMMON);
        ReelFight rare = new ReelFight(new Random(27), 0.0f, Rarity.RARE);
        assertEquals(FishingPackets.METER_MAX, view(common).stamina());

        for (int tick = 0; tick < 40; tick++) {
            tick(common, true);
            tick(rare, true);
        }

        assertEquals(Phase.LANDING, common.phase());
        assertEquals(0, view(common).stamina());
        assertEquals(Phase.WARNING, rare.phase());
        assertTrue(view(rare).stamina() > 0);
    }

    @Test
    void movingWhileReelingBuildsExtraTensionAndStopsFatigueUntilThePlayerBraces() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        ReelFight stationary = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);

        assertTrue(fight.updateGrip(true));
        assertFalse(fight.updateGrip(true));
        tick(fight, true);
        tick(stationary, true);
        assertTrue(view(fight).unsteady());
        assertTrue(view(fight).tension() > view(stationary).tension());
        assertEquals(FishingPackets.METER_MAX, view(fight).stamina());

        int movingTension = view(fight).tension();
        tick(fight, false);
        assertTrue(view(fight).tension() < movingTension);
        assertTrue(fight.updateGrip(false));
        tick(fight, true);
        assertFalse(view(fight).unsteady());
        assertTrue(view(fight).stamina() < FishingPackets.METER_MAX);
    }

    @Test
    void landingRequiresSteadyFeetAndMovingClicksDoNotSpendTheRetry() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        FishingPackets.View landing = tireFish(fight);
        int hitTick = tickToTargetCenter(fight, landing);

        fight.updateGrip(true);
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(landing.phaseStartTick(), hitTick));
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(landing.phaseStartTick(), hitTick));
        assertEquals(Phase.LANDING, fight.phase());

        fight.updateGrip(false);
        assertEquals(ReelFight.Outcome.CAUGHT, fight.click(landing.phaseStartTick(), hitTick));
    }

    @Test
    void holdingTiresTheFishAndReleasingEasesTensionWithoutRestoringStamina() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        FishingPackets.View initial = view(fight);
        for (int tick = 0; tick < 8; tick++) {
            tick(fight, true);
        }
        FishingPackets.View reeling = view(fight);
        assertTrue(reeling.stamina() < initial.stamina());
        assertTrue(reeling.tension() > initial.tension());

        tick(fight, false);
        assertEquals(reeling.stamina(), view(fight).stamina());
        assertTrue(view(fight).tension() < reeling.tension());
    }

    @Test
    void heldIntentExpiresWhenRefreshesStop() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        fight.setReeling(true);
        for (int tick = 0; tick < 16; tick++) {
            assertEquals(ReelFight.Outcome.ONGOING, fight.tick());
        }

        FishingPackets.View expired = view(fight);
        assertTrue(expired.stamina() < FishingPackets.METER_MAX);
        assertEquals(ReelFight.Outcome.ONGOING, fight.tick());
        assertEquals(expired.stamina(), view(fight).stamina());
        assertTrue(view(fight).tension() < expired.tension());
    }

    @Test
    void stayingOnTheLineThroughTheWarningTiresTheFishFasterAndTwoCuesPrecedeTheSurge() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        advanceToPhase(fight, Phase.WARNING, true);
        int enteringStamina = view(fight).stamina();
        int warningTicks = 0;
        int warningPulses = 0;
        while (fight.phase() == Phase.WARNING && warningTicks < 40) {
            if (fight.isWarningPulse()) {
                warningPulses++;
            }
            tick(fight, true);
            warningTicks++;
        }
        assertEquals(2, warningPulses);
        assertEquals(Phase.SURGE, fight.phase());
        assertTrue(enteringStamina - view(fight).stamina() > warningTicks);

        FishingPackets.View atSurge = view(fight);
        advanceToPhase(fight, Phase.STEADY, false);
        assertEquals(atSurge.stamina(), view(fight).stamina());
        assertTrue(view(fight).tension() < atSurge.tension());
    }

    @Test
    void fullTensionGraceUsesRarityAndResetsOnRelease() {
        assertEquals(15, ReelFight.snapGraceTicks(Rarity.COMMON));
        assertEquals(12, ReelFight.snapGraceTicks(Rarity.RARE));
        assertEquals(5, ReelFight.snapGraceTicks(Rarity.WONDROUS));
        for (Rarity rarity : Rarity.values()) {
            ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, rarity);
            fight.updateGrip(true);
            fillTension(fight);
            int grace = ReelFight.snapGraceTicks(rarity);
            for (int i = 1; i < grace; i++) tick(fight, true);
            tick(fight, false);
            assertFalse(fight.isAtFullTension());
            fillTension(fight);
            for (int i = 1; i < grace; i++) tick(fight, true);
            fight.setReeling(true);
            assertEquals(ReelFight.Outcome.LINE_SNAPPED, fight.tick());
        }
    }

    private static void fillTension(ReelFight fight) {
        for (int i = 0; i < 100 && !fight.isAtFullTension(); i++) tick(fight, true);
        assertTrue(fight.isAtFullTension());
    }

    @Test
    void ignoringTheWarningAndHoldingThroughTheSurgeSnapsTheLine() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        ReelFight.Outcome outcome = ReelFight.Outcome.ONGOING;
        for (int tick = 0; tick < 100 && outcome == ReelFight.Outcome.ONGOING; tick++) {
            fight.setReeling(true);
            outcome = fight.tick();
        }

        assertEquals(ReelFight.Outcome.LINE_SNAPPED, outcome);
        assertEquals(FishingPackets.METER_MAX, view(fight).tension());
        assertTrue(view(fight).stamina() > 0);
        assertEquals(ReelFight.Outcome.LINE_SNAPPED, fight.tick());
    }

    @Test
    void safePressureOpensLandingAndOneWellTimedClickFinishesTheFight() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(0, 0));
        FishingPackets.View landing = tireFish(fight);
        int hitTick = tickToTargetCenter(fight, landing);
        // The marker can move on the server while a valid click from the displayed frame is in transit.
        for (int tick = 0; tick < 6; tick++) {
            tick(fight, false);
        }
        assertFalse(landing.landing().hits(view(fight).elapsedTicks() - landing.phaseStartTick()));
        assertEquals(ReelFight.Outcome.CAUGHT, fight.click(landing.phaseStartTick(), hitTick));
        FishingPackets.View finished = view(fight);
        assertEquals(ReelFight.Outcome.CAUGHT, fight.click(landing.phaseStartTick(), hitTick));
        assertEquals(finished, view(fight));
    }

    @Test
    void aMissRestoresSomeStaminaAndAnOldClickCannotAffectTheRetry() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        FishingPackets.View firstLanding = tireFish(fight);
        assertEquals(ReelFight.Outcome.ONGOING,
                fight.click(firstLanding.phaseStartTick(), firstLanding.phaseStartTick()));
        assertEquals(Phase.SURGE, fight.phase());
        assertEquals(SPECIMEN_PULL, view(fight).pullStrength());
        assertTrue(view(fight).stamina() > 0 && view(fight).stamina() < FishingPackets.METER_MAX);

        FishingPackets.View retry = tireFish(fight);
        assertTrue(retry.phaseStartTick() > firstLanding.phaseStartTick());
        int hitTick = tickToTargetCenter(fight, retry);
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(firstLanding.phaseStartTick(), hitTick));
        assertEquals(Phase.LANDING, fight.phase());
        assertEquals(ReelFight.Outcome.CAUGHT, fight.click(retry.phaseStartTick(), hitTick));
    }

    @Test
    void lettingTheFirstLandingExpireUsesTheOnlyRetry() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        tireFish(fight);
        advanceToPhase(fight, Phase.SURGE, false);
        assertTrue(view(fight).stamina() > 0);

        FishingPackets.View retry = tireFish(fight);
        assertEquals(ReelFight.Outcome.ESCAPED, fight.click(retry.phaseStartTick(), retry.phaseStartTick()));
        assertEquals(ReelFight.Outcome.ESCAPED, fight.tick());
    }

    @Test
    void outOfRangeAndNonFiniteClickTimesCannotChangeTheLanding() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        FishingPackets.View landing = tireFish(fight);
        int start = landing.phaseStartTick();
        int hitTick = tickToTargetCenter(fight, landing);
        for (int tick = 0; tick < 9; tick++) {
            tick(fight, false);
        }
        FishingPackets.View before = view(fight);
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(start, hitTick));
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(start, start - 1));
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(start, before.elapsedTicks() + 3));
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(start, Float.NaN));
        assertEquals(ReelFight.Outcome.ONGOING, fight.click(start, Float.POSITIVE_INFINITY));
        assertEquals(before, view(fight));
    }

    @Test
    void idleFightTimesOut() {
        ReelFight fight = new ReelFight(new Random(27), SPECIMEN_PULL, Rarity.RARE);
        for (int tick = 0; tick < 499; tick++) {
            assertEquals(ReelFight.Outcome.ONGOING, fight.tick());
        }
        assertEquals(ReelFight.Outcome.ESCAPED, fight.tick());
    }

    @Test
    void timingTargetEdgesCountOnBothSweeps() {
        int start = 10;
        int end = start + TimingBar.TARGET_WIDTH;
        assertEquals((float) TimingBar.SWEEP_TICKS, TimingBar.position(TimingBar.SWEEP_TICKS));
        assertTrue(TimingBar.isOnTarget(start, start));
        assertTrue(TimingBar.isOnTarget(end, start));
        assertTrue(TimingBar.isOnTarget(2 * TimingBar.SWEEP_TICKS - start, start));
        assertTrue(TimingBar.isOnTarget(2 * TimingBar.SWEEP_TICKS - end, start));
        assertFalse(TimingBar.isOnTarget(start - 0.25f, start));
        assertFalse(TimingBar.isOnTarget(end + 0.25f, start));
    }

    private static FishingPackets.View tireFish(ReelFight fight) {
        for (int tick = 0; tick < 300 && fight.phase() != Phase.LANDING; tick++) {
            tick(fight, fight.phase() == Phase.STEADY);
        }
        assertEquals(Phase.LANDING, fight.phase());
        assertEquals(0, view(fight).stamina());
        return view(fight);
    }

    private static int tickToTargetCenter(ReelFight fight, FishingPackets.View landing) {
        return tickToTargetCenter(fight, landing, landing.landing().starts().get(0));
    }

    private static int tickToTargetCenter(ReelFight fight, FishingPackets.View landing, int start) {
        var round = landing.landing();
        float center = start + round.width() / 2f;
        int loop = round.outwardTicks() + round.returnTicks();
        int outbound = Math.round(center * round.outwardTicks() / TimingBar.SWEEP_TICKS);
        int inbound = loop - Math.round(center * round.returnTicks() / TimingBar.SWEEP_TICKS);
        int now = view(fight).elapsedTicks() - landing.phaseStartTick();
        int delta = Math.min(1 + Math.floorMod(outbound - now - 1, loop),
                1 + Math.floorMod(inbound - now - 1, loop));
        for (int tick = 0; tick < delta; tick++) tick(fight, false);
        return view(fight).elapsedTicks();
    }

    private static void advanceToPhase(ReelFight fight, Phase phase, boolean held) {
        for (int tick = 0; tick < 100 && fight.phase() != phase; tick++) {
            tick(fight, held);
        }
        assertEquals(phase, fight.phase());
    }

    private static void tick(ReelFight fight, boolean held) {
        fight.setReeling(held);
        assertEquals(ReelFight.Outcome.ONGOING, fight.tick());
    }

    private static FishingPackets.View view(ReelFight fight) {
        return fight.view(BOBBER_ID);
    }
}
