package reeled.fishing;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks rod balance and the exact weighted roll used by the fishing session. */
final class RodTypeTest {
    @Test
    void ironIsSturdierAndOnlyIronReducesFishStamina() {
        assertEquals(64, RodType.BASIC.durability());
        assertEquals(128, RodType.IRON.durability());
        assertEquals(90, RodType.IRON.fishStamina(100));
        assertEquals(44, RodType.IRON.fishStamina(48));
        assertEquals(22, RodType.IRON.fishStamina(24));
        for (RodType specialty : List.of(RodType.RAINFOREST, RodType.RIVERWOOD, RodType.DEEPWATER)) {
            assertEquals(RodType.BASIC.durability(), specialty.durability());
            assertEquals(100, specialty.fishStamina(100));
        }
        for (RodType type : RodType.values()) {
            assertEquals(type, RodType.fromId(type.id()));
        }
    }

    @Test
    void matchingWatersShareTheSameBonusAndUnmatchedWaterKeepsVanillaWeights() {
        assertTrue(RodType.RAINFOREST.hasHabitatBonus(Habitat.FOREST_WATER, false));
        assertTrue(RodType.RAINFOREST.hasHabitatBonus(Habitat.INLAND, true));
        assertFalse(RodType.RAINFOREST.hasHabitatBonus(Habitat.INLAND, false));
        assertTrue(RodType.RIVERWOOD.hasHabitatBonus(Habitat.RIVER, false));
        assertTrue(RodType.RIVERWOOD.hasHabitatBonus(Habitat.COLD_RIVER, false));
        assertFalse(RodType.DEEPWATER.hasHabitatBonus(Habitat.OCEAN, false));
        assertPool(RodType.RAINFOREST, Habitat.FOREST_WATER, true);
        assertPool(RodType.RIVERWOOD, Habitat.RIVER, true);
        assertPool(RodType.DEEPWATER, Habitat.DEEP_OCEAN, true);
        assertPool(RodType.DEEPWATER, Habitat.RIVER, false);
        assertPool(RodType.RIVERWOOD, Habitat.DEEP_OCEAN, false);
        assertPool(RodType.IRON, Habitat.DEEP_OCEAN, false);
    }

    private static void assertPool(RodType rod, Habitat habitat, boolean matching) {
        var eligible = FishCatalog.SPECIES.stream()
                .filter(fish -> fish.bait() == Bait.WORM && fish.habitats().contains(habitat))
                .toList();
        int total = eligible.stream().mapToInt(fish -> expectedWeight(fish, matching)).sum();
        int start = 0;
        // Checking each interval's endpoints catches shifted boundaries and extra or missing species.
        for (FishSpecies fish : eligible) {
            int end = start + expectedWeight(fish, matching) - 1;
            assertEquals(fish, selectAt(rod, habitat, start, total));
            assertEquals(fish, selectAt(rod, habitat, end, total));
            start = end + 1;
        }
    }

    private static int expectedWeight(FishSpecies fish, boolean matching) {
        int multiplier = matching ? (fish.rarity() == Rarity.COMMON ? 100 : 115) : 1;
        return fish.rarity().catchWeight() * multiplier * (fish.rarity() == Rarity.COMMON ? 100 : 105);
    }

    private static FishSpecies selectAt(RodType rod, Habitat habitat, int roll, int total) {
        return FishCatalog.select(habitat, Bait.WORM, rod, false, new Random(0) {
            @Override
            public int nextInt(int bound) {
                assertEquals(total, bound);
                return roll;
            }
        }).orElseThrow();
    }
}
