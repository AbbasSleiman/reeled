package reeled.spot;

import net.minecraft.world.PersistentState;
import net.minecraft.world.Heightmap;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import reeled.fishing.LoadedRaycast;

/** One bounded group per dimension. Searching happens at most once per day, in one player's loaded chunk. */
public final class WaterSpots extends PersistentState {
    private static final int PLACEMENT_VERSION = 1;
    private long lastEpoch = Long.MIN_VALUE, expires;
    private final java.util.List<Patch> patches = new java.util.ArrayList<>();
    public record Patch(BlockPos center, float radius) {}
    /** Retrieves the state belonging to this dimension, never a static collection of loaded chunks. */
    public static WaterSpots get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(WaterSpots::read, WaterSpots::new, "reeled_favorable_spot");
    }
    /** Waits for observed water before spending the day's sole chance roll and placement search. */
    public void refresh(ServerWorld world, ServerPlayerEntity player) {
        long now = world.getTime();
        if (!SpotRules.shouldRefresh(lastEpoch, now)) return;
        int chunkX = player.getChunkPos().x, chunkZ = player.getChunkPos().z;
        if (!world.getChunkManager().isChunkLoaded(chunkX, chunkZ)) return;
        BlockPos anchor = observedWater(world, player);
        if (!SpotRules.shouldSearch(lastEpoch, now, anchor != null)) return;
        lastEpoch = SpotRules.epoch(now); patches.clear(); expires = 0; markDirty();
        if (world.random.nextDouble() >= SpotRules.SPAWN_CHANCE) return;
        // The server game thread cannot unload this checked chunk between these bounded reads.
        int target = 2 + world.random.nextInt(SpotRules.MAX_SPOTS - 1);
        int rotation = world.random.nextInt(SpotRules.SEARCH_ATTEMPTS);
        var checked = new java.util.HashSet<SpotRules.Position>();
        for (int attempt = 0; attempt < SpotRules.SEARCH_ATTEMPTS && patches.size() < target; attempt++) {
            float radius = 1.25f + world.random.nextFloat() * 1.5f;
            var local = SpotRules.candidate(attempt, anchor.getX() & 15, anchor.getZ() & 15, rotation);
            if (!checked.add(local)) continue;
            int x = chunkX * 16 + local.x(), z = chunkZ * 16 + local.z();
            BlockPos pos = new BlockPos(x, world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z);
            if (patches.stream().anyMatch(p -> Math.hypot(x - p.center.getX(), z - p.center.getZ())
                    < radius + p.radius + 0.75)) continue;
            if (patchFits(world, pos, Math.round(radius * 0.75f))) {
                patches.add(new Patch(pos, radius));
                expires = SpotRules.expiry(now);
            }
        }
    }
    /** One heightmap column and, if needed, a short interaction ray, only while a daily search is pending. */
    private static BlockPos observedWater(ServerWorld world, ServerPlayerEntity player) {
        BlockPos below = surface(world, player.getBlockX(), player.getBlockZ());
        if (Math.abs(player.getY() - below.getY()) <= WaterInsight.REVELATION_REACH && fishable(world, below)) return below;
        HitResult target = LoadedRaycast.cast(player, WaterInsight.REVELATION_REACH, true);
        if (target instanceof BlockHitResult hit && target.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            if ((pos.getX() >> 4) == player.getChunkPos().x && (pos.getZ() >> 4) == player.getChunkPos().z
                    && fishable(world, pos) && surface(world, pos.getX(), pos.getZ()).equals(pos)) return pos;
        }
        return null;
    }
    /** Callers have already verified that this single heightmap column belongs to a loaded chunk. */
    private static BlockPos surface(ServerWorld world, int x, int z) {
        return new BlockPos(x, world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z);
    }
    /** Nine water checks per candidate keep the complete patch inside water and inside the same loaded chunk. */
    private static boolean patchFits(ServerWorld world, BlockPos center, int step) {
        for (int dx = -step; dx <= step; dx += step) for (int dz = -step; dz <= step; dz += step)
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
    public java.util.List<Patch> active(ServerWorld world) {
        return world.getTime() < expires ? java.util.List.copyOf(patches) : java.util.List.of();
    }
    /** Supplies the absolute expiry for client rendering without persisting any client state. */
    public long expires() { return expires; }
    public boolean contains(ServerWorld world, double x, double y, double z) {
        if (world.getTime() >= expires) return false;
        for (Patch patch : patches) {
            BlockPos pos = patch.center;
            if (SpotRules.contains(x - pos.getX() - 0.5, y - pos.getY() - 1, z - pos.getZ() - 0.5, patch.radius)) return true;
        }
        return false;
    }
    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putInt("placement_version", PLACEMENT_VERSION);
        nbt.putLong("epoch", lastEpoch); nbt.putLong("expires", expires);
        nbt.putInt("count", patches.size());
        for (int i = 0; i < patches.size(); i++) {
            nbt.putLong("center" + i, patches.get(i).center.asLong());
            nbt.putFloat("radius" + i, patches.get(i).radius);
        }
        return nbt;
    }
    /** Restores omissions as well as active spots, preventing rerolls after a reload. */
    static WaterSpots read(NbtCompound nbt) {
        WaterSpots state = new WaterSpots();
        state.lastEpoch = nbt.contains("epoch") ? nbt.getLong("epoch") : Long.MIN_VALUE;
        state.expires = nbt.getLong("expires");
        if (nbt.contains("center")) {
            state.patches.add(new Patch(BlockPos.fromLong(nbt.getLong("center")), (float) SpotRules.RADIUS));
        } else for (int i = 0; i < Math.min(SpotRules.MAX_SPOTS, nbt.getInt("count")); i++) {
            float radius = nbt.getFloat("radius" + i);
            if (radius > 0 && radius <= SpotRules.RADIUS && nbt.contains("center" + i))
                state.patches.add(new Patch(BlockPos.fromLong(nbt.getLong("center" + i)), radius));
        }
        state.lastEpoch = SpotRules.restoredEpoch(state.lastEpoch, !state.patches.isEmpty(), nbt.getInt("placement_version"));
        if (nbt.getInt("placement_version") < PLACEMENT_VERSION) state.markDirty();
        return state;
    }
}
