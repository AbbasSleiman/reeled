package reeled.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import reeled.item.BugNets;

/** Draws the active server-confirmed scoop above the survival HUD. */
final class BugNetHud {
    private static final int WIDTH = 72;
    private ClientWorld world;
    private long startedAt;
    private int duration;

    void register() {
        ClientPlayNetworking.registerGlobalReceiver(BugNets.PROGRESS, (client, handler, buffer, sender) -> {
            int ticks = buffer.readVarInt();
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.world != null) {
                    world = client.world;
                    startedAt = world.getTime();
                    duration = ticks;
                }
            });
        });
        HudRenderCallback.EVENT.register(this::draw);
    }

    private void draw(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (duration <= 0 || world != client.world || client.options.hudHidden || client.currentScreen != null) {
            return;
        }
        float elapsed = world.getTime() - startedAt + tickDelta;
        if (elapsed > duration + 4) {
            return;
        }
        int x = (context.getScaledWindowWidth() - WIDTH) / 2;
        int y = context.getScaledWindowHeight() - 62;
        int fill = MathHelper.ceil(MathHelper.clamp(elapsed / duration, 0, 1) * (WIDTH - 2));
        context.fill(x, y, x + WIDTH, y + 6, 0xff153c43);
        context.fill(x + 1, y + 1, x + WIDTH - 1, y + 5, 0xff0f3036);
        context.fill(x + 1, y + 1, x + 1 + fill, y + 5, 0xff27856f);
        context.fill(x + 1, y + 1, x + 1 + fill, y + 2, 0xff8deebe);
    }
}
