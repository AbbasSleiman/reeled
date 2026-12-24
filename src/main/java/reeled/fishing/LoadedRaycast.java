package reeled.fishing;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;

/** Bounded interaction raycasts that never ask World for blocks in an unloaded chunk. */
public final class LoadedRaycast {
    private LoadedRaycast() {}
    /** At sixteen blocks or less this checks at most four ray-path chunks, never a loaded-chunk inventory. */
    public static HitResult cast(ServerPlayerEntity player, double reach, boolean fluids) {
        var start = player.getEyePos(); var end = start.add(player.getRotationVec(1).multiply(reach));
        int minX = ((int) Math.floor(Math.min(start.x, end.x))) >> 4, maxX = ((int) Math.floor(Math.max(start.x, end.x))) >> 4;
        int minZ = ((int) Math.floor(Math.min(start.z, end.z))) >> 4, maxZ = ((int) Math.floor(Math.max(start.z, end.z))) >> 4;
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++)
            if (!player.getServerWorld().getChunkManager().isChunkLoaded(x, z)) return null;
        return player.raycast(reach, 1, fluids);
    }
}
