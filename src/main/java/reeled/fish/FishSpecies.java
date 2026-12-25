package reeled.fish;

import java.util.Locale;
import java.util.Set;
import java.util.random.RandomGenerator;
import reeled.artifact.ArtifactBalance;

/** Defines shared species traits and rolls the measurements of an individual catch. */
public record FishSpecies(String id, Rarity rarity, Set<Habitat> habitats, Bait bait,
                          int minLengthCm, int maxLengthCm, int minWeightGrams, int maxWeightGrams,
                          Food foodOverride) {
    /** Reeled foods can cook, and native Cod uses its existing cooking recipes. */
    public boolean canCook() {
        return foodOverride != null || id.equals("minecraft:cod");
    }

    /** Preserves the ordinary specimen distribution when no quality modifier is present. */
    public Measurements rollMeasurements(RandomGenerator random) { return rollMeasurements(random, 0); }

    /** Lifts both size and weight inside a favorable spot without exceeding species limits. */
    public Measurements rollMeasurements(RandomGenerator random, double quality) {
        double size = random.nextDouble();
        // Bias Common catches toward the lower end without removing the largest possible specimens.
        if (rarity == Rarity.COMMON) {
            size = size * size * size;
        }
        int lengthCm = minLengthCm + (int) Math.round((maxLengthCm - minLengthCm) * size);
        // Length and weight share a size roll, with some independent variation in weight.
        double weightFraction = 0.8 * size + 0.2 * random.nextDouble();
        int weightGrams = minWeightGrams + (int) Math.round((maxWeightGrams - minWeightGrams) * weightFraction);
        return new Measurements(reeled.artifact.ArtifactBalance.improve(lengthCm, minLengthCm, maxLengthCm, quality), reeled.artifact.ArtifactBalance.improve(weightGrams, minWeightGrams, maxWeightGrams, quality));
    }

    public enum Rarity {
        COMMON(1800, 64), UNCOMMON(350, 64), RARE(120, 1), EPIC(10, 1),
        LEGENDARY(4, 1), MYTHIC(2, 1), WONDROUS(1, 1);

        private final int catchWeight;
        private final int maxStackSize;

        Rarity(int catchWeight, int maxStackSize) {
            this.catchWeight = catchWeight;
            this.maxStackSize = maxStackSize;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public int catchWeight() {
            return catchWeight;
        }

        public int maxStackSize() {
            return maxStackSize;
        }
    }

    public enum Habitat {
        INLAND, FOREST_WATER, LUSH_CAVE, RIVER, COLD_RIVER, SWAMP, OCEAN, WARM_OCEAN, DEEP_OCEAN
    }

    public enum Bait {
        FISHING("fishing_bait"), WORM("worm"), CRICKET("cricket"), GRUB("grub");

        private final String id;

        Bait(String id) {
            this.id = id;

        }

        private static final Bait[] TYPES = values();

        public static Bait byId(String id) {
            for (Bait bait : TYPES) {
                if (bait.id.equals(id)) return bait;
            }
            return null;
        }

        public String id() {
            return id;
        }

        // Existing species require ordinary water bait. Future special requirements can match explicitly here.
        boolean satisfies(Bait required) {
            return this == FISHING;
        }

    }

    public enum FoodEffect {
        NIGHT_VISION
    }

    /** Custom raw food value and an optional effect shared with its cooked form. */
    public record Food(int hunger, float saturationModifier, FoodEffect effect, int effectTicks) {
        public Food(int hunger, float saturationModifier) {
            this(hunger, saturationModifier, null, 0);
        }
    }

    public record Measurements(int lengthCm, int weightGrams) {}
}
