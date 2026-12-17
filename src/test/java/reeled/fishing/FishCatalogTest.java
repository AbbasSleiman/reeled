package reeled.fishing;

import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the catch pool and specimen measurements without starting Minecraft. */
final class FishCatalogTest {
    @Test
    void inlandWaterOnlyOffersMinnow() {
        var selected = FishCatalog.select(Habitat.INLAND, Bait.WORM, new Random(0));
        assertEquals("reeled:minnow", selected.orElseThrow().id());
    }

    @Test
    void deepOceanOffersBothVanillaFishAndReeledFish() {
        int jellyStart = FishSpecies.Rarity.RARE.catchWeight();
        int codStart = jellyStart + FishSpecies.Rarity.EPIC.catchWeight();
        int vanillaSalmonStart = codStart + FishSpecies.Rarity.COMMON.catchWeight();
        int total = vanillaSalmonStart + FishSpecies.Rarity.UNCOMMON.catchWeight();

        assertEquals("reeled:salmon", rollAt(Habitat.DEEP_OCEAN, jellyStart - 1, total));
        assertEquals("reeled:moon_jelly", rollAt(Habitat.DEEP_OCEAN, jellyStart, total));
        assertEquals("minecraft:cod", rollAt(Habitat.DEEP_OCEAN, codStart, total));
        assertEquals("minecraft:salmon", rollAt(Habitat.DEEP_OCEAN, vanillaSalmonStart, total));
    }

    @Test
    void warmOceanOffersTropicalFishAndPufferfish() {
        int tropicalStart = FishSpecies.Rarity.RARE.catchWeight();
        int pufferStart = tropicalStart + FishSpecies.Rarity.UNCOMMON.catchWeight();
        int total = pufferStart + FishSpecies.Rarity.RARE.catchWeight();

        assertEquals("minecraft:tropical_fish", rollAt(Habitat.WARM_OCEAN, tropicalStart, total));
        assertEquals("minecraft:pufferfish", rollAt(Habitat.WARM_OCEAN, pufferStart, total));
    }

    @Test
    void commonCodUsuallyRollSmallerAndCanStillExceedThePullCutoff() {
        FishSpecies cod = FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals("minecraft:cod"))
                .findFirst().orElseThrow();
        Random random = new Random(23);
        int overCutoff = 0;
        for (int i = 0; i < 1000; i++) {
            if (FishingPull.strength(cod.rollMeasurements(random).lengthCm(), cod.rarity()) > 0.0f) {
                overCutoff++;
            }
        }
        assertTrue(overCutoff > 0 && overCutoff < 200);
    }

    @Test
    void measurementsVaryWithinEachSpeciesRange() {
        Random random = new Random(7);
        for (FishSpecies species : FishCatalog.SPECIES) {
            var first = species.rollMeasurements(random);
            boolean changed = false;
            for (int sample = 0; sample < 64; sample++) {
                var fish = species.rollMeasurements(random);
                assertTrue(fish.lengthCm() >= species.minLengthCm() && fish.lengthCm() <= species.maxLengthCm());
                assertTrue(fish.weightGrams() >= species.minWeightGrams() && fish.weightGrams() <= species.maxWeightGrams());
                changed |= !fish.equals(first);
            }
            assertTrue(changed, species.id());
        }
    }

    private static String rollAt(Habitat habitat, int roll, int expectedTotal) {
        Random random = new Random(0) {
            @Override
            public int nextInt(int bound) {
                assertEquals(expectedTotal, bound);
                return roll;
            }
        };
        return FishCatalog.select(habitat, Bait.WORM, random).orElseThrow().id();
    }
}
