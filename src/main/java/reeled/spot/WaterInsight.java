package reeled.spot;

import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import reeled.artifact.Artifact;
import reeled.artifact.RodArtifacts;
import reeled.fishing.FishCatalog;
import reeled.fishing.FishSpecies;
import reeled.fishing.FishingSessions;
import reeled.item.ReeledRodItem;

/** One-second snapshots for active players; no client-provided positions or per-block scan requests. */
public final class WaterInsight {
    public static final Identifier VIEW = new Identifier("reeled", "water_insight_v4");
    public static final int REVELATION_REACH = 16;
    private WaterInsight() {}
    /** Visits players only once per second; the dimension state rejects repeated refreshes for the day. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % SpotRules.SYNC_INTERVAL_TICKS != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.isAlive() && !player.isSpectator()) sync(player);
            }
        });
    }
    /** Supplies only static catalog information about targeted water, never an unrevealed future catch. */
    private static void sync(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        WaterSpots spots = WaterSpots.get(world);
        // Ambient patches are independent of rods and artifacts, while still getting only one daily search.
        spots.refresh(world, player);
        if (!ServerPlayNetworking.canSend(player, VIEW)) return;
        ItemStack rod = ReeledRodItem.isSupported(player.getMainHandStack()) ? player.getMainHandStack() : player.getOffHandStack();
        boolean holding = ReeledRodItem.isSupported(rod);
        Artifact revelation = holding ? RodArtifacts.equipped(rod, Artifact.Category.REVELATION) : null;
        var visible = spots.active(world).stream().filter(p -> revelation == Artifact.OLD_ANGLERS_MAP
                || player.squaredDistanceTo(p.center().getX() + 0.5, p.center().getY() + 1, p.center().getZ() + 0.5)
                <= SpotRules.VIEW_DISTANCE * SpotRules.VIEW_DISTANCE).toList();
        var buffer = PacketByteBufs.create();
        buffer.writeIdentifier(world.getRegistryKey().getValue());
        buffer.writeByte(visible.size());
        if (!visible.isEmpty()) buffer.writeLong(spots.expires());
        for (var patch : visible) {
            buffer.writeBlockPos(patch.center());
            buffer.writeFloat(patch.radius());
        }
        buffer.writeString(revelation == null ? "" : revelation.id());
        var feedback = FishingSessions.spotFeedback(player);
        buffer.writeInt(feedback.bobberId());
        buffer.writeByte(feedback.status());
        buffer.writeVarInt(holding ? (int) Math.min(Integer.MAX_VALUE,
                reeled.artifact.ArtifactProgress.get(player).remaining(player, Artifact.STILLWATER_HOURGLASS)) : 0);
        HitResult target = revelation == null ? null : reeled.fishing.LoadedRaycast.cast(player, REVELATION_REACH, true);
        boolean valid = target instanceof BlockHitResult hit && target.getType() == HitResult.Type.BLOCK && WaterSpots.fishable(world, hit.getBlockPos());
        buffer.writeBoolean(valid);
        if (valid) {
            BlockPos pos = ((BlockHitResult) target).getBlockPos();
            var habitat = FishingSessions.habitatAt(world.getBiome(pos));
            buffer.writeString(habitat.name()); buffer.writeBoolean(world.isNight());
            buffer.writeBoolean(world.hasRain(pos.up())); buffer.writeBoolean(world.isSkyVisible(pos.up()));
            buffer.writeBoolean(spots.contains(world, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
            List<FishSpecies> eligible = FishCatalog.SPECIES.stream().filter(fish -> fish.habitats().contains(habitat)).toList();
            boolean list = revelation == Artifact.WATERSIGHT_LENS || revelation == Artifact.SPECIMEN_WHISPERER;
            buffer.writeVarInt(list ? eligible.size() : 0);
            if (list) for (FishSpecies fish : eligible) buffer.writeString(fish.id());
        }
        ServerPlayNetworking.send(player, VIEW, buffer);
    }
}
