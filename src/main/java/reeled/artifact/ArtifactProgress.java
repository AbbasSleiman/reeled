package reeled.artifact;

import net.minecraft.world.PersistentState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtElement;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

/** Player-owned cooldowns and dry streaks survive reconnects and cannot be reset by swapping equipment. */
public final class ArtifactProgress extends PersistentState {
    private final Map<UUID, ArtifactLedger> players = new HashMap<>();
    /** Uses one overworld save and clock even when a player travels between dimensions. */
    public static ArtifactProgress get(ServerPlayerEntity player) {
        return player.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(ArtifactProgress::read, ArtifactProgress::new, "reeled_artifact_progress");
    }
    /** Returns a bounded streak shared across all of this player's rods. */
    public int streak(ServerPlayerEntity player) { return data(player).streak(); }
    /** Synchronizes cooldown duration using the same monotonic clock that enforces it. */
    public long remaining(ServerPlayerEntity player, Artifact artifact) {
        return data(player).remaining(artifact, player.getServer().getOverworld().getTime());
    }
    /** Counts actual successful catches, resetting at Rare or higher. */
    public void caught(ServerPlayerEntity player, boolean rare) {
        data(player).caught(rare);
        markDirty();
    }
    /** Atomically starts a cooldown when an effect actually fires, never when merely equipped. */
    public boolean use(ServerPlayerEntity player, Artifact artifact, int cooldown) {
        long now = player.getServer().getOverworld().getTime();
        if (!data(player).use(artifact, now, cooldown)) return false;
        player.sendMessage(net.minecraft.text.Text.translatable("artifact.reeled.cooldown_started", net.minecraft.text.Text.translatable("item.reeled." + artifact.id()), cooldown / 20), true);
        markDirty();
        return true;
    }
    /** Creates only records for players who use the feature. */
    private ArtifactLedger data(ServerPlayerEntity player) { return players.computeIfAbsent(player.getUuid(), id -> new ArtifactLedger()); }
    /** Saves only the small records belonging to players who have caught fish or used cooldowns. */
    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        players.forEach((id, values) -> { NbtCompound entry = new NbtCompound(); values.snapshot().forEach(entry::putLong); entry.putUuid("player", id); list.add(entry); });
        nbt.put("players", list);
        return nbt;
    }
    /** Restores values without executing effects or scheduling ticks. */
    private static ArtifactProgress read(NbtCompound nbt) {
        ArtifactProgress state = new ArtifactProgress();
        NbtList list = nbt.getList("players", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) { NbtCompound e = list.getCompound(i); if (e.containsUuid("player")) { Map<String, Long> values = new HashMap<>(); for (String key : e.getKeys()) if (e.contains(key, NbtElement.NUMBER_TYPE)) values.put(key, e.getLong(key)); state.players.put(e.getUuid("player"), new ArtifactLedger(values)); } }
        return state;
    }
}
