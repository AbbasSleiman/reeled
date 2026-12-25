package reeled.fishing;

import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fish.FishSpecies.Rarity;
import reeled.fishing.FishingPackets.Phase;
import static org.junit.jupiter.api.Assertions.*;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactBalance;
import reeled.artifact.ArtifactLedger;
import reeled.fishing.ReelFight;

/** Exercises artifact transitions through the existing fight, including repeated callbacks. */
final class ArtifactAnomalyTest {
    /** Borrowed Moment freezes tension, stamina, and surge clocks without changing baseline fights. */
    @Test void pauseFreezesStruggleAndResumesExactlyOnce() {
        ReelFight fight = new ReelFight(new Random(8), 0.1f, Rarity.COMMON);
        fight.setReeling(true); fight.tick();
        var before = fight.view(1); fight.pause(40);
        for (int i = 0; i < 40; i++) {
            fight.setReeling(true); assertEquals(ReelFight.Outcome.ONGOING, fight.tick());
            assertEquals(before.elapsedTicks(), fight.view(1).elapsedTicks());
            assertEquals(before.tension(), fight.view(1).tension());
            assertEquals(before.stamina(), fight.view(1).stamina());
        }
        fight.tick(); assertEquals(before.elapsedTicks() + 1, fight.view(1).elapsedTicks());
    }
    /** An automatic catch is terminal, so later ticks/clicks cannot resolve a second reward path. */
    @Test void hourglassCreatesOneTerminalCatch() {
        ReelFight fight = new ReelFight(new Random(1), 0, Rarity.EPIC);
        assertEquals(ReelFight.Outcome.CAUGHT, fight.autoLand());
        assertEquals(ReelFight.Outcome.CAUGHT, fight.tick());
        assertEquals(ReelFight.Outcome.CAUGHT, fight.click(0, 0));
    }
    /** The token protects an otherwise terminal landing miss, then its cooldown rejects another rescue. */
    @Test void secondChanceProtectsOneTerminalMissOnly() {
        ReelFight fight = new ReelFight(new Random(3), 0, Rarity.COMMON);
        ArtifactLedger ledger = new ArtifactLedger();
        fight.protectLanding(() -> ledger.use(Artifact.SECOND_CHANCE_TOKEN, 100, ArtifactBalance.SECOND_CHANCE_COOLDOWN));
        reachLanding(fight); assertEquals(ReelFight.Outcome.ONGOING, miss(fight));
        reachLanding(fight); assertEquals(ReelFight.Outcome.ONGOING, miss(fight));
        reachLanding(fight); assertEquals(ReelFight.Outcome.ESCAPED, miss(fight));
    }
    /** Tiring the fish uses ordinary safe reeling rather than directly changing its internal state. */
    private static void reachLanding(ReelFight fight) {
        for (int i = 0; i < 300 && fight.phase() != Phase.LANDING; i++) {
            fight.setReeling(fight.phase() != Phase.SURGE);
            assertEquals(ReelFight.Outcome.ONGOING, fight.tick());
        }
        assertEquals(Phase.LANDING, fight.phase());
    }
    /** The sweep starts at zero, outside every target's existing edge margin. */
    private static ReelFight.Outcome miss(ReelFight fight) {
        int tick = fight.view(1).phaseStartTick();
        return fight.click(tick, tick);
    }
}
