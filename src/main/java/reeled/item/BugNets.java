package reeled.item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import reeled.Reeled;
import reeled.fishing.FishSpecies.Bait;

/** Handles timed, non-destructive scoops using a small block-to-bait drop table. */
public final class BugNets extends Item {
    public static final Identifier PROGRESS = id("scoop_progress");
    private final int scoopTicks;

    private BugNets(int durability, int scoopTicks) {
        super(new Settings().maxDamage(durability));
        this.scoopTicks = scoopTicks;
    }

    static void register(List<Item> items) {
        // Twice the old scoop duration halves the collection rate.
        items.add(Registry.register(Registries.ITEM, id("wooden_bug_net"), new BugNets(64, BugNetGathering.SCOOP_TICKS)));

        Map<Block, List<Bait>> drops = Map.of(
                Blocks.DIRT, List.of(Bait.WORM, Bait.GRUB),
                Blocks.COARSE_DIRT, List.of(Bait.WORM, Bait.GRUB),
                Blocks.GRASS_BLOCK, List.of(Bait.WORM, Bait.CRICKET, Bait.FIREFLY),
                Blocks.GRASS, List.of(Bait.CRICKET, Bait.FIREFLY),
                Blocks.TALL_GRASS, List.of(Bait.CRICKET, Bait.FIREFLY),
                Blocks.MUD, List.of(Bait.LEECH, Bait.WORM),
                Blocks.LILY_PAD, List.of(Bait.LEECH, Bait.FIREFLY));
        Map<ServerPlayerEntity, Scoop> pending = new HashMap<>();

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            ItemStack stack = player.getStackInHand(hand);
            BlockState state = world.getBlockState(pos);
            List<Bait> choices = drops.get(state.getBlock());
            if (player.isSpectator() || !(stack.getItem() instanceof BugNets net) || choices == null) {
                return ActionResult.PASS;
            }
            if (player instanceof ServerPlayerEntity owner && !pending.containsKey(owner)) {
                BlockHitResult hit = reachableHit(owner, pos);
                if (hit != null && BugNetStock.get(owner.getServerWorld()).canSweep(owner.getServerWorld(), pos)) {
                    pending.put(owner, new Scoop(stack, hand, owner.getServerWorld(), pos.toImmutable(), state,
                            hit.getSide(), world.getTime() + net.scoopTicks, choices));
                    sendProgress(owner, net.scoopTicks, hand);
                }
            }
            // Handle valid targets on both sides so the attack packet arrives without breaking the block.
            return ActionResult.SUCCESS;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> pending.remove(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> pending.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var entries = pending.entrySet().iterator();
            while (entries.hasNext()) {
                var entry = entries.next();
                ServerPlayerEntity owner = entry.getKey();
                Scoop scoop = entry.getValue();
                if (owner.getWorld() != scoop.world() || owner.getStackInHand(scoop.hand()) != scoop.stack()
                        || !owner.isAlive() || owner.isSpectator()
                        || scoop.world().getBlockState(scoop.pos()) != scoop.state() || reachableHit(owner, scoop.pos()) == null) {
                    entries.remove();
                    sendProgress(owner, 0, scoop.hand());
                } else if (scoop.world().getTime() >= scoop.finishTick()) {
                    entries.remove();
                    sendProgress(owner, 0, scoop.hand());
                    // Another player may have taken the final insect while this sweep was pending.
                    BugNetStock stock = BugNetStock.get(scoop.world());
                    if (!stock.canSweep(scoop.world(), scoop.pos())) continue;
                    Bait bait = scoop.choices().get(owner.getRandom().nextInt(scoop.choices().size()));
                    if (dropBait(scoop, bait)) {
                        stock.consume(scoop.pos());
                        scoop.stack().damage(1, owner, player -> player.sendToolBreakStatus(scoop.hand()));
                    }
                }
            }
        });
    }

    private static BlockHitResult reachableHit(ServerPlayerEntity player, BlockPos pos) {
        double reach = player.isCreative() ? 5 : 4.5;
        if (player.getAbilities().allowModifyWorld && player.getServerWorld().canPlayerModifyAt(player, pos)
                && player.raycast(reach, 1, false) instanceof BlockHitResult hit
                && hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) {
            return hit;
        }
        return null;
    }

    private static boolean dropBait(Scoop scoop, Bait bait) {
        // Start just outside the hit face so a full block cannot hide the drop.
        Direction face = scoop.face();
        Vec3d outward = new Vec3d(face.getOffsetX(), face.getOffsetY(), face.getOffsetZ());
        Vec3d position = Vec3d.ofCenter(scoop.pos()).add(outward.multiply(0.65));
        // Each successful sweep takes just one insect from this block's finite supply.
        ItemEntity drop = new ItemEntity(scoop.world(), position.x, position.y, position.z,
                new ItemStack(ReeledItems.bait(bait)));
        drop.setVelocity(outward.multiply(0.11).add(0, 0.07, 0));
        drop.setToDefaultPickupDelay();
        return scoop.world().spawnEntity(drop);
    }

    private static void sendProgress(ServerPlayerEntity player, int ticks, Hand hand) {
        if (ServerPlayNetworking.canSend(player, PROGRESS)) {
            var packet = PacketByteBufs.create();
            packet.writeVarInt(ticks);
            packet.writeBoolean(hand == Hand.MAIN_HAND);
            ServerPlayNetworking.send(player, PROGRESS, packet);
        }
    }

    private static Identifier id(String path) {
        return new Identifier(Reeled.MOD_ID, path);
    }

    /** Captures the original tool and target for completion on the server thread. */
    private record Scoop(ItemStack stack, Hand hand, ServerWorld world, BlockPos pos, BlockState state,
                         Direction face, long finishTick, List<Bait> choices) {}
}
