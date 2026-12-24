package reeled.artifact;

import reeled.fishing.FishSpecies.Rarity;

/** Named first-wave tuning values and pure rarity/quality calculations. No world searches occur here. */
public final class ArtifactBalance {
    public static final int GILDED_PERCENT = 20, STARFALL_PERCENT = 15, NIGHT_PERCENT = 25;
    public static final int KNOT_STEP_PERCENT = 2, KNOT_CAP_PERCENT = 30, LUCK_PERCENT_PER_LEVEL = 10;
    public static final int SPOT_RARITY_PERCENT = 25;
    public static final double SPOT_QUALITY_LIFT = 0.15, TWIN_CHANCE = 0.20, FISH_ARTIFACT_CHANCE = 0.01;
    public static final int AUTO_LAND_DELAY = 20, HOURGLASS_COOLDOWN = 2 * 60 * 20;
    public static final int SECOND_CHANCE_COOLDOWN = 3 * 60 * 20, SECOND_CHANCE_EXTRA_TICKS = 10 * 20;
    public static final int BORROWED_PAUSE_TICKS = 40, BORROWED_COOLDOWN = 90 * 20;
    private ArtifactBalance() {}

    /** Luck, Fortune, and spots multiply only eligible higher-rarity weights; plain bait adds nothing. */
    public static int weight(Rarity rarity, Artifact fortune, int streak, int luck, boolean night, boolean spot) {
        double weight = rarity.catchWeight() * 100.0;
        if (rarity == Rarity.COMMON) return (int) weight;
        int bonus = fortune == Artifact.GILDED_SCALE ? GILDED_PERCENT
                : fortune == Artifact.STARFALL_BEAD && rarity.ordinal() >= Rarity.EPIC.ordinal() ? STARFALL_PERCENT
                : fortune == Artifact.FORTUNE_KNOT ? Math.min(KNOT_CAP_PERCENT, Math.max(0, streak) * KNOT_STEP_PERCENT)
                : fortune == Artifact.NIGHTGLASS_CHARM && night ? NIGHT_PERCENT : 0;
        weight *= 1 + Math.max(0, Math.min(10, luck)) * LUCK_PERCENT_PER_LEVEL / 100.0;
        weight *= 1 + bonus / 100.0;
        if (spot) weight *= 1 + SPOT_RARITY_PERCENT / 100.0;
        return (int) Math.round(weight);
    }

    /** A quality lift moves a measurement toward its species maximum, never outside its valid range. */
    public static int improve(int value, int min, int max, double lift) {
        return Math.max(min, Math.min(max, value + (int) Math.round((max - value) * Math.max(0, Math.min(1, lift)))));
    }
}
