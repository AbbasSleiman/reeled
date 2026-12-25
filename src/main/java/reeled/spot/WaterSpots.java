package reeled.spot;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.chunk.WorldChunk;

/** Owns each dimension's daily rolls and spreads loaded-chunk placement across server ticks. */
public final class WaterSpots extends PersistentState {
    private static final String SAVE_ID = "reeled_favorable_spot";
    private static final int PLACEMENT_VERSION = 2;
    private final LongOpenHashSet searched = new LongOpenHashSet();
    private Long2ObjectOpenHashMap<Patch> patches = new Long2ObjectOpenHashMap<>();
    private Long2ObjectOpenHashMap<Patch> yesterday = new Long2ObjectOpenHashMap<>();
    private final LongLinkedOpenHashSet startupChunks = new LongLinkedOpenHashSet();
    private final LongLinkedOpenHashSet nearbyChunks = new LongLinkedOpenHashSet();
    private long day = Long.MIN_VALUE;

    public record Patch(BlockPos center, float radius) {}

    /** Vanilla has prepared spawn chunks at server start and wakes sleepers before the end of a world tick. */
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerWorld world = server.getOverworld();
            WaterSpots spots = get(world);
            spots.beginDay(SpotRules.day(world.getTimeOfDay()));
            spots.addArea(spots.startupChunks, new ChunkPos(world.getSpawnPos()));
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> get(world).tick(world));
    }

    public static WaterSpots get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(WaterSpots::read, WaterSpots::new, SAVE_ID);
    }

    /** Refreshes the nearby work list on dawn and once per second while players explore. */
    private void tick(ServerWorld world) {
        boolean dayChanged = beginDay(SpotRules.day(world.getTimeOfDay()));
        if (dayChanged || world.getServer().getTicks() % SpotRules.SYNC_INTERVAL_TICKS == 0) {
            LongLinkedOpenHashSet candidates = new LongLinkedOpenHashSet();
            for (var player : world.getPlayers()) {
                if (player.isAlive() && !player.isSpectator()) addArea(candidates, player.getChunkPos());
            }
            nearbyChunks.retainAll(candidates);
            nearbyChunks.addAll(candidates);
        }
        for (int i = 0; i < SpotRules.CHUNKS_PER_TICK; i++) {
            if (!startupChunks.isEmpty()) {
                long chunkPos = startupChunks.removeFirstLong();
                nearbyChunks.remove(chunkPos);
                search(world, chunkPos);
            } else if (!nearbyChunks.isEmpty()) {
                search(world, nearbyChunks.removeFirstLong());
            } else {
                break;
            }
        }
    }

    /** Queues the closest chunks first and deduplicates the areas of overlapping players. */
    private void addArea(LongLinkedOpenHashSet candidates, ChunkPos center) {
        for (int distance = 0; distance <= SpotRules.SEARCH_RADIUS_CHUNKS; distance++) {
            for (int dz = -distance; dz <= distance; dz++) {
                for (int dx = -distance; dx <= distance; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != distance) continue;
                    long chunkPos = ChunkPos.toLong(center.x + dx, center.z + dz);
                    if (needsSearch(chunkPos)) candidates.add(chunkPos);
                }
            }
        }
    }

    /** Unloaded chunks are eligible when they eventually load and consume no roll now. */
    private void search(ServerWorld world, long chunkPos) {
        if (!needsSearch(chunkPos)) return;
        WorldChunk chunk = world.getChunkManager().getWorldChunk(ChunkPos.getPackedX(chunkPos), ChunkPos.getPackedZ(chunkPos));
        if (chunk == null) return;
        Patch previous = yesterday.get(chunkPos);
        List<Patch> adjacent = new ArrayList<>(8);
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                Patch neighbor = patches.get(ChunkPos.toLong(chunk.getPos().x + dx, chunk.getPos().z + dz));
                if (neighbor != null) adjacent.add(neighbor);
            }
        }
        recordSearch(chunkPos, SpotPlacement.find(world, chunk, day, previous == null ? null : previous.center(), adjacent));
    }

    /** Expire all patches together, retaining yesterday's centers so the same spot cannot persist by chance. */
    boolean beginDay(long nextDay) {
        if (day == nextDay) return false;
        yesterday = nextDay == day + 1 ? patches : new Long2ObjectOpenHashMap<>();
        patches = new Long2ObjectOpenHashMap<>();
        searched.clear();
        nearbyChunks.clear();
        day = nextDay;
        markDirty();
        return true;
    }

    boolean needsSearch(long chunkPos) { return !searched.contains(chunkPos); }

    /** Records dry and failed rolls too, so reconnecting and crossing chunk borders cannot retry them. */
    void recordSearch(long chunkPos, Patch patch) {
        if (!searched.add(chunkPos)) return;
        if (patch != null) patches.put(chunkPos, patch);
        markDirty();
    }

    /** Uses the existing fishable-water rule for Revelation's targeted-water feedback. */
    public static boolean fishable(ServerWorld world, BlockPos pos) {
        WorldChunk chunk = world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && chunk.getFluidState(pos).isIn(FluidTags.WATER)
                && chunk.getFluidState(pos.down()).isIn(FluidTags.WATER) && chunk.getBlockState(pos.up()).isAir();
    }

    /** Reads a fixed grid for the client overlay, with one extra distant target when the Map is equipped. */
    List<Patch> visible(ServerWorld world, double x, double y, double z, boolean mapEquipped) {
        if (day != SpotRules.day(world.getTimeOfDay()) || patches.isEmpty()) return List.of();
        int range = SpotRules.VIEW_DISTANCE;
        int minX = (int) Math.floor(x - range) >> 4, maxX = (int) Math.floor(x + range) >> 4;
        int minZ = (int) Math.floor(z - range) >> 4, maxZ = (int) Math.floor(z + range) >> 4;
        List<Patch> result = new ArrayList<>();
        for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
            for (int chunkX = minX; chunkX <= maxX; chunkX++) {
                Patch patch = patches.get(ChunkPos.toLong(chunkX, chunkZ));
                if (patch != null && patch.center().getSquaredDistanceFromCenter(x, y - 0.5, z) <= range * range) {
                    result.add(patch);
                }
            }
        }
        if (mapEquipped) {
            Patch target = nearest(x, z);
            if (!result.contains(target)) result.add(target);
        }
        return result;
    }

    /** The Map points to the nearest known current-day patch even beyond visual range. */
    private Patch nearest(double x, double z) {
        Patch nearest = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (Patch patch : patches.values()) {
            double dx = x - patch.center().getX() - 0.5, dz = z - patch.center().getZ() - 0.5;
            double distance = dx * dx + dz * dz;
            if (distance < nearestDistance) {
                nearest = patch;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /** Only the bobber's chunk and its immediate neighbors can supply a catch bonus. */
    public boolean contains(ServerWorld world, double x, double y, double z) {
        if (day != SpotRules.day(world.getTimeOfDay()) || patches.isEmpty()) return false;
        int minX = (int) Math.floor(x - SpotRules.MAX_RADIUS) >> 4, maxX = (int) Math.floor(x + SpotRules.MAX_RADIUS) >> 4;
        int minZ = (int) Math.floor(z - SpotRules.MAX_RADIUS) >> 4, maxZ = (int) Math.floor(z + SpotRules.MAX_RADIUS) >> 4;
        for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
            for (int chunkX = minX; chunkX <= maxX; chunkX++) {
                Patch patch = patches.get(ChunkPos.toLong(chunkX, chunkZ));
                if (patch == null) continue;
                BlockPos center = patch.center();
                if (SpotRules.contains(x - center.getX() - 0.5, y - center.getY() - 1, z - center.getZ() - 0.5, patch.radius())
                        && fishable(world, center)) return true;
            }
        }
        return false;
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putInt("placement_version", PLACEMENT_VERSION);
        nbt.putLong("day", day);
        nbt.putLongArray("searched", searched.toLongArray());
        nbt.put("patches", writePatches(patches));
        nbt.put("yesterday", writePatches(yesterday));
        return nbt;
    }

    private static NbtList writePatches(Long2ObjectOpenHashMap<Patch> patches) {
        NbtList list = new NbtList();
        for (Patch patch : patches.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putLong("center", patch.center().asLong());
            entry.putFloat("radius", patch.radius());
            list.add(entry);
        }
        return list;
    }

    /** Legacy spot data used a different clock and expires when the replacement system starts. */
    static WaterSpots read(NbtCompound nbt) {
        WaterSpots state = new WaterSpots();
        if (nbt.getInt("placement_version") != PLACEMENT_VERSION) return state;
        state.day = nbt.getLong("day");
        for (long chunkPos : nbt.getLongArray("searched")) state.searched.add(chunkPos);
        readPatches(nbt.getList("patches", NbtElement.COMPOUND_TYPE), state.patches);
        readPatches(nbt.getList("yesterday", NbtElement.COMPOUND_TYPE), state.yesterday);
        state.searched.addAll(state.patches.keySet());
        return state;
    }

    private static void readPatches(NbtList list, Long2ObjectOpenHashMap<Patch> target) {
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            float radius = entry.getFloat("radius");
            if (!entry.contains("center", NbtElement.LONG_TYPE)
                    || !(radius >= SpotRules.MIN_RADIUS && radius <= SpotRules.MAX_RADIUS)) continue;
            BlockPos center = BlockPos.fromLong(entry.getLong("center"));
            target.put(ChunkPos.toLong(center), new Patch(center, radius));
        }
    }
}
