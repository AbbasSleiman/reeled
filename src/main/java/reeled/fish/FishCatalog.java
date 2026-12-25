package reeled.fish;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import reeled.fish.FishSpecies.Bait;
import reeled.fish.FishSpecies.Food;
import reeled.fish.FishSpecies.FoodEffect;
import reeled.fish.FishSpecies.Habitat;
import reeled.fish.FishSpecies.Rarity;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactBalance;
import reeled.rod.RodType;

/** Lists the species and selects an eligible fish for a server-side bite. */
public final class FishCatalog {
    private static final int OARFISH_NIGHT_VISION_TICKS = 20 * 20;

    // Ranges are in cm and g. Vanilla fish use native food values.
    public static final List<FishSpecies> SPECIES = List.of(
            new FishSpecies("reeled:minnow", Rarity.COMMON,
                    Set.of(Habitat.INLAND, Habitat.FOREST_WATER, Habitat.LUSH_CAVE, Habitat.RIVER,
                            Habitat.COLD_RIVER, Habitat.SWAMP),
                    Bait.FISHING, 4, 12, 3, 24, new Food(1, 0.1f)),
            new FishSpecies("reeled:salmon", Rarity.RARE,
                    Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 40, 95, 1000, 8500,
                    new Food(3, 0.35f)),
            new FishSpecies("reeled:catfish", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.SWAMP),
                    Bait.FISHING, 25, 95, 300, 10000, new Food(2, 0.25f)),
            new FishSpecies("reeled:moon_jelly", Rarity.EPIC, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 10, 45, 40, 900, null),
            new FishSpecies("reeled:bluegill", Rarity.COMMON,
                    Set.of(Habitat.INLAND, Habitat.FOREST_WATER, Habitat.LUSH_CAVE),
                    Bait.FISHING, 10, 30, 100, 700, new Food(1, 0.2f)),
            new FishSpecies("reeled:brook_trout", Rarity.UNCOMMON, Set.of(Habitat.COLD_RIVER, Habitat.FOREST_WATER),
                    Bait.FISHING, 20, 60, 200, 2500, new Food(2, 0.2f)),
            new FishSpecies("reeled:carp", Rarity.COMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.SWAMP),
                    Bait.FISHING, 25, 80, 1000, 12000, new Food(2, 0.2f)),
            new FishSpecies("reeled:eel", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.WARM_OCEAN),
                    Bait.FISHING, 30, 120, 200, 4000, new Food(2, 0.2f)),
            new FishSpecies("reeled:oarfish", Rarity.RARE, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 100, 800, 5000, 80000, new Food(3, 0.2f, FoodEffect.NIGHT_VISION, OARFISH_NIGHT_VISION_TICKS)),
            new FishSpecies("reeled:glimmer_koi", Rarity.EPIC, Set.of(Habitat.LUSH_CAVE),
                    Bait.FISHING, 20, 90, 500, 10000, null),
            new FishSpecies("minecraft:cod", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 30, 110, 450, 14500, null),
            new FishSpecies("minecraft:tropical_fish", Rarity.UNCOMMON, Set.of(Habitat.WARM_OCEAN),
                    Bait.FISHING, 5, 25, 8, 250, null),
            new FishSpecies("minecraft:pufferfish", Rarity.RARE, Set.of(Habitat.WARM_OCEAN),
                    Bait.FISHING, 10, 45, 75, 2400, null),
            new FishSpecies("reeled:abyssal_lanternfish", Rarity.LEGENDARY, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 30, 85, 500, 6500, null),
            new FishSpecies("reeled:stormfin", Rarity.LEGENDARY, Set.of(Habitat.OCEAN),
                    Bait.FISHING, 65, 160, 2500, 18000, null),
            new FishSpecies("reeled:worldroot_koi", Rarity.WONDROUS, Set.of(Habitat.LUSH_CAVE),
                    Bait.FISHING, 75, 180, 4000, 28000, null),
            new FishSpecies("reeled:guppy", Rarity.COMMON, Set.of(Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 3, 7, 1, 5, new Food(1, 0.2f)),
            new FishSpecies("reeled:roach", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER),
                    Bait.FISHING, 12, 34, 60, 750, new Food(1, 0.2f)),
            new FishSpecies("reeled:dace", Rarity.COMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER),
                    Bait.FISHING, 9, 25, 20, 280, new Food(1, 0.2f)),
            new FishSpecies("reeled:mudfish", Rarity.COMMON, Set.of(Habitat.SWAMP),
                    Bait.FISHING, 12, 40, 60, 950, new Food(1, 0.2f)),
            new FishSpecies("reeled:smelt", Rarity.COMMON, Set.of(Habitat.COLD_RIVER, Habitat.OCEAN),
                    Bait.FISHING, 9, 24, 12, 200, new Food(1, 0.2f)),
            new FishSpecies("reeled:anchovy", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 7, 19, 7, 80, new Food(1, 0.2f)),
            new FishSpecies("reeled:mullet", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 18, 52, 140, 2300, new Food(1, 0.2f)),
            new FishSpecies("reeled:rudd", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.SWAMP),
                    Bait.FISHING, 12, 35, 55, 900, new Food(1, 0.2f)),
            new FishSpecies("reeled:sardine", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 9, 26, 15, 220, new Food(1, 0.2f)),
            new FishSpecies("reeled:chub", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.FOREST_WATER),
                    Bait.FISHING, 19, 60, 100, 3500, new Food(2, 0.25f)),
            new FishSpecies("reeled:grayling", Rarity.UNCOMMON, Set.of(Habitat.COLD_RIVER, Habitat.FOREST_WATER),
                    Bait.FISHING, 20, 55, 120, 2500, new Food(2, 0.25f)),
            new FishSpecies("reeled:pike", Rarity.UNCOMMON, Set.of(Habitat.INLAND, Habitat.COLD_RIVER),
                    Bait.FISHING, 35, 120, 500, 12000, new Food(2, 0.25f)),
            new FishSpecies("reeled:perch", Rarity.UNCOMMON, Set.of(Habitat.INLAND, Habitat.FOREST_WATER),
                    Bait.FISHING, 14, 48, 55, 1900, new Food(2, 0.25f)),
            new FishSpecies("reeled:sturgeon", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER),
                    Bait.FISHING, 55, 180, 1500, 32000, new Food(2, 0.25f)),
            new FishSpecies("reeled:archerfish", Rarity.UNCOMMON, Set.of(Habitat.SWAMP, Habitat.WARM_OCEAN),
                    Bait.FISHING, 10, 30, 25, 550, new Food(2, 0.25f)),
            // Rare catches are edible individual specimens; food follows the existing Rare fish balance.
            new FishSpecies("reeled:barracuda", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 50, 180, 1000, 35000, new Food(3, 0.3f)),
            new FishSpecies("reeled:tuna", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 60, 250, 5000, 180000, new Food(3, 0.3f)),
            new FishSpecies("reeled:swordfish", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 100, 350, 10000, 250000, new Food(3, 0.3f)),
            new FishSpecies("reeled:anglerfish", Rarity.RARE, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 20, 100, 200, 20000, new Food(3, 0.3f)),
            new FishSpecies("reeled:giant_grouper", Rarity.RARE, Set.of(Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 80, 270, 10000, 300000, new Food(3, 0.3f)),
            new FishSpecies("reeled:moray_eel", Rarity.RARE, Set.of(Habitat.WARM_OCEAN),
                    Bait.FISHING, 40, 200, 300, 25000, new Food(3, 0.3f)),
            new FishSpecies("reeled:arctic_char", Rarity.RARE, Set.of(Habitat.COLD_RIVER),
                    Bait.FISHING, 25, 90, 300, 9000, new Food(3, 0.3f)),
            new FishSpecies("reeled:electric_eel", Rarity.RARE, Set.of(Habitat.SWAMP, Habitat.RIVER),
                    Bait.FISHING, 60, 250, 1000, 22000, new Food(3, 0.3f)),
            new FishSpecies("reeled:stingray", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 40, 200, 2000, 100000, new Food(3, 0.3f)),
            new FishSpecies("reeled:giant_oarfish", Rarity.RARE, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 400, 1100, 30000, 250000, new Food(3, 0.3f)),
            // Mythical species still use the existing water habitats and natural bait eligibility.
            new FishSpecies("reeled:abyssal_dragonfish", Rarity.EPIC, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 30, 120, 300, 9000, null),
            new FishSpecies("reeled:crystalfin", Rarity.EPIC, Set.of(Habitat.LUSH_CAVE),
                    Bait.FISHING, 20, 75, 200, 6000, null),
            new FishSpecies("reeled:ember_koi", Rarity.EPIC, Set.of(Habitat.WARM_OCEAN),
                    Bait.FISHING, 30, 100, 500, 12000, null),
            new FishSpecies("reeled:cloud_ray", Rarity.EPIC, Set.of(Habitat.OCEAN),
                    Bait.FISHING, 80, 240, 5000, 80000, null),
            new FishSpecies("reeled:ghost_carp", Rarity.EPIC, Set.of(Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 30, 110, 800, 15000, null),
            new FishSpecies("reeled:leviathan_fry", Rarity.LEGENDARY, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 100, 300, 12000, 150000, null),
            new FishSpecies("reeled:thunderfin", Rarity.LEGENDARY, Set.of(Habitat.OCEAN),
                    Bait.FISHING, 70, 190, 3000, 40000, null),
            new FishSpecies("reeled:sunscale", Rarity.LEGENDARY, Set.of(Habitat.WARM_OCEAN),
                    Bait.FISHING, 60, 160, 2000, 28000, null),
            new FishSpecies("reeled:frost_monarch", Rarity.LEGENDARY, Set.of(Habitat.COLD_RIVER),
                    Bait.FISHING, 80, 220, 5000, 60000, null),
            new FishSpecies("reeled:abyssal_crownfish", Rarity.LEGENDARY, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 50, 150, 1000, 20000, null),
            new FishSpecies("reeled:world_serpent_eel", Rarity.MYTHIC, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 500, 2000, 100000, 1500000, null),
            new FishSpecies("reeled:starwhale_calf", Rarity.MYTHIC, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 200, 600, 100000, 2000000, null),
            new FishSpecies("reeled:phoenixfin", Rarity.MYTHIC, Set.of(Habitat.WARM_OCEAN),
                    Bait.FISHING, 80, 250, 5000, 100000, null),
            new FishSpecies("reeled:the_first_current", Rarity.WONDROUS, Set.of(Habitat.DEEP_OCEAN),
                    Bait.FISHING, 300, 1200, 50000, 1000000, null),
            // Broad, overlapping water habitats keep ordinary fishing spots varied. Ranges use cm and g.
            new FishSpecies("reeled:tench", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 15, 65, 100, 5000, new Food(1, 0.2f)),
            new FishSpecies("reeled:bleak", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.FOREST_WATER),
                    Bait.FISHING, 8, 25, 5, 150, new Food(1, 0.2f)),
            new FishSpecies("reeled:minnow_carp", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 5, 18, 3, 90, new Food(1, 0.2f)),
            new FishSpecies("reeled:killifish", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 3, 15, 1, 40, new Food(1, 0.2f)),
            new FishSpecies("reeled:whitefish", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.COLD_RIVER),
                    Bait.FISHING, 20, 65, 150, 4000, new Food(1, 0.2f)),
            new FishSpecies("reeled:herring", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 15, 40, 50, 800, new Food(1, 0.2f)),
            new FishSpecies("reeled:bluefish", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 20, 90, 200, 9000, new Food(1, 0.2f)),
            new FishSpecies("reeled:sculpin", Rarity.COMMON, Set.of(Habitat.RIVER, Habitat.COLD_RIVER, Habitat.OCEAN),
                    Bait.FISHING, 6, 30, 5, 500, new Food(1, 0.2f)),
            new FishSpecies("reeled:bream", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 15, 65, 100, 5000, new Food(1, 0.2f)),
            new FishSpecies("reeled:shiner", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.FOREST_WATER),
                    Bait.FISHING, 5, 20, 2, 100, new Food(1, 0.2f)),
            new FishSpecies("reeled:goby", Rarity.COMMON, Set.of(Habitat.RIVER, Habitat.SWAMP, Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 4, 25, 2, 200, new Food(1, 0.2f)),
            new FishSpecies("reeled:halfbeak", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 10, 45, 10, 500, new Food(1, 0.2f)),
            new FishSpecies("reeled:needlefish", Rarity.COMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.RIVER),
                    Bait.FISHING, 20, 100, 30, 1500, new Food(1, 0.2f)),
            new FishSpecies("reeled:loach", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.SWAMP, Habitat.LUSH_CAVE),
                    Bait.FISHING, 5, 30, 3, 250, new Food(1, 0.2f)),
            new FishSpecies("reeled:stickleback", Rarity.COMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.COLD_RIVER, Habitat.OCEAN),
                    Bait.FISHING, 3, 12, 1, 25, new Food(1, 0.2f)),
            new FishSpecies("reeled:walleye", Rarity.UNCOMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.COLD_RIVER),
                    Bait.FISHING, 25, 90, 300, 9000, new Food(2, 0.25f)),
            new FishSpecies("reeled:muskellunge", Rarity.UNCOMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.FOREST_WATER),
                    Bait.FISHING, 50, 150, 1000, 25000, new Food(2, 0.25f)),
            new FishSpecies("reeled:zander", Rarity.UNCOMMON, Set.of(Habitat.INLAND, Habitat.RIVER, Habitat.COLD_RIVER),
                    Bait.FISHING, 30, 100, 400, 12000, new Food(2, 0.25f)),
            new FishSpecies("reeled:haddock", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 25, 90, 300, 10000, new Food(2, 0.25f)),
            new FishSpecies("reeled:codling", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 15, 50, 100, 2000, new Food(2, 0.25f)),
            new FishSpecies("reeled:red_snapper", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 25, 90, 300, 12000, new Food(2, 0.25f)),
            new FishSpecies("reeled:clownfish", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 5, 18, 3, 100, new Food(2, 0.25f)),
            new FishSpecies("reeled:lionfish", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 15, 45, 100, 1500, new Food(2, 0.25f)),
            new FishSpecies("reeled:triggerfish", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 15, 60, 100, 4000, new Food(2, 0.25f)),
            new FishSpecies("reeled:piranha", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.SWAMP, Habitat.INLAND),
                    Bait.FISHING, 12, 45, 80, 2500, new Food(2, 0.25f)),
            new FishSpecies("reeled:arowana", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.SWAMP, Habitat.FOREST_WATER),
                    Bait.FISHING, 30, 120, 400, 10000, new Food(2, 0.25f)),
            new FishSpecies("reeled:paddlefish", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.INLAND),
                    Bait.FISHING, 50, 180, 1500, 40000, new Food(2, 0.25f)),
            new FishSpecies("reeled:gar", Rarity.UNCOMMON, Set.of(Habitat.RIVER, Habitat.INLAND, Habitat.SWAMP),
                    Bait.FISHING, 40, 200, 600, 50000, new Food(2, 0.25f)),
            new FishSpecies("reeled:coelacanth", Rarity.UNCOMMON, Set.of(Habitat.DEEP_OCEAN, Habitat.OCEAN),
                    Bait.FISHING, 80, 200, 10000, 90000, new Food(2, 0.25f)),
            new FishSpecies("reeled:opah", Rarity.UNCOMMON, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 50, 200, 5000, 150000, new Food(2, 0.25f)),
            new FishSpecies("reeled:blue_marlin", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 120, 450, 20000, 600000, new Food(3, 0.3f)),
            new FishSpecies("reeled:sailfish", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 100, 340, 10000, 100000, new Food(3, 0.3f)),
            new FishSpecies("reeled:mahi_mahi", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN),
                    Bait.FISHING, 40, 200, 1000, 40000, new Food(3, 0.3f)),
            new FishSpecies("reeled:giant_trevally", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 60, 170, 3000, 80000, new Food(3, 0.3f)),
            new FishSpecies("reeled:goliath_tigerfish", Rarity.RARE, Set.of(Habitat.RIVER, Habitat.INLAND),
                    Bait.FISHING, 50, 150, 2000, 50000, new Food(3, 0.3f)),
            new FishSpecies("reeled:giant_mekong_catfish", Rarity.RARE, Set.of(Habitat.RIVER, Habitat.INLAND, Habitat.SWAMP),
                    Bait.FISHING, 100, 300, 10000, 300000, new Food(3, 0.3f)),
            new FishSpecies("reeled:greenland_shark", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 150, 600, 50000, 1000000, new Food(3, 0.3f)),
            new FishSpecies("reeled:goblin_shark", Rarity.RARE, Set.of(Habitat.DEEP_OCEAN, Habitat.OCEAN),
                    Bait.FISHING, 100, 400, 10000, 200000, new Food(3, 0.3f)),
            new FishSpecies("reeled:ocellated_icefish", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 20, 60, 100, 2000, new Food(3, 0.3f)),
            new FishSpecies("reeled:giant_sunfish", Rarity.RARE, Set.of(Habitat.OCEAN, Habitat.WARM_OCEAN, Habitat.DEEP_OCEAN),
                    Bait.FISHING, 100, 330, 50000, 2300000, new Food(3, 0.3f))
    );

    private FishCatalog() {}

    /** Gives each eligible species a share of the roll proportional to its rarity's catch weight. */
    public static Optional<FishSpecies> select(Habitat habitat, Bait bait, RandomGenerator random) {
        return select(habitat, bait, RodType.BASIC, false, random);
    }

    /** Keeps the existing selection entrypoint; rod strength affects fights, never catch eligibility or rarity. */
    public static Optional<FishSpecies> select(Habitat habitat, Bait bait, RodType rod, boolean jungle,
                                               RandomGenerator random) {
        return select(habitat, bait, random, null, 0, 0, false, false);
    }

    /** Applies Fortune, Luck, and spot weights only after the ordinary habitat/bait filter. */
    public static Optional<FishSpecies> select(Habitat habitat, Bait bait, RandomGenerator random,
            reeled.artifact.Artifact fortune, int streak, int luck, boolean night, boolean spot) {
        if (bait != Bait.FISHING) return Optional.empty();
        List<FishSpecies> eligible = SPECIES.stream()
                .filter(species -> bait.satisfies(species.bait()) && species.habitats().contains(habitat))
                .toList();
        int totalWeight = eligible.stream().mapToInt(species -> reeled.artifact.ArtifactBalance.weight(species.rarity(), fortune, streak, luck, night, spot)).sum();
        if (totalWeight <= 0) {
            return Optional.empty();
        }

        int roll = random.nextInt(totalWeight);
        for (FishSpecies species : eligible) {
            roll -= reeled.artifact.ArtifactBalance.weight(species.rarity(), fortune, streak, luck, night, spot);
            if (roll < 0) {
                return Optional.of(species);
            }
        }
        throw new IllegalStateException("Fish roll fell outside the eligible catch weights");
    }
}
