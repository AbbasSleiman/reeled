package reeled.fish;

import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import reeled.fish.FishSpecies.Bait;
import reeled.fish.FishSpecies.Habitat;
import reeled.fish.FishSpecies.Rarity;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import reeled.fishing.FishingPull;

/** Checks the catch pool and specimen measurements without starting Minecraft. */
final class FishCatalogTest {
    @Test
    void onlyCommonAndUncommonCatchesStack() {
        assertEquals(64, Rarity.COMMON.maxStackSize());
        assertEquals(64, Rarity.UNCOMMON.maxStackSize());
        assertEquals(1, Rarity.RARE.maxStackSize());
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
                String path = "/data/reeled/recipes/fish/" + (method.equals("campfire_cooking") ? "campfire" : method) + "/cooked_" + name + "_from_" + method + ".json";
                assertNull(getClass().getResource(path), path);
            }
        }
        assertNotNull(getClass().getResource("/data/reeled/recipes/fish/smelting/cooked_salmon_from_smelting.json"));
    }

    @Test
    void rosterHasNinetyFiveSpeciesAndSalmonHasNoFoodEffect() {
        assertEquals(95, FishCatalog.SPECIES.size());
        var salmon = FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals("reeled:salmon"))
                .findFirst().orElseThrow();
        assertNull(salmon.foodOverride().effect());
        assertTrue(salmon.canCook());
    }

    @Test
    void inlandWaterOffersMinnowAndBluegill() {
        int common = wormWeight(Rarity.COMMON);
        assertEquals("reeled:minnow", rollAt(Habitat.INLAND, 0, totalWeight(Habitat.INLAND)));
        assertEquals("reeled:bluegill", rollAt(Habitat.INLAND, common, totalWeight(Habitat.INLAND)));
    }

    @Test
    void lushCavesIncludeGlimmerKoiAsACollectionCatch() {
        int koiStart = 2 * wormWeight(Rarity.COMMON);
        int worldrootStart = koiStart + wormWeight(Rarity.EPIC);
        int total = totalWeight(Habitat.LUSH_CAVE);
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
        int total = totalWeight(Habitat.DEEP_OCEAN);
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
        int total = totalWeight(Habitat.WARM_OCEAN);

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
                totalWeight(Habitat.OCEAN)));
    }

    private static void assertCollectionFish(String id, Rarity rarity, Habitat habitat) {
        var species = FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals(id)).findFirst().orElseThrow();
        assertEquals(rarity, species.rarity());
        assertEquals(1, rarity.maxStackSize());
        assertEquals(Set.of(habitat), species.habitats());
        assertEquals(Bait.FISHING, species.bait());
        assertNull(species.foodOverride());
        assertFalse(species.canCook());
    }

    @Test
    void commonCodUsuallyRollSmallerAndCanStillExceedThePullCutoff() {
        FishSpecies cod = FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals("minecraft:cod"))
                .findFirst().orElseThrow();
        Random random = new Random(23);
        int overCutoff = 0, overOldCutoff = 0;
        for (int i = 0; i < 1000; i++) {
            int length = cod.rollMeasurements(random).lengthCm();
            if (length > 80) overOldCutoff++;
            if (FishingPull.strength(length, cod.rarity()) > 0.0f) {
                overCutoff++;
            }
        }
        assertTrue(overOldCutoff > 0 && overOldCutoff < 200);
        assertTrue(overCutoff > overOldCutoff && overCutoff < 1000);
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

    @Test
    void expandedFishHaveTheExpectedRaritiesAndWormCatchPools() {
        assertAddedFish("guppy", Rarity.COMMON, Habitat.SWAMP, Habitat.FOREST_WATER);
        assertAddedFish("roach", Rarity.COMMON, Habitat.INLAND, Habitat.RIVER);
        assertAddedFish("dace", Rarity.COMMON, Habitat.RIVER, Habitat.COLD_RIVER);
        assertAddedFish("mudfish", Rarity.COMMON, Habitat.SWAMP);
        assertAddedFish("smelt", Rarity.COMMON, Habitat.COLD_RIVER, Habitat.OCEAN);
        assertAddedFish("anchovy", Rarity.COMMON, Habitat.OCEAN, Habitat.WARM_OCEAN);
        assertAddedFish("mullet", Rarity.COMMON, Habitat.OCEAN, Habitat.WARM_OCEAN);
        assertAddedFish("rudd", Rarity.COMMON, Habitat.INLAND, Habitat.SWAMP);
        assertAddedFish("sardine", Rarity.COMMON, Habitat.OCEAN, Habitat.WARM_OCEAN);
        assertAddedFish("chub", Rarity.UNCOMMON, Habitat.RIVER, Habitat.FOREST_WATER);
        assertAddedFish("grayling", Rarity.UNCOMMON, Habitat.COLD_RIVER, Habitat.FOREST_WATER);
        assertAddedFish("pike", Rarity.UNCOMMON, Habitat.INLAND, Habitat.COLD_RIVER);
        assertAddedFish("perch", Rarity.UNCOMMON, Habitat.INLAND, Habitat.FOREST_WATER);
        assertAddedFish("sturgeon", Rarity.UNCOMMON, Habitat.RIVER, Habitat.COLD_RIVER);
        assertAddedFish("archerfish", Rarity.UNCOMMON, Habitat.SWAMP, Habitat.WARM_OCEAN);
    }

    private static void assertAddedFish(String path, Rarity rarity, Habitat... habitats) {
        String id = "reeled:" + path;
        var fish = FishCatalog.SPECIES.stream().filter(species -> species.id().equals(id)).findFirst().orElseThrow();
        assertEquals(rarity, fish.rarity(), id);
        assertEquals(Set.of(habitats), fish.habitats(), id);
        assertEquals(Bait.FISHING, fish.bait(), id);
        assertEquals(1, FishCatalog.SPECIES.stream().filter(species -> species.id().equals(id)).count(), id);
        assertEquals(64, fish.rarity().maxStackSize(), id);
        assertTrue(fish.minLengthCm() > 0 && fish.maxLengthCm() > fish.minLengthCm(), id);
        assertTrue(fish.minWeightGrams() > 0 && fish.maxWeightGrams() > fish.minWeightGrams(), id);
        for (Habitat habitat : Habitat.values()) {
            assertEquals(Set.of(habitats).contains(habitat), canBite(id, habitat), id + " in " + habitat);
        }
        assertTrue(fish.canCook(), id);
        assertEquals(rarity == Rarity.COMMON ? 1 : 2, fish.foodOverride().hunger(), id);

        for (Habitat habitat : habitats) {
            var pool = FishCatalog.SPECIES.stream()
                    .filter(species -> Bait.FISHING.satisfies(species.bait()) && species.habitats().contains(habitat))
                    .toList();
            int total = pool.stream().mapToInt(species -> wormWeight(species.rarity())).sum();
            int firstRoll = pool.subList(0, pool.indexOf(fish)).stream()
                    .mapToInt(species -> wormWeight(species.rarity())).sum();
            assertEquals(id, rollAt(habitat, firstRoll, total));
        }
    }

    private static int totalWeight(Habitat habitat) {
        return FishCatalog.SPECIES.stream().filter(fish -> fish.habitats().contains(habitat))
                .mapToInt(fish -> wormWeight(fish.rarity())).sum();
    }

    private static int wormWeight(Rarity rarity) {
        return rarity.catchWeight() * 100;
    }

    private static boolean canBite(String id, Habitat habitat) {
        return FishCatalog.SPECIES.stream()
                .anyMatch(fish -> fish.id().equals(id) && fish.bait() == Bait.FISHING && fish.habitats().contains(habitat));
    }

    private static String rollAt(Habitat habitat, int roll, int expectedTotal) {
        Random random = new Random(0) {
            @Override
            public int nextInt(int bound) {
                assertEquals(expectedTotal, bound);
                return roll;
            }
        };
        return FishCatalog.select(habitat, Bait.FISHING, random).orElseThrow().id();
    }
}
