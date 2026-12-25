package reeled.client.fishing;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import reeled.fishing.FishLanding;
import reeled.debug.FishingPlaytest;
import reeled.registry.ReeledItems;
import reeled.client.ui.FishRarityColors;

/** Animates server-confirmed landings as a fish sprite that arcs into the angler. */
public final class FishLandingRenderer {
    private static final int FLIGHT_TICKS = 14;

    private final List<Leap> active = new ArrayList<>();
    private ClientWorld world;

    public void register() {
        ClientPlayNetworking.registerGlobalReceiver(FishLanding.PLAY, (client, handler, buffer, reply) -> {
            int anglerId = buffer.readVarInt();
            Vec3d origin = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
            ItemStack fish = buffer.readItemStack();
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.world != null && !fish.isEmpty()) {
                    updateWorld(client.world);
                    active.add(new Leap(anglerId, origin, fish));
                    var species = ReeledItems.speciesOf(fish.getItem());
                    if (species != null) {
                        var rarity = FishingPlaytest.visualRarity(fish, species.rarity());
                        switch (rarity) {
                            case LEGENDARY, MYTHIC, WONDROUS -> CatchCelebration.play(client, anglerId, origin,
                                    FishRarityColors.effectColor(rarity));
                            default -> { }
                        }
                    }
                }
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            updateWorld(client.world);
            CatchCelebration.tick(client);
            if (client.isPaused()) return;
            active.removeIf(leap -> ++leap.age >= FLIGHT_TICKS);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(this::render);
    }

    private void updateWorld(ClientWorld current) {
        if (world != current) {
            active.clear();
            world = current;
        }
    }

    private void render(WorldRenderContext context) {
        if (active.isEmpty() || context.world() != world) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        var matrices = context.matrixStack();
        for (Leap leap : active) {
            if (!(world.getEntityById(leap.anglerId) instanceof PlayerEntity angler)) {
                continue;
            }
            float progress = (leap.age + context.tickDelta()) / FLIGHT_TICKS;
            Vec3d target = angler.getLerpedPos(context.tickDelta()).add(0, angler.getHeight() * 0.65, 0);
            double lift = Math.min(2.1, 0.7 + leap.origin.distanceTo(target) * 0.12);
            Vec3d point = leap.origin.lerp(target, progress).add(0, 4 * lift * progress * (1 - progress), 0);
            int light = WorldRenderer.getLightmapCoordinates(world, BlockPos.ofFloored(point));
            Vec3d relative = point.subtract(context.camera().getPos());
            matrices.push();
            matrices.translate(relative.x, relative.y, relative.z);
            matrices.multiply(context.camera().getRotation());
            float scale = 0.75f - progress * 0.35f;
            matrices.scale(scale, scale, scale);
            client.getItemRenderer().renderItem(leap.fish, ModelTransformationMode.FIXED, light,
                    OverlayTexture.DEFAULT_UV, matrices, context.consumers(), world, leap.anglerId);
            matrices.pop();
        }
    }

    /** Holds only the cosmetic state of a single server-confirmed jump. */
    private static final class Leap {
        private final int anglerId;
        private final Vec3d origin;
        private final ItemStack fish;
        private int age;

        private Leap(int anglerId, Vec3d origin, ItemStack fish) {
            this.anglerId = anglerId;
            this.origin = origin;
            this.fish = fish;
        }
    }
}
