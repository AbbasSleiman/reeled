package reeled.foraging;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import reeled.fish.FishSpecies.Bait;
import reeled.registry.ReeledItems;
import reeled.world.LoadedRaycast;

/** Server-authoritative empty-hand gathering. Only actively held input creates tick work. */
public final class InsectForaging {
    public static final Identifier INPUT = new Identifier("reeled", "forage_input");
    public static final Identifier PROGRESS = new Identifier("reeled", "forage_progress");
    public static final int REFRESH_TICKS = 4, LEASE_TICKS = 12;
    private static final Map<ServerPlayerEntity, Session> ACTIVE = new HashMap<>();
    private static final Map<Block, List<Bait>> DROPS = Map.of(
            Blocks.DIRT, List.of(Bait.WORM, Bait.GRUB), Blocks.COARSE_DIRT, List.of(Bait.WORM, Bait.GRUB),
            Blocks.GRASS_BLOCK, List.of(Bait.WORM, Bait.CRICKET), Blocks.GRASS, List.of(Bait.CRICKET),
            Blocks.TALL_GRASS, List.of(Bait.CRICKET), Blocks.MUD, List.of(Bait.WORM, Bait.GRUB),
            Blocks.LILY_PAD, List.of(Bait.WORM));
    private InsectForaging() {}

    /** Accepts held intent only; the server chooses the block, reach, reward, timing, and supply. */
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(INPUT, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() != 1) return;
            boolean held = buffer.readBoolean();
            server.execute(() -> {
                if (!held) { ACTIVE.remove(player); progress(player, 0); return; }
                if (!validPlayer(player)) return;
                Session session = ACTIVE.computeIfAbsent(player, key -> new Session());
                session.lastInput = player.getServerWorld().getTime();
            });
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
    }

    /** Stops immediately on tool use, menus, death, spectators, or stale input. */
    private static boolean validPlayer(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && player.getMainHandStack().isEmpty()
                && player.currentScreenHandler == player.playerScreenHandler && player.fishHook == null;
    }

    /** Validates one raycast per active gatherer, rather than searching nearby blocks or chunks. */
    private static void tick() {
        var iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            ServerPlayerEntity player = entry.getKey(); Session session = entry.getValue();
            ServerWorld world = player.getServerWorld(); long now = world.getTime();
            if (!validPlayer(player) || (session.world != null && session.world != world)
                    || now - session.lastInput > LEASE_TICKS) {
                iterator.remove(); progress(player, 0); continue;
            }
            HitResult target = reeled.world.LoadedRaycast.cast(player, player.isCreative() ? 5 : 4.5, false);
            if (!(target instanceof BlockHitResult hit) || target.getType() != HitResult.Type.BLOCK
                    || !world.canPlayerModifyAt(player, hit.getBlockPos()) || !player.getAbilities().allowModifyWorld
                    || !DROPS.containsKey(world.getBlockState(hit.getBlockPos()).getBlock())) {
                cancelCycle(player, session); continue;
            }
            BlockPos pos = hit.getBlockPos(); BlockState state = world.getBlockState(pos);
            if (session.pos != null && (!pos.equals(session.pos) || state != session.state)) cancelCycle(player, session);
            InsectStock stock = InsectStock.get(world);
            if (session.pos == null) {
                if (!stock.canSweep(world, pos)) continue;
                session.pos = pos.toImmutable(); session.state = state; session.world = world;
                session.finish = now + InsectGathering.SCOOP_TICKS;
                progress(player, InsectGathering.SCOOP_TICKS);
            } else if (now >= session.finish) {
                // Two players can target one block: recheck its shared supply before granting either drop.
                if (stock.canSweep(world, pos)) {
                    List<Bait> choices = DROPS.get(state.getBlock());
                    Bait insect = choices.get(player.getRandom().nextInt(choices.size()));
                    Vec3d outward = Vec3d.of(hit.getSide().getVector());
                    Vec3d dropAt = Vec3d.ofCenter(pos).add(outward.multiply(0.65));
                    ItemEntity drop = new ItemEntity(world, dropAt.x, dropAt.y, dropAt.z, new ItemStack(ReeledItems.bait(insect)));
                    drop.setVelocity(outward.multiply(0.11).add(0, 0.07, 0)); drop.setToDefaultPickupDelay();
                    if (world.spawnEntity(drop)) stock.consume(pos);
                }
                cancelCycle(player, session);
            }
        }
    }

    /** Cancels a partial cycle without spending insects or rerolling the block's saved supply. */
    private static void cancelCycle(ServerPlayerEntity player, Session session) {
        if (session.pos != null) progress(player, 0);
        session.pos = null;
    }
    /** Sends animation timing only, never client-owned rewards. */
    private static void progress(ServerPlayerEntity player, int ticks) {
        if (ServerPlayNetworking.canSend(player, PROGRESS)) ServerPlayNetworking.send(player, PROGRESS, PacketByteBufs.create().writeVarInt(ticks));
    }
    /** A single held-input lease and optional current block; removed on every owner lifecycle boundary. */
    private static final class Session {
        long lastInput, finish; BlockPos pos; BlockState state; ServerWorld world;
    }
}
