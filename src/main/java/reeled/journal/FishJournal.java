package reeled.journal;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtElement;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies;
import reeled.item.ReeledItems;

/** World-saved personal records; the server owns updates and sends read-only snapshots to clients. */
public final class FishJournal extends PersistentState {
    public static final Identifier OPEN = new Identifier(Reeled.MOD_ID, "journal_open");
    private final Map<UUID, Map<String, Record>> players = new HashMap<>();

    public record Record(int count, int longestCm, int heaviestGrams) {}

    public static FishJournal get(ServerPlayerEntity player) {
        return player.getServerWorld().getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(FishJournal::read, FishJournal::new, "reeled_fish_journal");
    }

    public void record(ServerPlayerEntity player, FishSpecies species, FishSpecies.Measurements size) {
        Map<String, Record> fish = players.computeIfAbsent(player.getUuid(), id -> new HashMap<>());
        Record old = fish.getOrDefault(species.id(), new Record(0, 0, 0));
        fish.put(species.id(), new Record(old.count + 1, Math.max(old.longestCm, size.lengthCm()), Math.max(old.heaviestGrams, size.weightGrams())));
        markDirty();
    }

    public Record get(UUID player, String fishId) { return players.getOrDefault(player, Map.of()).getOrDefault(fishId, new Record(0, 0, 0)); }

    public static PacketByteBuf snapshot(ServerPlayerEntity player) {
        PacketByteBuf buf = PacketByteBufs.create();
        FishJournal state = get(player);
        buf.writeVarInt(FishCatalog.SPECIES.size());
        for (FishSpecies species : FishCatalog.SPECIES) {
            Record r = state.get(player.getUuid(), species.id());
            buf.writeString(species.id()).writeVarInt(r.count).writeVarInt(r.longestCm).writeVarInt(r.heaviestGrams);
        }
        return buf;
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        players.forEach((uuid, records) -> records.forEach((id, r) -> {
            NbtCompound entry = new NbtCompound(); entry.putUuid("player", uuid); entry.putString("fish", id);
            entry.putInt("count", r.count); entry.putInt("longest", r.longestCm); entry.putInt("heaviest", r.heaviestGrams); list.add(entry);
        }));
        nbt.put("records", list); return nbt;
    }

    private static FishJournal read(NbtCompound nbt) {
        FishJournal state = new FishJournal(); NbtList list = nbt.getList("records", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) { NbtCompound e = list.getCompound(i); if (!e.containsUuid("player")) continue;
            String fish = e.getString("fish"); if (FishCatalog.SPECIES.stream().noneMatch(s -> s.id().equals(fish))) continue;
            state.players.computeIfAbsent(e.getUuid("player"), id -> new HashMap<>()).put(fish,
                    new Record(Math.max(0,e.getInt("count")), Math.max(0,e.getInt("longest")), Math.max(0,e.getInt("heaviest"))));
        } return state;
    }
}
