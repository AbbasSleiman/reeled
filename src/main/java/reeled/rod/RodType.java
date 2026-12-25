package reeled.rod;



/** Defines the durability and server-side advantages shared by fishing, tooltips, and item registration. */
public enum RodType {
    BASIC("fishing_rod", 64, 0),
    IRON("iron_fishing_rod", 128, 10),
    COPPER("copper_fishing_rod", 128, 12),
    GOLD("gold_fishing_rod", 128, 15),
    DIAMOND("diamond_fishing_rod", 128, 20),
    NETHERITE("netherite_fishing_rod", 128, 25);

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

    public int fishStamina(int base) {
        // Round up so small stamina pools never get a larger reduction than advertised.
        return base - base * staminaReductionPercent / 100;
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
