package reeled.fishing;

import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fish.FishSpecies.Bait;
import reeled.fish.FishSpecies.Habitat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import reeled.fish.FishCatalog;
import reeled.fishing.ReelFight;

/** Checks natural bait probabilities and the cost of each fight outcome. */
final class NaturalBaitTest {
    @Test
    void ordinaryFishingBaitHasNoHiddenRarityBonus() {
        for (Bait bait : java.util.List.of(Bait.FISHING)) {
            int total = FishCatalog.SPECIES.stream().filter(fish -> fish.habitats().contains(Habitat.DEEP_OCEAN))
                    .mapToInt(fish -> fish.rarity().catchWeight()).sum();
            var fish = FishCatalog.select(Habitat.DEEP_OCEAN, bait, new Random(0) {
                @Override
                public int nextInt(int bound) {
                    assertEquals(total * 100, bound);
                    return bound - 1;
                }
            }).orElseThrow();
            assertEquals("reeled:giant_sunfish", fish.id());
            for (int seed = 0; seed < 100; seed++) {
                assertTrue(FishCatalog.select(Habitat.RIVER, bait, new Random(seed)).orElseThrow()
                        .habitats().contains(Habitat.RIVER));
            }
        }
    }

    /** Insects are recipe ingredients, never alternate bait types or rarity upgrades. */
    @Test void insectsCannotDirectlyHookFish() {
        for (Bait insect : java.util.List.of(Bait.WORM, Bait.CRICKET, Bait.GRUB))
            assertTrue(FishCatalog.select(Habitat.RIVER, insect, new Random(1)).isEmpty());
    }

    @Test
    void onlyLandingSpendsOneBait() {
        assertEquals(1, ReelFight.baitCost(ReelFight.Outcome.CAUGHT));
        assertEquals(0, ReelFight.baitCost(ReelFight.Outcome.ONGOING));
        assertEquals(0, ReelFight.baitCost(ReelFight.Outcome.ESCAPED));
        assertEquals(0, ReelFight.baitCost(ReelFight.Outcome.LINE_SNAPPED));
    }
}
