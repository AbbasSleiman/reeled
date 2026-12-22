package reeled.fishing;

import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies the planned roster, individual food rules, and every habitat/bait selection boundary. */
final class PlannedFishTest {
    @Test
    void rareFishAreEdibleIndividualsInTheirPlannedWaters() {
        assertFish("barracuda", Rarity.RARE, Habitat.OCEAN, Habitat.WARM_OCEAN);
        assertFish("tuna", Rarity.RARE, Habitat.OCEAN, Habitat.DEEP_OCEAN);
        assertFish("swordfish", Rarity.RARE, Habitat.OCEAN, Habitat.DEEP_OCEAN);
        assertFish("anglerfish", Rarity.RARE, Habitat.DEEP_OCEAN);
        assertFish("giant_grouper", Rarity.RARE, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN);
        assertFish("moray_eel", Rarity.RARE, Habitat.WARM_OCEAN);
        assertFish("arctic_char", Rarity.RARE, Habitat.COLD_RIVER);
        assertFish("electric_eel", Rarity.RARE, Habitat.SWAMP, Habitat.RIVER);
        assertFish("stingray", Rarity.RARE, Habitat.OCEAN, Habitat.WARM_OCEAN);
        assertFish("giant_oarfish", Rarity.RARE, Habitat.DEEP_OCEAN);
    }

    @Test
    void upperTiersAreInedibleCollectionCatches() {
        assertFish("abyssal_dragonfish", Rarity.EPIC, Habitat.DEEP_OCEAN);
        assertFish("crystalfin", Rarity.EPIC, Habitat.LUSH_CAVE);
        assertFish("ember_koi", Rarity.EPIC, Habitat.WARM_OCEAN);
        assertFish("cloud_ray", Rarity.EPIC, Habitat.OCEAN);
        assertFish("ghost_carp", Rarity.EPIC, Habitat.SWAMP, Habitat.FOREST_WATER);
        assertFish("leviathan_fry", Rarity.LEGENDARY, Habitat.DEEP_OCEAN);
        assertFish("thunderfin", Rarity.LEGENDARY, Habitat.OCEAN);
        assertFish("sunscale", Rarity.LEGENDARY, Habitat.WARM_OCEAN);
        assertFish("frost_monarch", Rarity.LEGENDARY, Habitat.COLD_RIVER);
        assertFish("abyssal_crownfish", Rarity.LEGENDARY, Habitat.DEEP_OCEAN);
        assertFish("world_serpent_eel", Rarity.MYTHIC, Habitat.DEEP_OCEAN);
        assertFish("starwhale_calf", Rarity.MYTHIC, Habitat.OCEAN, Habitat.DEEP_OCEAN);
        assertFish("phoenixfin", Rarity.MYTHIC, Habitat.WARM_OCEAN);
        assertFish("the_first_current", Rarity.WONDROUS, Habitat.DEEP_OCEAN);
        assertEquals(55, FishCatalog.SPECIES.stream().map(FishSpecies::id).distinct().count());
    }

    @Test
    void everyEligibleSpeciesOwnsExactlyItsWeightedIntervalForEveryHabitatAndBait() {
        for (Habitat habitat : Habitat.values()) {
            for (Bait bait : Bait.values()) {
                List<FishSpecies> pool = FishCatalog.SPECIES.stream()
                        .filter(fish -> fish.habitats().contains(habitat) && bait.satisfies(fish.bait())).toList();
                int total = pool.stream().mapToInt(fish -> weight(fish, bait)).sum();
                int start = 0;
                for (FishSpecies fish : pool) {
                    int end = start + weight(fish, bait) - 1;
                    assertEquals(fish, select(habitat, bait, start, total));
                    assertEquals(fish, select(habitat, bait, end, total));
                    start = end + 1;
                }
                assertEquals(total, start);
            }
        }
    }

    private static void assertFish(String name, Rarity rarity, Habitat... habitats) {
        var fish = FishCatalog.SPECIES.stream().filter(value -> value.id().equals("reeled:" + name))
                .findFirst().orElseThrow();
        assertEquals(rarity, fish.rarity(), name);
        assertEquals(Set.of(habitats), fish.habitats(), name);
        assertEquals(Bait.WORM, fish.bait(), name);
        assertEquals(1, fish.rarity().maxStackSize(), name);
        assertTrue(fish.minLengthCm() > 0 && fish.maxLengthCm() > fish.minLengthCm(), name);
        assertTrue(fish.minWeightGrams() > 0 && fish.maxWeightGrams() > fish.minWeightGrams(), name);
        if (rarity == Rarity.RARE) {
            assertTrue(fish.canCook(), name);
            assertEquals(3, fish.foodOverride().hunger(), name);
            assertEquals(0.3f, fish.foodOverride().saturationModifier(), name);
        } else {
            assertNull(fish.foodOverride(), name);
            assertFalse(fish.canCook(), name);
        }
    }

    private static int weight(FishSpecies fish, Bait bait) {
        return fish.rarity().catchWeight() * bait.weightMultiplier(fish.rarity());
    }

    private static FishSpecies select(Habitat habitat, Bait bait, int roll, int total) {
        return FishCatalog.select(habitat, bait, new Random(0) {
            @Override public int nextInt(int bound) {
                assertEquals(total, bound);
                return roll;
            }
        }).orElseThrow();
    }
}
