package reeled.fishing;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.FishSpecies.Food;
import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

/** Lists the starter species and selects an eligible species for a server-side bite. */
public final class FishCatalog {
    private static final int SALMON_WATER_BREATHING_TICKS = 20 * 10;

    // Each entry gives length in cm, weight in g, and an optional food override. Vanilla fish use native food values.
    public static final List<FishSpecies> SPECIES = List.of(
            new FishSpecies("reeled:minnow", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.SWAMP),
                    Bait.WORM, 4, 12, 3, 24, new Food(1, 0.1f, 0)),
            new FishSpecies("reeled:salmon", Rarity.RARE,
                    Set.of(Habitat.RIVER, Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.WORM, 40, 95, 1000, 8500, new Food(3, 0.35f, SALMON_WATER_BREATHING_TICKS)),
            new FishSpecies("reeled:catfish", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.SWAMP),
                    Bait.WORM, 25, 95, 300, 10000, new Food(2, 0.25f, 0)),
            new FishSpecies("reeled:moon_jelly", Rarity.EPIC, Set.of(Habitat.DEEP_OCEAN),
                    Bait.WORM, 10, 45, 40, 900, null),
            new FishSpecies("minecraft:cod", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.WORM, 30, 110, 450, 14500, null),
            new FishSpecies("minecraft:salmon", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.WORM, 30, 85, 600, 6500, null),
            new FishSpecies("minecraft:tropical_fish", Rarity.UNCOMMON, Set.of(Habitat.WARM_OCEAN),
                    Bait.WORM, 5, 25, 8, 250, null),
            new FishSpecies("minecraft:pufferfish", Rarity.RARE, Set.of(Habitat.WARM_OCEAN),
                    Bait.WORM, 10, 45, 75, 2400, null)
    );

    private FishCatalog() {}

    /** Gives each eligible species a share of the roll proportional to its rarity's catch weight. */
    public static Optional<FishSpecies> select(Habitat habitat, Bait bait, RandomGenerator random) {
        List<FishSpecies> eligible = SPECIES.stream()
                .filter(species -> species.bait() == bait && species.habitats().contains(habitat))
                .toList();
        int totalWeight = eligible.stream().mapToInt(species -> species.rarity().catchWeight()).sum();
        if (totalWeight <= 0) {
            return Optional.empty();
        }

        int roll = random.nextInt(totalWeight);
        for (FishSpecies species : eligible) {
            roll -= species.rarity().catchWeight();
            if (roll < 0) {
                return Optional.of(species);
            }
        }
        throw new IllegalStateException("Fish roll fell outside the eligible catch weights");
    }
}
