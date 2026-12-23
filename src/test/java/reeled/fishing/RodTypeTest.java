package reeled.fishing;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks rod balance and the exact weighted roll used by the fishing session. */
final class RodTypeTest {
    @Test
    void basicAndIronBalanceRemainCompatible() {
        assertEquals(64, RodType.BASIC.durability());
        assertEquals(128, RodType.IRON.durability());
        assertEquals(90, RodType.IRON.fishStamina(100));
        assertEquals(44, RodType.IRON.fishStamina(48));
        assertEquals(22, RodType.IRON.fishStamina(24));
        for (RodType type : RodType.values()) {
            assertEquals(type, RodType.fromId(type.id()));
        }
    }

    /** Normal tiers improve strength globally without changing habitat eligibility or catch weights. */
    @Test
    void normalProgressionUsesTheRequestedStrengthInEveryHabitat() {
        List<RodType> progression = List.of(RodType.IRON, RodType.COPPER, RodType.GOLD,
                RodType.DIAMOND, RodType.NETHERITE);
        int[] strength = {10, 12, 15, 20, 25};
        for (int i = 0; i < progression.size(); i++) {
            RodType rod = progression.get(i);
            assertEquals(strength[i], rod.staminaReductionPercent());
            assertEquals(100 - strength[i], rod.fishStamina(100));
            assertEquals(1, rod.fishStamina(1), "A small fish must still have positive stamina");
        }
    }

    /** Every remaining rod keeps bait/habitat eligibility and rarity intervals identical. */
    @Test
    void normalRodsShareTheSameCatchWeightsInAllWaters() {
        for (RodType rod : RodType.values()) {
            for (Habitat habitat : Habitat.values()) assertPool(rod, habitat);
        }
        for (String removed : List.of("rainforest_rod", "riverwood_rod", "deepwater_rod")) {
            assertEquals(RodType.BASIC, RodType.fromId(removed));
        }
        assertEquals(6, RodType.values().length);
    }
    private static void assertPool(RodType rod, Habitat habitat) {
        var eligible = FishCatalog.SPECIES.stream()
                .filter(fish -> fish.bait() == Bait.WORM && fish.habitats().contains(habitat))
                .toList();
        int total = eligible.stream().mapToInt(fish -> expectedWeight(fish)).sum();
        int start = 0;
        // Checking each interval's endpoints catches shifted boundaries and extra or missing species.
        for (FishSpecies fish : eligible) {
            int end = start + expectedWeight(fish) - 1;
            assertEquals(fish, selectAt(rod, habitat, start, total));
            assertEquals(fish, selectAt(rod, habitat, end, total));
            start = end + 1;
        }
    }

    private static int expectedWeight(FishSpecies fish) {
        return fish.rarity().catchWeight() * (fish.rarity() == Rarity.COMMON ? 100 : 105);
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
