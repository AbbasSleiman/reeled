package reeled.debug;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import reeled.fish.FishSpecies.Rarity;
import reeled.fish.FishCatalog;
import reeled.fish.FishSpecies;

/** Temporary manual playtest override. It never registers or alters an item in the world. */
public final class FishingPlaytest {
    private static final boolean ENABLED = Boolean.getBoolean("reeled.playtest.cycle");
    private static final String MYTHIC_PREVIEW = "ReeledPlaytestMythic";
    private static final Rarity[] TIERS = {
            Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY, Rarity.MYTHIC, Rarity.WONDROUS
    };
    private static final String[] SPECIES = {
            "reeled:salmon", "reeled:glimmer_koi", "reeled:abyssal_lanternfish", "reeled:stormfin", "reeled:worldroot_koi"
    };
    private static final Map<ServerPlayerEntity, Integer> STEPS = new WeakHashMap<>();

    private FishingPlaytest() {}

    public static boolean enabled() {
        return ENABLED;
    }

    public static Rarity rarity(ServerPlayerEntity player) {
        return TIERS[STEPS.getOrDefault(player, 0)];
    }

    public static FishSpecies species(ServerPlayerEntity player) {
        String id = SPECIES[STEPS.getOrDefault(player, 0)];
        return FishCatalog.SPECIES.stream().filter(fish -> fish.id().equals(id)).findFirst().orElseThrow();
    }

    public static void advance(ServerPlayerEntity player) {
        if (ENABLED) {
            STEPS.put(player, (STEPS.getOrDefault(player, 0) + 1) % TIERS.length);
        }
    }

    public static ItemStack visualStack(ServerPlayerEntity player, ItemStack caught) {
        ItemStack visual = new ItemStack(caught.getItem());
        if (ENABLED && rarity(player) == Rarity.MYTHIC) {
            visual.getOrCreateNbt().putBoolean(MYTHIC_PREVIEW, true);
        }
        return visual;
    }

    public static Rarity visualRarity(ItemStack visual, Rarity normal) {
        return visual.hasNbt() && visual.getNbt().getBoolean(MYTHIC_PREVIEW) ? Rarity.MYTHIC : normal;
    }
}
