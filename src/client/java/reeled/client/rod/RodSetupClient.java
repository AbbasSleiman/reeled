package reeled.client.rod;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.EnumMap;
import reeled.fish.FishSpecies.Bait;
import reeled.Reeled;
import reeled.registry.ReeledItems;
import reeled.rod.ReeledRodItem;
import reeled.rod.RodBait;
import reeled.rod.RodSetupScreenHandler;
import reeled.fishing.FishingPackets;
import reeled.client.fishing.BobberMotion;
import reeled.client.ui.ReeledTheme;

/** Opens rod setup and draws the loaded bait badge, hook bait, and missing-bait reminder. */
public final class RodSetupClient {
    private static final EnumMap<Bait, Identifier> SPRITES = new EnumMap<>(Bait.class);
    private static final EnumMap<Bait, ItemStack> HOOK_BAIT = new EnumMap<>(Bait.class);
    private static Hand unbaitedHand;

    private RodSetupClient() {}

    public static void register() {
        HandledScreens.register(RodSetupScreenHandler.TYPE, RodSetupScreen::new);
        for (Bait bait : Bait.values()) {
            SPRITES.put(bait, new Identifier(Reeled.MOD_ID, "textures/item/bait/" + bait.id() + ".png"));
            HOOK_BAIT.put(bait, new ItemStack(ReeledItems.bait(bait)));
        }
        KeyBinding baitKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.reeled.rod_bait",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.reeled"));
        // A server-confirmed empty cast starts a reminder with no action-bar timeout.
        ClientPlayNetworking.registerGlobalReceiver(FishingPackets.BAIT_REQUIRED, (client, handler, buffer, sender) -> {
            Hand hand = buffer.readBoolean() ? Hand.MAIN_HAND : Hand.OFF_HAND;
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.player != null) unbaitedHand = hand;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> unbaitedHand = null);
        HudRenderCallback.EVENT.register((context, tickDelta) -> drawBaitReminder(context, baitKey));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (unbaitedHand != null && (client.player == null || !client.player.isAlive()
                    || hasLoadedBait(client.player.getStackInHand(unbaitedHand))
                    // Loading in the menu also covers an off-hand rod moved to the main hand for baiting.
                    || (client.currentScreen instanceof RodSetupScreen screen
                    && screen.getScreenHandler().getSlot(0).hasStack()))) {
                unbaitedHand = null;
            }
            while (baitKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null && client.player.fishHook == null
                        && (ReeledRodItem.isSupported(client.player.getMainHandStack()) || ReeledRodItem.isSupported(client.player.getOffHandStack()))
                        && ClientPlayNetworking.canSend(RodSetupScreenHandler.OPEN)) {
                    ClientPlayNetworking.send(RodSetupScreenHandler.OPEN, PacketByteBufs.empty());
                }
            }
        });
    }

    /** Keeps the reminder until the player readies a baited rod in the hand that cast empty. */
    private static boolean hasLoadedBait(ItemStack stack) {
        return ReeledRodItem.isSupported(stack) && !RodBait.read(stack).isEmpty();
    }

    /** Shows the configured bait key above the survival HUD, including the need to reel in first. */
    private static void drawBaitReminder(DrawContext context, KeyBinding baitKey) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (unbaitedHand == null || client.player == null || client.options.hudHidden || client.currentScreen != null) return;
        Text text = Text.translatable(client.player.fishHook == null
                ? "hud.reeled.load_bait" : "hud.reeled.load_bait_reel", baitKey.getBoundKeyLocalizedText());
        int x = (context.getScaledWindowWidth() - client.textRenderer.getWidth(text)) / 2;
        context.drawTextWithShadow(client.textRenderer, text, x, context.getScaledWindowHeight() - 75, ReeledTheme.AMBER);
    }

    public static void drawBadge(DrawContext context, TextRenderer font, ItemStack rod, int x, int y) {
        if (!ReeledRodItem.isSupported(rod)) {
            return;
        }
        ItemStack bait = RodBait.read(rod);
        if (bait.isEmpty()) {
            return;
        }
        MatrixStack transforms = context.getMatrices();
        transforms.push();
        // Use the same item overlay pass in containers and the hotbar. Leave the damage bar visible.
        transforms.translate(x + 8, y + (rod.isItemBarVisible() ? 4 : 7), 230);
        context.drawTexture(SPRITES.get(ReeledItems.baitType(bait)), 0, 0, 8, 8, 0f, 0f, 16, 16, 16, 16);
        transforms.translate(8, 3, 1);
        transforms.scale(0.65f, 0.65f, 1f);
        String count = Integer.toString(bait.getCount());
        context.drawTextWithShadow(font, count, -font.getWidth(count), 0, ReeledTheme.SOFT_IVORY);
        transforms.pop();
    }

    public static void drawOnHook(FishingBobberEntity bobber, MatrixStack transforms,
                                  VertexConsumerProvider buffers, int light, BobberMotion motion, Bait bait) {
        MinecraftClient client = MinecraftClient.getInstance();
        transforms.push();
        motion.alignBait(transforms, client);
        client.getItemRenderer().renderItem(HOOK_BAIT.get(bait), ModelTransformationMode.FIXED,
                light,
                OverlayTexture.DEFAULT_UV, transforms, buffers, bobber.getWorld(), bobber.getId());
        transforms.pop();
    }
}
