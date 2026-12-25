package reeled.spot;

import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

/** Finds one water patch in a loaded chunk, using loaded neighbors only for shoreline and edge checks. */
final class SpotPlacement {
    private static final int COLUMNS_PER_CHUNK = 16 * 16;
    // An odd stride visits every column once, including small stretches of water between grid points.
    private static final int COLUMN_STRIDE = 73;

    private SpotPlacement() {}

    static WaterSpots.Patch find(ServerWorld world, WorldChunk chunk, long day, BlockPos previous,
                                 List<WaterSpots.Patch> adjacent) {
        ChunkPos chunkPos = chunk.getPos();
        long seed = world.getSeed() ^ (chunkPos.x * 341_873_128_712L) ^ (chunkPos.z * 132_897_987_541L)
                ^ (day * 0x9E3779B97F4A7C15L) ^ world.getRegistryKey().getValue().hashCode();
        SplittableRandom random = new SplittableRandom(seed);
        int start = random.nextInt(COLUMNS_PER_CHUNK);
        BlockPos.Mutable position = new BlockPos.Mutable();
        WorldChunk[] neighbors = null;

        for (int attempt = 0; attempt < COLUMNS_PER_CHUNK; attempt++) {
            int column = (start + attempt * COLUMN_STRIDE) & (COLUMNS_PER_CHUNK - 1);
            int localX = column & 15, localZ = column >> 4;
            int x = chunkPos.getStartX() + localX, z = chunkPos.getStartZ() + localZ;
            int y = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, localX, localZ);
            position.set(x, y, z);
            if (position.equals(previous) || !surfaceWater(chunk, position)) continue;
            if (overlaps(adjacent, x, y, z, SpotRules.MIN_RADIUS)) continue;
            if (neighbors == null) neighbors = loadedNeighbors(world, chunk);
            if (!fits(neighbors, chunkPos, position, x, y, z, SpotRules.MIN_RADIUS)) continue;

            // Roll only once per chunk after finding enough water, even when there are many viable centers.
            if (random.nextDouble() >= SpotRules.SPAWN_CHANCE) return null;
            float radius = SpotRules.MIN_RADIUS;
            if (!overlaps(adjacent, x, y, z, SpotRules.NORMAL_RADIUS)
                    && fits(neighbors, chunkPos, position, x, y, z, SpotRules.NORMAL_RADIUS)) {
                radius = SpotRules.NORMAL_RADIUS;
                if (random.nextDouble() < SpotRules.LARGE_CHANCE && !overlaps(adjacent, x, y, z, SpotRules.LARGE_RADIUS)
                        && fits(neighbors, chunkPos, position, x, y, z, SpotRules.LARGE_RADIUS)) {
                    radius = SpotRules.LARGE_RADIUS;
                }
            }
            return new WaterSpots.Patch(new BlockPos(x, y, z), radius);
        }
        return null;
    }

    /** Separates discs even when eligible water continues into the next chunk. */
    private static boolean overlaps(List<WaterSpots.Patch> adjacent, int x, int y, int z, float radius) {
        for (WaterSpots.Patch patch : adjacent) {
            BlockPos center = patch.center();
            double dx = x - center.getX(), dz = z - center.getZ();
            double separation = radius + patch.radius() + 0.75;
            if (center.getY() == y && dx * dx + dz * dz < separation * separation) return true;
        }
        return false;
    }

    /** This immediate lookup never adds a ticket or waits for chunk generation. */
    private static WorldChunk[] loadedNeighbors(ServerWorld world, WorldChunk center) {
        WorldChunk[] neighbors = new WorldChunk[9];
        ChunkPos origin = center.getPos();
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int index = (dz + 1) * 3 + dx + 1;
                neighbors[index] = index == 4 ? center : world.getChunkManager().getWorldChunk(origin.x + dx, origin.z + dz);
            }
        }
        return neighbors;
    }

    /** Tests every block touched by the surface disc at one level, including across chunk borders. */
    private static boolean fits(WorldChunk[] neighbors, ChunkPos owner, BlockPos.Mutable probe,
                                int x, int y, int z, float radius) {
        int edge = (int) (radius + 0.5);
        for (int dz = -edge; dz <= edge; dz++) {
            for (int dx = -edge; dx <= edge; dx++) {
                if ((dx == 0 && dz == 0) || !SpotRules.coversBlock(dx, dz, radius)) continue;
                int sampleX = x + dx, sampleZ = z + dz;
                int chunkX = (sampleX >> 4) - owner.x, chunkZ = (sampleZ >> 4) - owner.z;
                WorldChunk chunk = neighbors[(chunkZ + 1) * 3 + chunkX + 1];
                if (chunk == null || !surfaceWater(chunk, probe.set(sampleX, y, sampleZ))) return false;
            }
        }
        return true;
    }

    /** Placement uses a level source-water surface, with open space above and water immediately below. */
    private static boolean surfaceWater(WorldChunk chunk, BlockPos.Mutable pos) {
        if (!chunk.getBlockState(pos).isOf(Blocks.WATER) || !chunk.getFluidState(pos).isStill()) return false;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        return chunk.getBlockState(pos.set(x, y + 1, z)).isAir()
                && chunk.getFluidState(pos.set(x, y - 1, z)).isIn(FluidTags.WATER);
    }
}
