package reeled.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import reeled.Reeled;
import reeled.item.ReeledItems;
import reeled.item.ReeledRodItem;
import reeled.rod.RodBait;
import reeled.rod.RodBaitMenu;

/** Opens the bait menu and draws the rod's bait badge and the Worm hanging on the hook. */
public final class BaitClient {
    private static final Identifier WORM_SPRITE = new Identifier(Reeled.MOD_ID, "textures/item/worm.png");
    private static ItemStack hookWorm;

    private BaitClient() {}

    static void register() {
        HandledScreens.register(RodBaitMenu.TYPE, BaitScreen::new);
        hookWorm = new ItemStack(ReeledItems.worm());
        KeyBinding baitKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.reeled.rod_bait",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.reeled"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (baitKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null && client.player.fishHook == null
                        && ReeledRodItem.isSupported(client.player.getMainHandStack())
                        && ClientPlayNetworking.canSend(RodBaitMenu.OPEN)) {
                    ClientPlayNetworking.send(RodBaitMenu.OPEN, PacketByteBufs.empty());
                }
            }
        });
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
        context.drawTexture(WORM_SPRITE, 0, 0, 8, 8, 0f, 0f, 16, 16, 16, 16);
        transforms.translate(8, 3, 1);
        transforms.scale(0.65f, 0.65f, 1f);
        String count = Integer.toString(bait.getCount());
        context.drawTextWithShadow(font, count, -font.getWidth(count), 0, 0xffffff);
        transforms.pop();
    }

    public static void drawOnHook(FishingBobberEntity bobber, MatrixStack transforms,
                                  VertexConsumerProvider buffers, int light, BobberMotion motion) {
        MinecraftClient client = MinecraftClient.getInstance();
        transforms.push();
        motion.alignBait(transforms, client);
        client.getItemRenderer().renderItem(hookWorm, ModelTransformationMode.FIXED, light,
                OverlayTexture.DEFAULT_UV, transforms, buffers, bobber.getWorld(), bobber.getId());
        transforms.pop();
    }
}
