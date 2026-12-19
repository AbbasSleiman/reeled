package reeled.fishing;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Food;
import reeled.fishing.FishSpecies.FoodEffect;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

/** Lists the species and selects an eligible fish for a server-side bite. */
public final class FishCatalog {
    private static final int OARFISH_NIGHT_VISION_TICKS = 20 * 20;

    // Ranges are in cm and g. Vanilla fish use native food values.
    public static final List<FishSpecies> SPECIES = List.of(
            new FishSpecies("reeled:minnow", Rarity.COMMON,
                    Set.of(Habitat.INLAND, Habitat.FOREST_WATER, Habitat.LUSH_CAVE, Habitat.RIVER,
                            Habitat.COLD_RIVER, Habitat.SWAMP),
                    Bait.WORM, 4, 12, 3, 24, new Food(1, 0.1f)),
            new FishSpecies("reeled:salmon", Rarity.RARE,
                    Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.WORM, 40, 95, 1000, 8500,
                    new Food(3, 0.35f)),
            new FishSpecies("reeled:catfish", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.SWAMP),
                    Bait.WORM, 25, 95, 300, 10000, new Food(2, 0.25f)),
            new FishSpecies("reeled:moon_jelly", Rarity.EPIC, Set.of(Habitat.DEEP_OCEAN),
                    Bait.WORM, 10, 45, 40, 900, null),
            new FishSpecies("reeled:bluegill", Rarity.COMMON,
                    Set.of(Habitat.INLAND, Habitat.FOREST_WATER, Habitat.LUSH_CAVE),
                    Bait.WORM, 10, 30, 100, 700, new Food(1, 0.2f)),
            new FishSpecies("reeled:brook_trout", Rarity.UNCOMMON, Set.of(Habitat.COLD_RIVER, Habitat.FOREST_WATER),
                    Bait.WORM, 20, 60, 200, 2500, new Food(2, 0.2f)),
            new FishSpecies("reeled:carp", Rarity.COMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.SWAMP),
                    Bait.WORM, 25, 80, 1000, 12000, new Food(2, 0.2f)),
            new FishSpecies("reeled:eel", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.WARM_OCEAN),
                    Bait.WORM, 30, 120, 200, 4000, new Food(2, 0.2f)),
            new FishSpecies("reeled:oarfish", Rarity.RARE, Set.of(Habitat.DEEP_OCEAN),
                    Bait.WORM, 100, 800, 5000, 80000, new Food(3, 0.2f, FoodEffect.NIGHT_VISION, OARFISH_NIGHT_VISION_TICKS)),
            new FishSpecies("reeled:glimmer_koi", Rarity.EPIC, Set.of(Habitat.LUSH_CAVE),
                    Bait.WORM, 20, 90, 500, 10000, null),
            new FishSpecies("minecraft:cod", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.WORM, 30, 110, 450, 14500, null),
            new FishSpecies("minecraft:tropical_fish", Rarity.UNCOMMON, Set.of(Habitat.WARM_OCEAN),
                    Bait.WORM, 5, 25, 8, 250, null),
            new FishSpecies("minecraft:pufferfish", Rarity.RARE, Set.of(Habitat.WARM_OCEAN),
                    Bait.WORM, 10, 45, 75, 2400, null),
            new FishSpecies("reeled:abyssal_lanternfish", Rarity.LEGENDARY, Set.of(Habitat.DEEP_OCEAN),
                    Bait.WORM, 30, 85, 500, 6500, null),
            new FishSpecies("reeled:stormfin", Rarity.LEGENDARY, Set.of(Habitat.OCEAN),
                    Bait.WORM, 65, 160, 2500, 18000, null),
            new FishSpecies("reeled:worldroot_koi", Rarity.WONDROUS, Set.of(Habitat.LUSH_CAVE),
                    Bait.WORM, 75, 180, 4000, 28000, null)
    );

    private FishCatalog() {}

    /** Gives each eligible species a share of the roll proportional to its rarity's catch weight. */
    public static Optional<FishSpecies> select(Habitat habitat, Bait bait, RandomGenerator random) {
        return select(habitat, bait, RodType.BASIC, false, random);
    }

    /** Adjusts the weights only after bait and habitat have determined the eligible species. */
    public static Optional<FishSpecies> select(Habitat habitat, Bait bait, RodType rod, boolean jungle,
                                               RandomGenerator random) {
        boolean matchingHabitat = rod.hasHabitatBonus(habitat, jungle);
        List<FishSpecies> eligible = SPECIES.stream()
                .filter(species -> bait.satisfies(species.bait()) && species.habitats().contains(habitat))
                .toList();
        int totalWeight = eligible.stream().mapToInt(species -> rod.catchWeight(species.rarity(), matchingHabitat) * bait.weightMultiplier(species.rarity())).sum();
        if (totalWeight <= 0) {
            return Optional.empty();
        }

        int roll = random.nextInt(totalWeight);
        for (FishSpecies species : eligible) {
            roll -= rod.catchWeight(species.rarity(), matchingHabitat) * bait.weightMultiplier(species.rarity());
            if (roll < 0) {
                return Optional.of(species);
            }
        }
        throw new IllegalStateException("Fish roll fell outside the eligible catch weights");
    }
}
