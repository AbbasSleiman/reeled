package reeled.foraging;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Server-owned insect supplies saved per dimension and block position, shared by all players. */
final class InsectStock extends PersistentState {
    private final InsectGathering gathering;

    private InsectStock() {
        this(new InsectGathering());
    }

    private InsectStock(InsectGathering gathering) {
        this.gathering = gathering;
    }

    /** Loads this dimension's sparse ledger without retaining unloaded worlds in static maps. */
    static InsectStock get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(InsectStock::read, InsectStock::new,
                "reeled_insect_stock");
    }

    /** Reserves the initial supply, but spends nothing until the sweep actually drops an insect. */
    boolean canSweep(ServerWorld world, BlockPos pos) {
        long key = pos.asLong();
        if (!gathering.known(key)) markDirty();
        return gathering.remaining(key, world.random::nextInt) > 0;
    }

    /** Records one successful sweep; exhausted positions remain exhausted across reloads. */
    void consume(BlockPos pos) {
        if (gathering.consume(pos.asLong())) markDirty();
    }

    /** Stores touched positions only; replacing blocks does not refill an exhausted location. */
    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList entries = new NbtList();
        gathering.snapshot().forEach((pos, count) -> {
            NbtCompound entry = new NbtCompound();
            entry.putLong("pos", pos);
            entry.putInt("remaining", count);
            entries.add(entry);
        });
        nbt.put("blocks", entries);
        return nbt;
    }

    /** Validates the saved ledger while retaining zero supplies as permanent depletion records. */
    private static InsectStock read(NbtCompound nbt) {
        Map<Long, Integer> saved = new HashMap<>();
        NbtList entries = nbt.getList("blocks", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < entries.size(); i++) {
            NbtCompound entry = entries.getCompound(i);
            if (entry.contains("pos", NbtElement.LONG_TYPE)
                    && entry.contains("remaining", NbtElement.INT_TYPE)) {
                saved.put(entry.getLong("pos"), entry.getInt("remaining"));
            }
        }
        return new InsectStock(new InsectGathering(saved));
    }
}
