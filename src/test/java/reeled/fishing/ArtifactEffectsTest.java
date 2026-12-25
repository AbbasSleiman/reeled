package reeled.fishing;

import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fish.FishSpecies.*;
import static org.junit.jupiter.api.Assertions.*;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactBalance;
import reeled.artifact.ArtifactLedger;
import reeled.fish.FishCatalog;
import reeled.fish.FishSpecies;
import reeled.fishing.BiteTiming;

/** Verifies composable effects without Minecraft world or rendering dependencies. */
final class ArtifactEffectsTest {
    /** Luck and Fortune multiply each other and spots, while Common weight stays unchanged. */
    @Test void fortuneLuckAndSpotsStackWithoutChangingEligibility() {
        int common = ArtifactBalance.weight(Rarity.COMMON, null, 0, 0, false, false);
        assertEquals(common, ArtifactBalance.weight(Rarity.COMMON, Artifact.GILDED_SCALE, 15, 3, true, true));
        int base = ArtifactBalance.weight(Rarity.RARE, null, 0, 0, false, false);
        int luck = ArtifactBalance.weight(Rarity.RARE, null, 0, 3, false, false);
        int fortune = ArtifactBalance.weight(Rarity.RARE, Artifact.GILDED_SCALE, 0, 3, false, false);
        int combined = ArtifactBalance.weight(Rarity.RARE, Artifact.GILDED_SCALE, 0, 3, false, true);
        assertTrue(base < luck && luck < fortune && fortune < combined);
        for (Habitat habitat : Habitat.values()) for (int seed = 0; seed < 30; seed++) {
            var selected = FishCatalog.select(habitat, Bait.FISHING, new Random(seed), Artifact.GILDED_SCALE, 15, 3, true, true);
            selected.ifPresent(fish -> assertTrue(fish.habitats().contains(habitat)));
        }
    }
    /** Focused and time-dependent Fortune artifacts do not grant a universal hidden bonus. */
    @Test void starfallAndNightglassKeepTheirNarrowConditions() {
        assertEquals(ArtifactBalance.weight(Rarity.RARE, null, 0, 0, false, false),
                ArtifactBalance.weight(Rarity.RARE, Artifact.STARFALL_BEAD, 0, 0, false, false));
        assertTrue(ArtifactBalance.weight(Rarity.EPIC, Artifact.STARFALL_BEAD, 0, 0, false, false)
                > ArtifactBalance.weight(Rarity.EPIC, null, 0, 0, false, false));
        assertEquals(ArtifactBalance.weight(Rarity.RARE, null, 0, 0, false, false),
                ArtifactBalance.weight(Rarity.RARE, Artifact.NIGHTGLASS_CHARM, 0, 0, false, false));
        assertTrue(ArtifactBalance.weight(Rarity.RARE, Artifact.NIGHTGLASS_CHARM, 0, 0, true, false)
                > ArtifactBalance.weight(Rarity.RARE, Artifact.NIGHTGLASS_CHARM, 0, 0, false, false));
    }
    /** Both specimen measurements improve without exceeding the species definition. */
    @Test void qualityImprovesBothMeasurementsAndPreservesAllLimits() {
        for (FishSpecies species : FishCatalog.SPECIES) for (int seed = 0; seed < 10; seed++) {
            var original = species.rollMeasurements(new Random(seed));
            var improved = species.rollMeasurements(new Random(seed), ArtifactBalance.SPOT_QUALITY_LIFT);
            assertTrue(improved.lengthCm() >= original.lengthCm() && improved.lengthCm() <= species.maxLengthCm());
            assertTrue(improved.weightGrams() >= original.weightGrams() && improved.weightGrams() <= species.maxWeightGrams());
        }
        assertEquals(100, ArtifactBalance.improve(100, 1, 100, 0.15));
    }
    /** Cooldown availability is consumed once and remains unavailable after a save/load or rod swap. */
    @Test void cooldownsAndDryStreakSurviveSnapshots() {
        ArtifactLedger ledger = new ArtifactLedger();
        assertTrue(ledger.use(Artifact.STILLWATER_HOURGLASS, 100, ArtifactBalance.HOURGLASS_COOLDOWN));
        assertFalse(ledger.use(Artifact.STILLWATER_HOURGLASS, 100, ArtifactBalance.HOURGLASS_COOLDOWN));
        ArtifactLedger restored = new ArtifactLedger(ledger.snapshot());
        assertFalse(restored.use(Artifact.STILLWATER_HOURGLASS, 2499, ArtifactBalance.HOURGLASS_COOLDOWN));
        assertTrue(restored.use(Artifact.STILLWATER_HOURGLASS, 6100, ArtifactBalance.HOURGLASS_COOLDOWN));
        for (int i = 0; i < 100; i++) ledger.caught(false);
        assertEquals(15, ledger.streak());
        assertEquals(ledger.streak(), new ArtifactLedger(ledger.snapshot()).streak());
        ledger.caught(true); assertEquals(0, ledger.streak());
        assertEquals(0, new ArtifactLedger(Map.of("streak", -100L)).streak());
    }
    /** Converts old five-minute deadlines once, preserving elapsed time and leaving current saves unchanged. */
    @Test void hourglassMigrationAndCounterUseTheNewTwoMinuteDuration() {
        assertEquals(2400, ArtifactBalance.HOURGLASS_COOLDOWN);
        String id = Artifact.STILLWATER_HOURGLASS.id();
        ArtifactLedger migrated = new ArtifactLedger(Map.of(id, 6000L));
        assertEquals(1400, migrated.remaining(Artifact.STILLWATER_HOURGLASS, 1000));
        ArtifactLedger reloaded = new ArtifactLedger(migrated.snapshot());
        assertEquals(1400, reloaded.remaining(Artifact.STILLWATER_HOURGLASS, 1000));
        assertEquals(0, reloaded.remaining(Artifact.STILLWATER_HOURGLASS, 2400));
        assertTrue(reloaded.use(Artifact.STILLWATER_HOURGLASS, 2400, ArtifactBalance.HOURGLASS_COOLDOWN));
        assertEquals(2400, reloaded.remaining(Artifact.STILLWATER_HOURGLASS, 2400));
    }
    /** There are exactly four items in each category and only the first three are recipes. */
    @Test void firstWaveStaysBoundedToTwelveItems() {
        assertEquals(12, Artifact.values().length);
        for (Artifact.Category category : Artifact.Category.values()) {
            assertEquals(4, java.util.Arrays.stream(Artifact.values()).filter(a -> a.category() == category).count());
            assertEquals(3, java.util.Arrays.stream(Artifact.values()).filter(a -> a.category() == category && a.craftable()).count());
        }
    }
    /** Lure has no relationship to Fortune weights and cannot make bite waits negative. */
    @Test void lureOnlyShortensTheIndependentBiteClock() {
        assertEquals(BiteTiming.rollWaitTicks(bound -> 500), BiteTiming.rollWaitTicks(bound -> 500, 0));
        assertEquals(BiteTiming.rollWaitTicks(bound -> 500) - 300, BiteTiming.rollWaitTicks(bound -> 500, 3));
        assertEquals(20, BiteTiming.rollWaitTicks(bound -> 0, 3));
    }
}
