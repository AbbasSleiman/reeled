package reeled.fishing;

import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the catch pool and specimen measurements without starting Minecraft. */
final class FishCatalogTest {
    @Test
    void catchesStackThroughRare() {
        assertEquals(64, Rarity.COMMON.maxStackSize());
        assertEquals(64, Rarity.UNCOMMON.maxStackSize());
        assertEquals(64, Rarity.RARE.maxStackSize());
        assertEquals(1, Rarity.EPIC.maxStackSize());
        assertEquals(1, Rarity.LEGENDARY.maxStackSize());
        assertEquals(1, Rarity.MYTHIC.maxStackSize());
        assertEquals(1, Rarity.WONDROUS.maxStackSize());
    }

    @Test
    void tropicalFishAndPufferfishHaveNoCookingFormsOrRecipes() {
        for (String name : new String[] {"tropical_fish", "pufferfish"}) {
            var fish = FishCatalog.SPECIES.stream().filter(species -> species.id().equals("minecraft:" + name))
                    .findFirst().orElseThrow();
            assertFalse(fish.canCook(), name);
            for (String method : new String[] {"smelting", "smoking", "campfire_cooking"}) {
                String path = "/data/reeled/recipes/cooked_" + name + "_from_" + method + ".json";
                assertNull(getClass().getResource(path), path);
            }
        }
        assertNotNull(getClass().getResource("/data/reeled/recipes/cooked_salmon_from_smelting.json"));
    }

    @Test
    void rosterHasSixteenSpeciesAndSalmonHasNoFoodEffect() {
        assertEquals(16, FishCatalog.SPECIES.size());
        var salmon = FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals("reeled:salmon"))
                .findFirst().orElseThrow();
        assertNull(salmon.foodOverride().effect());
        assertTrue(salmon.canCook());
    }

    @Test
    void inlandWaterOffersMinnowAndBluegill() {
        int common = wormWeight(Rarity.COMMON);
        assertEquals("reeled:minnow", rollAt(Habitat.INLAND, 0, 2 * common));
        assertEquals("reeled:bluegill", rollAt(Habitat.INLAND, common, 2 * common));
    }

    @Test
    void lushCavesIncludeGlimmerKoiAsACollectionCatch() {
        int koiStart = 2 * wormWeight(Rarity.COMMON);
        int worldrootStart = koiStart + wormWeight(Rarity.EPIC);
        int total = worldrootStart + wormWeight(Rarity.WONDROUS);
        assertEquals("reeled:glimmer_koi", rollAt(Habitat.LUSH_CAVE, koiStart, total));
        assertEquals("reeled:worldroot_koi", rollAt(Habitat.LUSH_CAVE, worldrootStart, total));
        assertTrue(FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals("reeled:glimmer_koi"))
                .allMatch(fish -> fish.foodOverride() == null));
    }

    @Test
    void brookTroutCanBiteInFrozenRiversAndForestWaters() {
        assertTrue(canBite("reeled:brook_trout", Habitat.COLD_RIVER));
        assertTrue(canBite("reeled:brook_trout", Habitat.FOREST_WATER));
        assertFalse(canBite("reeled:brook_trout", Habitat.WARM_OCEAN));
    }

    @Test
    void deepOceanOffersBothVanillaFishAndReeledFish() {
        int jellyStart = wormWeight(Rarity.RARE);
        int oarfishStart = jellyStart + wormWeight(Rarity.EPIC);
        int codStart = oarfishStart + wormWeight(Rarity.RARE);
        int lanternfishStart = codStart + wormWeight(Rarity.COMMON);
        int total = lanternfishStart + wormWeight(Rarity.LEGENDARY);
        assertEquals("reeled:abyssal_lanternfish", rollAt(Habitat.DEEP_OCEAN, lanternfishStart, total));

        assertEquals("reeled:salmon", rollAt(Habitat.DEEP_OCEAN, jellyStart - 1, total));
        assertEquals("reeled:moon_jelly", rollAt(Habitat.DEEP_OCEAN, jellyStart, total));
        assertEquals("reeled:oarfish", rollAt(Habitat.DEEP_OCEAN, oarfishStart, total));
        assertEquals("minecraft:cod", rollAt(Habitat.DEEP_OCEAN, codStart, total));
        assertFalse(FishCatalog.SPECIES.stream().anyMatch(fish -> fish.id().equals("minecraft:salmon")));
    }

    @Test
    void warmOceanOffersTropicalFishAndPufferfish() {
        int eelStart = wormWeight(Rarity.RARE);
        int tropicalStart = eelStart + wormWeight(Rarity.UNCOMMON);
        int pufferStart = tropicalStart + wormWeight(Rarity.UNCOMMON);
        int total = pufferStart + wormWeight(Rarity.RARE);

        assertEquals("reeled:eel", rollAt(Habitat.WARM_OCEAN, eelStart, total));
        assertEquals("minecraft:tropical_fish", rollAt(Habitat.WARM_OCEAN, tropicalStart, total));
        assertEquals("minecraft:pufferfish", rollAt(Habitat.WARM_OCEAN, pufferStart, total));
    }

    @Test
    void newCollectionFishUseTheirOwnHabitatsAndCannotCookOrStack() {
        assertCollectionFish("reeled:abyssal_lanternfish", Rarity.LEGENDARY, Habitat.DEEP_OCEAN);
        assertCollectionFish("reeled:stormfin", Rarity.LEGENDARY, Habitat.OCEAN);
        assertCollectionFish("reeled:worldroot_koi", Rarity.WONDROUS, Habitat.LUSH_CAVE);

        int stormfinStart = wormWeight(Rarity.RARE) + wormWeight(Rarity.COMMON);
        assertEquals("reeled:stormfin", rollAt(Habitat.OCEAN, stormfinStart,
                stormfinStart + wormWeight(Rarity.LEGENDARY)));
    }

    private static void assertCollectionFish(String id, Rarity rarity, Habitat habitat) {
        var species = FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals(id)).findFirst().orElseThrow();
        assertEquals(rarity, species.rarity());
        assertEquals(1, rarity.maxStackSize());
        assertEquals(Set.of(habitat), species.habitats());
        assertEquals(Bait.WORM, species.bait());
        assertNull(species.foodOverride());
        assertFalse(species.canCook());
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

    private static int wormWeight(Rarity rarity) {
        return rarity.catchWeight() * (rarity == Rarity.COMMON ? 100 : 105);
    }

    private static boolean canBite(String id, Habitat habitat) {
        return FishCatalog.SPECIES.stream()
                .anyMatch(fish -> fish.id().equals(id) && fish.bait() == Bait.WORM && fish.habitats().contains(habitat));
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
