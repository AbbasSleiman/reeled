package reeled.item;

import java.util.Set;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Measurements;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks cosmetic scale limits independently of Minecraft's rendering state. */
final class FishHeldScaleTest {
    @Test
    void upperTiersHaveFixedIncreasesEvenWithoutMeasurements() {
        assertEquals(1.30f, FishHeldScale.scale(fish(Rarity.WONDROUS), null));
        assertEquals(1.25f, FishHeldScale.scale(fish(Rarity.LEGENDARY), new Measurements(10, 100)));
        assertEquals(1.20f, FishHeldScale.scale(fish(Rarity.MYTHIC), new Measurements(1000, 100000)));
    }

    @Test
    void lowerTiersUseBothMeasurementsAndCapAtTwentyPercent() {
        for (Rarity rarity : new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC}) {
            FishSpecies fish = fish(rarity);
            assertEquals(1.0f, FishHeldScale.scale(fish, null));
            assertEquals(1.0f, FishHeldScale.scale(fish, new Measurements(10, 100)));
            assertEquals(1.10f, FishHeldScale.scale(fish, new Measurements(20, 200)), 0.00001f);
            assertEquals(1.10f, FishHeldScale.scale(fish, new Measurements(30, 100)), 0.00001f);
            assertEquals(1.10f, FishHeldScale.scale(fish, new Measurements(10, 300)), 0.00001f);
            assertEquals(1.20f, FishHeldScale.scale(fish, new Measurements(30, 300)));
            assertEquals(1.20f, FishHeldScale.scale(fish, new Measurements(Integer.MAX_VALUE, Integer.MAX_VALUE)));
            assertEquals(1.0f, FishHeldScale.scale(fish, new Measurements(-100, -100)));
        }
    }

    @Test
    void scalingUsesSpeciesRangesRatherThanAbsoluteMass() {
        var small = fish(Rarity.RARE);
        var large = new FishSpecies("reeled:test_large", Rarity.RARE, Set.of(Habitat.OCEAN), Bait.WORM,
                100, 300, 10000, 30000, null);
        assertEquals(FishHeldScale.scale(small, new Measurements(20, 200)),
                FishHeldScale.scale(large, new Measurements(200, 20000)));
    }

    private static FishSpecies fish(Rarity rarity) {
        return new FishSpecies("reeled:test", rarity, Set.of(Habitat.RIVER), Bait.WORM,
                10, 30, 100, 300, null);
    }
}
