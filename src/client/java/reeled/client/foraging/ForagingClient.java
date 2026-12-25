package reeled.client.foraging;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;
import reeled.foraging.InsectForaging;

/** Local held intent and a slow empty-hand reach; all collection decisions remain server-owned. */
public final class ForagingClient {
    private static ClientWorld world;
    private static long startedAt;
    private static int duration, refresh;
    private static boolean sent;
    private ForagingClient() {}

    /** Registers a remappable R key and discards animation/input state on disconnect. */
    public static void register() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.reeled.forage",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.reeled"));
        ClientPlayNetworking.registerGlobalReceiver(InsectForaging.PROGRESS, (client, handler, buffer, sender) -> {
            int ticks = buffer.readVarInt();
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.world != null) {
                    world = client.world; startedAt = world.getTime(); duration = Math.max(0, Math.min(20, ticks));
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { world = null; duration = 0; sent = false; refresh = 0; });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean held = client.player != null && client.player.isAlive() && !client.player.isSpectator()
                    && client.currentScreen == null && client.isWindowFocused() && key.isPressed()
                    && client.player.getMainHandStack().isEmpty() && client.player.fishHook == null;
            if ((held != sent || (held && ++refresh >= InsectForaging.REFRESH_TICKS))
                    && ClientPlayNetworking.canSend(InsectForaging.INPUT)) {
                var packet = PacketByteBufs.create(); packet.writeBoolean(held);
                ClientPlayNetworking.send(InsectForaging.INPUT, packet); sent = held; refresh = 0;
            }
            if (!held) duration = 0;
        });
    }

    /** Applies only to the empty main hand during a confirmed, still-held collection cycle. */
    public static boolean active(ItemStack stack, Hand hand) {
        var client = MinecraftClient.getInstance();
        return sent && duration > 0 && world == client.world && client.player != null && client.currentScreen == null
                && hand == Hand.MAIN_HAND && stack.isEmpty() && world.getTime() - startedAt < duration;
    }

    /** Slowly reaches down and forward, then returns, without attacking or moving the camera. */
    public static void apply(MatrixStack matrices, float tickDelta) {
        float phase = MathHelper.clamp((world.getTime() - startedAt + tickDelta) / duration, 0, 1);
        float reach = (float) Math.sin(phase * Math.PI);
        matrices.translate(0, -0.07f * reach, -0.16f * reach);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-18 * reach));
    }
}
