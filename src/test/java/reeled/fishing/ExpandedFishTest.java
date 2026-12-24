package reeled.fishing;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the forty edible additions and overlapping catch pools without a Minecraft world. */
final class ExpandedFishTest {
    private static final Map<Rarity, List<String>> ADDED = Map.of(
            Rarity.COMMON, List.of("tench", "bleak", "minnow_carp", "killifish", "whitefish", "herring",
                    "bluefish", "sculpin", "bream", "shiner", "goby", "halfbeak", "needlefish", "loach", "stickleback"),
            Rarity.UNCOMMON, List.of("walleye", "muskellunge", "zander", "haddock", "codling", "red_snapper",
                    "clownfish", "lionfish", "triggerfish", "piranha", "arowana", "paddlefish", "gar", "coelacanth", "opah"),
            Rarity.RARE, List.of("blue_marlin", "sailfish", "mahi_mahi", "giant_trevally", "goliath_tigerfish",
                    "giant_mekong_catfish", "greenland_shark", "goblin_shark", "ocellated_icefish", "giant_sunfish"));

    @Test
    void allFortyHaveDistinctDefinitionsAndFollowExistingFoodAndStackRules() {
        assertEquals(40, ADDED.values().stream().mapToInt(List::size).sum());
        for (var group : ADDED.entrySet()) {
            Rarity rarity = group.getKey();
            for (String name : group.getValue()) {
                FishSpecies fish = fish(name);
                assertEquals(rarity, fish.rarity(), name);
                assertEquals(Bait.FISHING, fish.bait(), name);
                assertTrue(fish.canCook(), name);
                assertEquals(rarity == Rarity.COMMON ? 1 : rarity == Rarity.UNCOMMON ? 2 : 3,
                        fish.foodOverride().hunger(), name);
                assertEquals(rarity == Rarity.COMMON ? 0.2f : rarity == Rarity.UNCOMMON ? 0.25f : 0.3f,
                        fish.foodOverride().saturationModifier(), name);
                assertEquals(rarity == Rarity.RARE ? 1 : 64, fish.rarity().maxStackSize(), name);
                assertTrue(fish.minLengthCm() > 0 && fish.minLengthCm() < fish.maxLengthCm(), name);
                assertTrue(fish.minWeightGrams() > 0 && fish.minWeightGrams() < fish.maxWeightGrams(), name);
                assertEquals(1, FishCatalog.SPECIES.stream().filter(value -> value.id().equals(fish.id())).count());
            }
        }
    }

    @Test
    void additionsShareMultipleHabitatsWithExistingCatches() {
        for (var group : ADDED.values()) {
            for (String name : group) {
                FishSpecies fish = fish(name);
                assertTrue(fish.habitats().size() >= 2, name);
                for (Habitat habitat : fish.habitats()) {
                    assertTrue(FishCatalog.SPECIES.subList(0, 55).stream()
                            .anyMatch(existing -> existing.habitats().contains(habitat)), name + " in " + habitat);
                }
            }
        }
        for (String name : List.of("tench", "bream", "walleye", "piranha", "goliath_tigerfish")) {
            assertTrue(fish(name).habitats().contains(Habitat.RIVER), name);
            assertTrue(fish(name).habitats().contains(Habitat.INLAND), name);
            assertFalse(fish(name).habitats().contains(Habitat.OCEAN), name);
        }
        for (String name : List.of("herring", "haddock", "coelacanth", "greenland_shark", "goblin_shark")) {
            assertTrue(fish(name).habitats().contains(Habitat.OCEAN), name);
            assertTrue(fish(name).habitats().contains(Habitat.DEEP_OCEAN), name);
            assertFalse(fish(name).habitats().contains(Habitat.RIVER), name);
        }
    }

    private static FishSpecies fish(String name) {
        return FishCatalog.SPECIES.stream().filter(value -> value.id().equals("reeled:" + name))
                .findFirst().orElseThrow();
    }
}
