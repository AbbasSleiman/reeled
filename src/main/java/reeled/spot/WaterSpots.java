package reeled.spot;

import net.minecraft.world.PersistentState;
import net.minecraft.world.Heightmap;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.nbt.NbtCompound;

/** One tiny saved record per dimension. Searching happens at most once per day, in one player's loaded chunk. */
public final class WaterSpots extends PersistentState {
    private long lastEpoch = Long.MIN_VALUE, expires;
    private BlockPos center;
    /** Retrieves the state belonging to this dimension, never a static collection of loaded chunks. */
    public static WaterSpots get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(WaterSpots::read, WaterSpots::new, "reeled_favorable_spot");
    }
    /** Consumes the interval before searching, including omitted spots and unsuitable chunks. */
    public void refresh(ServerWorld world, ServerPlayerEntity player) {
        long now = world.getTime();
        if (!SpotRules.shouldRefresh(lastEpoch, now)) return;
        lastEpoch = SpotRules.epoch(now); center = null; expires = 0; markDirty();
        if (world.random.nextDouble() >= SpotRules.SPAWN_CHANCE) return;
        int chunkX = player.getChunkPos().x, chunkZ = player.getChunkPos().z;
        if (!world.getChunkManager().isChunkLoaded(chunkX, chunkZ)) return;
        // The server game thread cannot unload this checked chunk between these bounded reads.
        for (int attempt = 0; attempt < SpotRules.SEARCH_ATTEMPTS; attempt++) {
            int x = chunkX * 16 + (3 + world.random.nextInt(10)), z = chunkZ * 16 + (3 + world.random.nextInt(10));
            BlockPos pos = new BlockPos(x, world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z);
            if (patchFits(world, pos)) { center = pos; expires = SpotRules.expiry(now); return; }
        }
    }
    /** Nine water checks per candidate keep the complete patch inside water and inside the same loaded chunk. */
    private static boolean patchFits(ServerWorld world, BlockPos center) {
        for (int dx = -2; dx <= 2; dx += 2) for (int dz = -2; dz <= 2; dz += 2)
            if (!fishable(world, center.add(dx, 0, dz))) return false;
        return true;
    }
    /** Fishable surface water is loaded, open above, and at least two water blocks deep. */
    public static boolean fishable(ServerWorld world, BlockPos pos) {
        return world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                && world.getFluidState(pos).isIn(FluidTags.WATER)
                && world.getFluidState(pos.down()).isIn(FluidTags.WATER) && world.isAir(pos.up());
    }
    /** Expired spots remain absent until the next interval, rather than rerolling every query. */
    public BlockPos active(ServerWorld world) { return center != null && world.getTime() < expires ? center : null; }
    /** Supplies the absolute expiry for client rendering without persisting any client state. */
    public long expires() { return expires; }
    /** Checks only the active disc, not the rest of the world. */
    public boolean contains(ServerWorld world, double x, double y, double z) {
        BlockPos pos = active(world);
        return pos != null && SpotRules.contains(x - (pos.getX() + 0.5), y - (pos.getY() + 1), z - (pos.getZ() + 0.5));
    }
    /** Saves just the last refresh interval, optional position, and expiry. */
    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putLong("epoch", lastEpoch); nbt.putLong("expires", expires);
        if (center != null) nbt.putLong("center", center.asLong());
        return nbt;
    }
    /** Restores omissions as well as active spots, preventing rerolls after a reload. */
    private static WaterSpots read(NbtCompound nbt) {
        WaterSpots state = new WaterSpots();
        state.lastEpoch = nbt.contains("epoch") ? nbt.getLong("epoch") : Long.MIN_VALUE;
        state.expires = nbt.getLong("expires");
        if (nbt.contains("center")) state.center = BlockPos.fromLong(nbt.getLong("center"));
        return state;
    }
}
