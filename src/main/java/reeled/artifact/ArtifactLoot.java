package reeled.artifact;

import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/** Adds only the three fourth-tier artifacts to existing chest pools and successful fishing rewards. */
public final class ArtifactLoot {
    public static final float CHEST_CHANCE = 0.04f;
    private static final List<Artifact> RARE = List.of(Artifact.SPECIMEN_WHISPERER, Artifact.NIGHTGLASS_CHARM, Artifact.BORROWED_MOMENT);
    private static final Set<String> CHESTS = Set.of("chests/simple_dungeon", "chests/abandoned_mineshaft", "chests/shipwreck_treasure", "chests/buried_treasure");
    private ArtifactLoot() {}
    /** Appends a pool instead of replacing vanilla or other mods' chest loot. */
    public static void register() {
        LootTableEvents.MODIFY.register((resources, manager, id, builder, source) -> {
            if (!source.isBuiltin() || !id.getNamespace().equals("minecraft") || !CHESTS.contains(id.getPath())) return;
            var pool = LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
                    .conditionally(RandomChanceLootCondition.builder(CHEST_CHANCE));
            for (Artifact artifact : RARE) pool.with(ItemEntry.builder(ArtifactItems.item(artifact)));
            builder.pool(pool);
        });
    }
    /** Resolves one independent, bounded rare-artifact roll after an actual successful landing. */
    public static void fishingReward(ServerPlayerEntity player) {
        if (player.getRandom().nextDouble() < ArtifactBalance.FISH_ARTIFACT_CHANCE)
            player.getInventory().offerOrDrop(new ItemStack(ArtifactItems.item(RARE.get(player.getRandom().nextInt(RARE.size())))));
    }
}
