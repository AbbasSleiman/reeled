package reeled.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import reeled.item.BugNets;

/** Presents a server-confirmed scoop as a forward dip and recovery, with no HUD overlay. */
public final class BugNetAnimation {
    private static ClientWorld world;
    private static ItemStack tool = ItemStack.EMPTY;
    private static Hand hand;
    private static long startedAt;
    private static int duration;

    private BugNetAnimation() {}

    /** Receives the active hand and timing; cancellation stops the animation immediately. */
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BugNets.PROGRESS, (client, handler, buffer, sender) -> {
            int ticks = buffer.readVarInt();
            Hand activeHand = buffer.readBoolean() ? Hand.MAIN_HAND : Hand.OFF_HAND;
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.world == null || client.player == null) return;
                world = client.world;
                startedAt = world.getTime();
                duration = Math.max(0, ticks);
                hand = activeHand;
                tool = duration > 0 ? client.player.getStackInHand(hand) : ItemStack.EMPTY;
            });
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> {
                    world = null;
                    tool = ItemStack.EMPTY;
                    duration = 0;
                });
    }

    /** Replaces the attack swing only for the original net and hand during a valid scoop. */
    public static boolean active(ItemStack stack, Hand renderedHand) {
        var client = MinecraftClient.getInstance();
        return duration > 0 && world == client.world && client.player != null && client.player.isAlive()
                && !client.player.isSpectator() && client.currentScreen == null
                && hand == renderedHand && stack == tool && stack.getItem() instanceof BugNets
                && client.player.getStackInHand(hand) == tool && world.getTime() - startedAt < duration;
    }

    /** Moves straight ahead, dips the net, then smoothly returns it to its resting pose. */
    public static void apply(MatrixStack matrices, float tickDelta) {
        float progress = MathHelper.clamp((world.getTime() - startedAt + tickDelta) / duration, 0, 1);
        // A quick reach followed by a longer recovery gives the scoop a distinct gathering motion.
        float phase = progress < 0.35f ? progress / 0.35f : (1 - progress) / 0.65f;
        float scoop = phase * phase * (3 - 2 * phase);
        matrices.translate(0, -0.12f * scoop, -0.28f * scoop);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-28 * scoop));
    }
}
