package reeled.fishing;

import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks natural bait probabilities and the cost of each fight outcome. */
final class NaturalBaitTest {
    @Test
    void eachBaitBoostsRarerFishWithoutChangingTheEligiblePool() {
        for (Bait bait : Bait.values()) {
            int total = FishCatalog.SPECIES.stream().filter(fish -> fish.habitats().contains(Habitat.DEEP_OCEAN))
                    .mapToInt(fish -> fish.rarity().catchWeight()).sum();
            var fish = FishCatalog.select(Habitat.DEEP_OCEAN, bait, new Random(0) {
                @Override
                public int nextInt(int bound) {
                    assertTrue(bound > total * 100);
                    return bound - 1;
                }
            }).orElseThrow();
            assertEquals("reeled:abyssal_lanternfish", fish.id());
            for (int seed = 0; seed < 100; seed++) {
                assertTrue(FishCatalog.select(Habitat.RIVER, bait, new Random(seed)).orElseThrow()
                        .habitats().contains(Habitat.RIVER));
            }
        }
    }

    @Test
    void onlyLandingSpendsOneBait() {
        assertEquals(1, ReelFight.baitCost(ReelFight.Outcome.CAUGHT));
        assertEquals(0, ReelFight.baitCost(ReelFight.Outcome.ONGOING));
        assertEquals(0, ReelFight.baitCost(ReelFight.Outcome.ESCAPED));
        assertEquals(0, ReelFight.baitCost(ReelFight.Outcome.LINE_SNAPPED));
    }
}
