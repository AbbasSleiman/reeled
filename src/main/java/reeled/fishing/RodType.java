package reeled.fishing;

import reeled.fishing.FishSpecies.Habitat;
import reeled.fishing.FishSpecies.Rarity;

/** Defines the durability and server-side advantages shared by fishing, tooltips, and item registration. */
public enum RodType {
    BASIC("fishing_rod", 64, 0),
    IRON("iron_fishing_rod", 128, 10),
    RAINFOREST("rainforest_rod", 64, 0),
    RIVERWOOD("riverwood_rod", 64, 0),
    DEEPWATER("deepwater_rod", 64, 0);

    public static final int HABITAT_BONUS_PERCENT = 15;
    private static final RodType[] TYPES = values();

    private final String id;
    private final int durability;
    private final int staminaReductionPercent;

    RodType(String id, int durability, int staminaReductionPercent) {
        this.id = id;
        this.durability = durability;
        this.staminaReductionPercent = staminaReductionPercent;
    }

    public String id() {
        return id;
    }

    public int durability() {
        return durability;
    }

    public int staminaReductionPercent() {
        return staminaReductionPercent;
    }

    int fishStamina(int base) {
        // Round up so small stamina pools never get a larger reduction than advertised.
        return base - base * staminaReductionPercent / 100;
    }

    public boolean hasHabitatBonus(Habitat habitat, boolean jungle) {
        return switch (this) {
            case RAINFOREST -> habitat == Habitat.FOREST_WATER || (habitat == Habitat.INLAND && jungle);
            case RIVERWOOD -> habitat == Habitat.RIVER || habitat == Habitat.COLD_RIVER;
            case DEEPWATER -> habitat == Habitat.DEEP_OCEAN;
            default -> false;
        };
    }

    int catchWeight(Rarity rarity, boolean matchingHabitat) {
        int base = rarity.catchWeight();
        if (!matchingHabitat) {
            return base;
        }
        // Scale all eligible weights to preserve fractional gains even for the rarest species.
        return base * (rarity == Rarity.COMMON ? 100 : 100 + HABITAT_BONUS_PERCENT);
    }

    public static RodType fromId(String id) {
        for (RodType rod : TYPES) {
            if (rod.id.equals(id)) {
                return rod;
            }
        }
        return BASIC;
    }
}
