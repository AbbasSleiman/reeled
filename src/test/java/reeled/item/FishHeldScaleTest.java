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
    void unmeasuredUpperTiersKeepTheirExistingBaseline() {
        assertEquals(1.30f, FishHeldScale.scale(fish(Rarity.WONDROUS), null));
        assertEquals(1.25f, FishHeldScale.scale(fish(Rarity.LEGENDARY), null));
        assertEquals(1.20f, FishHeldScale.scale(fish(Rarity.MYTHIC), null));
    }

    @Test
    void measuredFishUseBothMeasurementsAndRangeFromSlightlySmallerToFiftyPercentLarger() {
        for (Rarity rarity : Rarity.values()) {
            FishSpecies fish = fish(rarity);
            assertEquals(0.90f, FishHeldScale.scale(fish, new Measurements(10, 100)));
            assertEquals(1.20f, FishHeldScale.scale(fish, new Measurements(20, 200)), 0.00001f);
            assertEquals(1.20f, FishHeldScale.scale(fish, new Measurements(30, 100)), 0.00001f);
            assertEquals(1.20f, FishHeldScale.scale(fish, new Measurements(10, 300)), 0.00001f);
            assertEquals(1.50f, FishHeldScale.scale(fish, new Measurements(30, 300)));
            assertEquals(1.50f, FishHeldScale.scale(fish, new Measurements(Integer.MAX_VALUE, Integer.MAX_VALUE)));
            assertEquals(0.90f, FishHeldScale.scale(fish, new Measurements(-100, -100)));
        }
    }

    @Test
    void scalingUsesSpeciesRangesRatherThanAbsoluteMass() {
        var small = fish(Rarity.RARE);
        var large = new FishSpecies("reeled:test_large", Rarity.RARE, Set.of(Habitat.OCEAN), Bait.FISHING,
                100, 300, 10000, 30000, null);
        assertEquals(FishHeldScale.scale(small, new Measurements(20, 200)),
                FishHeldScale.scale(large, new Measurements(200, 20000)));
    }

    private static FishSpecies fish(Rarity rarity) {
        return new FishSpecies("reeled:test", rarity, Set.of(Habitat.RIVER), Bait.FISHING,
                10, 30, 100, 300, null);
    }
}
