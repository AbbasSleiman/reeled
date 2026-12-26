package reeled.client.spot;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import reeled.spot.WaterInsight;
import reeled.spot.SpotRules;
import reeled.artifact.Artifact;
import reeled.artifact.RodArtifacts;
import reeled.fish.FishCatalog;
import reeled.rod.ReeledRodItem;
import reeled.client.ui.ReeledTheme;

/** Bounded client snapshots, a compact Revelation HUD, and nearby animated water patches. */
public final class WaterInsightClient {
    private static final int SPOT_ICON_CENTER_Y = 34, SPOT_ICON_SIZE = 16;
    private static final Identifier MAP_ARROW = new Identifier("reeled", "textures/gui/old_anglers_map_arrow.png");
    private static final Identifier ACTIVE_SPOT = new Identifier("reeled", "textures/gui/favorable_spot_active.png");
    private static int bonusBobberId = -1, bonusStatus, hourglassTicks;
    private static Identifier dimension;
    private record Patch(BlockPos center, float radius) {}
    private static List<Patch> patches = List.of();
    private static long patchDay, receivedAt;
    private static String mode = "", habitat = "";
    private static boolean valid, night, rain, sky;
    private static BlockPos targetPos;
    private static net.minecraft.client.option.KeyBinding lensKey;
    private static List<String> fish = List.of();
    private WaterInsightClient() {}

    /** Binds snapshots to their dimension and network handler, preventing stale data after world changes. */
    public static void register() {
        lensKey = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
                new net.minecraft.client.option.KeyBinding("key.reeled.watersight_lens",
                        net.minecraft.client.util.InputUtil.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_V, "key.categories.reeled"));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.currentScreen instanceof WatersightLensScreen screen && !lensAvailable()) screen.close();
            while (lensKey.wasPressed()) {
                if (client.currentScreen instanceof WatersightLensScreen screen) screen.close();
                else if (client.currentScreen == null && lensAvailable() && lensTargetReady()) client.setScreen(new WatersightLensScreen());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(WaterInsight.VIEW, (client, handler, buffer, sender) -> {
            Identifier dim = buffer.readIdentifier();
            long day = buffer.readLong();
            int size = buffer.readUnsignedByte();
            if (size > SpotRules.MAX_SNAPSHOT_SPOTS) return;
            List<Patch> snapshot = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                BlockPos pos = buffer.readBlockPos();
                float radius = buffer.readFloat();
                if (!(radius >= SpotRules.MIN_RADIUS && radius <= SpotRules.MAX_RADIUS)) return;
                snapshot.add(new Patch(pos, radius));
            }
            String artifact = buffer.readString(64); int bobberId = buffer.readInt(); int status = buffer.readUnsignedByte(); int cooldown = buffer.readVarInt();
            boolean target = buffer.readBoolean();
            BlockPos targetBlock = target ? buffer.readBlockPos() : null;
            String water = target ? buffer.readString(32) : "";
            boolean isNight = target && buffer.readBoolean(), raining = target && buffer.readBoolean();
            boolean open = target && buffer.readBoolean();
            if (target) buffer.readBoolean(); // Reserved favorable-water flag shared by Revelation snapshots.
            List<String> eligible = new ArrayList<>();
            if (target) {
                int count = buffer.readVarInt();
                if (count < 0 || count > FishCatalog.SPECIES.size()) return;
                for (int i = 0; i < count; i++) eligible.add(buffer.readString(128));
            }
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.world == null) return;
                boolean changedTarget = !java.util.Objects.equals(targetPos, targetBlock) || !dim.equals(dimension);
                targetPos = targetBlock;
                if (changedTarget && client.currentScreen instanceof WatersightLensScreen screen) screen.resetScroll();
                dimension = dim; patches = List.copyOf(snapshot); patchDay = day; mode = artifact; valid = target; habitat = water;
                bonusBobberId = bobberId; bonusStatus = status <= SpotRules.BONUS_APPLIED ? status : SpotRules.BONUS_NONE;
                hourglassTicks = Math.max(0, cooldown); night = isNight; rain = raining; sky = open; fish = List.copyOf(eligible); receivedAt = client.world.getTime();
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { dimension = null; targetPos = null; valid = false; patches = List.of(); fish = List.of(); mode = ""; bonusBobberId = -1; bonusStatus = SpotRules.BONUS_NONE; hourglassTicks = 0; });
        HudRenderCallback.EVENT.register((context, delta) -> hud(context));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(WaterInsightClient::render);
    }

    /** Rejects snapshots from other dimensions without doing any world search on the client. */
    private static boolean current() {
        var world = MinecraftClient.getInstance().world;
        return world != null && world.getRegistryKey().getValue().equals(dimension);
    }

    /** Displays equipped artifact feedback; only Whisperer's text rotates four rows at a time. */
    private static void hud(DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (!current() || client.player == null || client.currentScreen != null || client.options.hudHidden
                || client.world.getTime() - receivedAt > 60) return;
        var rod = ReeledRodItem.isSupported(client.player.getMainHandStack()) ? client.player.getMainHandStack() : client.player.getOffHandStack();
        if (!ReeledRodItem.isSupported(rod)) return;
        boolean activeSpot = drawBonusIndicator(context);
        drawHourglass(context, rod);
        Artifact equipped = RodArtifacts.equipped(rod, Artifact.Category.REVELATION);
        if (equipped == null || !equipped.id().equals(mode)) return;
        List<Text> lines = new ArrayList<>();
        if (equipped == Artifact.OLD_ANGLERS_MAP) {
            if (activeSpot) return;
            BlockPos center = null;
            double nearest = Double.POSITIVE_INFINITY;
            for (Patch patch : patches) {
                double distance = Math.hypot(patch.center.getX() + 0.5 - client.player.getX(),
                        patch.center.getZ() + 0.5 - client.player.getZ());
                if (distance < nearest) {
                    nearest = distance;
                    center = patch.center;
                }
            }
            if (center != null && SpotRules.day(client.world.getTimeOfDay()) == patchDay) {
                double dx = center.getX() + 0.5 - client.player.getX(), dz = center.getZ() + 0.5 - client.player.getZ();
                drawMapArrow(context, dx, dz, client.player.getYaw());
            }
        } else if (valid && equipped == Artifact.WATERSIGHT_LENS) {
            // Lens results open explicitly through the rebindable key.
            return;
        } else if (valid) {
            if (equipped == Artifact.TIDE_READER) {
                lines.add(Text.translatable("fish.reeled.habitat." + habitat.toLowerCase(java.util.Locale.ROOT)));
                lines.add(Text.translatable(night ? "water.reeled.night" : "water.reeled.day"));
                lines.add(Text.translatable(rain ? "water.reeled.rain" : "water.reeled.dry"));
                lines.add(Text.translatable(sky ? "water.reeled.open" : "water.reeled.covered"));
            } else if (!fish.isEmpty()) {
                int start = (int) (client.world.getTime() / 80 % ((fish.size() + 3) / 4)) * 4;
                for (int i = start; i < Math.min(start + 4, fish.size()); i++) {
                    String id = fish.get(i); Text name = Text.translatable("item." + id.replace(':', '.'));
                    var species = FishCatalog.SPECIES.stream().filter(entry -> entry.id().equals(id)).findFirst().orElseThrow();
                    lines.add(Text.literal(name.getString() + ": ~" + (species.minLengthCm() / 5 * 5) + "-" + ((species.maxLengthCm() + 4) / 5 * 5) + " cm"));
                }
            }
        }
        if (lines.isEmpty()) return;
        int x = 8, y = context.getScaledWindowHeight() - 90 - lines.size() * 11;
        int width = Math.min(230, context.getScaledWindowWidth() - 16);
        context.fill(x - 3, y - 3, x + width + 3, y + lines.size() * 11 + 2, ReeledTheme.argb(0xb8, ReeledTheme.DEEP_WATER));
        for (Text line : lines) { context.drawTextWithShadow(client.textRenderer, client.textRenderer.trimToWidth(line.getString(), width), x, y, ReeledTheme.SOFT_IVORY); y += 11; }
    }

    /** Requires fresh server lens state, equipped equipment, and locally valid water. */
    static boolean lensAvailable() {
        var client = MinecraftClient.getInstance();
        if (!current() || client.player == null || !client.player.isAlive() || client.player.isSpectator()
                || !valid || targetPos == null || client.world.getTime() - receivedAt > 60
                || !Artifact.WATERSIGHT_LENS.id().equals(mode)) return false;
        var rod = ReeledRodItem.isSupported(client.player.getMainHandStack())
                ? client.player.getMainHandStack() : client.player.getOffHandStack();
        if (!ReeledRodItem.isSupported(rod)
                || RodArtifacts.equipped(rod, Artifact.Category.REVELATION) != Artifact.WATERSIGHT_LENS) return false;
        var hit = client.player.raycast(WaterInsight.REVELATION_REACH, 1, true);
        return hit instanceof net.minecraft.util.hit.BlockHitResult block
                && hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK
                && client.world.getFluidState(block.getBlockPos()).isIn(FluidTags.WATER)
                && client.world.getFluidState(block.getBlockPos().down()).isIn(FluidTags.WATER)
                && client.world.isAir(block.getBlockPos().up());
    }

    static boolean lensTargetReady() {
        var client = MinecraftClient.getInstance();
        if (client.player == null) return false;
        var hit = client.player.raycast(WaterInsight.REVELATION_REACH, 1, true);
        return hit instanceof net.minecraft.util.hit.BlockHitResult block && block.getBlockPos().equals(targetPos);
    }

    static List<String> lensFish() { return lensTargetReady() ? fish : List.of(); }

    static net.minecraft.client.option.KeyBinding lensKey() { return lensKey; }
    /** Derives a smooth seconds counter from the bounded one-second server snapshot. */
    static int hourglassSeconds() {
        var client = MinecraftClient.getInstance();
        if (!current() || client.world.getTime() - receivedAt > 60) return -1;
        long left = Math.max(0, hourglassTicks - (client.world.getTime() - receivedAt));
        return (int) ((left + 19) / 20);
    }

    /** Keeps the duration directly below the equipped Hourglass icon, including during a fishing fight. */
    private static void drawHourglass(DrawContext context, net.minecraft.item.ItemStack rod) {
        if (RodArtifacts.equipped(rod, Artifact.Category.ANOMALY) != Artifact.STILLWATER_HOURGLASS) return;
        int x = context.getScaledWindowWidth() - 25, y = context.getScaledWindowHeight() / 2 - 12;
        context.drawItem(new net.minecraft.item.ItemStack(reeled.artifact.ArtifactItems.item(Artifact.STILLWATER_HOURGLASS)), x, y);
        drawHourglassCounter(context, x + 8, y + 19, ReeledTheme.SOFT_IVORY);
    }

    /** Shared by the held-equipment HUD and the setup slot so both counters use the same clock. */
    public static void drawHourglassCounter(DrawContext context, int centerX, int y, int color) {
        var font = MinecraftClient.getInstance().textRenderer;
        int seconds = hourglassSeconds();
        String label = seconds < 0 ? "--:--" : seconds == 0 ? Text.translatable("artifact.reeled.ready").getString()
                : String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
        context.getMatrices().push(); context.getMatrices().translate(centerX, y, 0); context.getMatrices().scale(0.75f, 0.75f, 1);
        context.drawTextWithShadow(font, label, -font.getWidth(label) / 2, 0, color); context.getMatrices().pop();
    }
    /** The clue is tied to the authoritative bobber ID and does not require any Revelation artifact. */
    private static boolean drawBonusIndicator(DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (bonusStatus == SpotRules.BONUS_NONE || client.player.fishHook == null
                || client.player.fishHook.getId() != bonusBobberId) return false;
        int x = context.getScaledWindowWidth() / 2 - SPOT_ICON_SIZE / 2;
        drawSpotIcon(context, ACTIVE_SPOT, x, SPOT_ICON_CENTER_Y - SPOT_ICON_SIZE / 2);
        return true;
    }

    /** Track the nearest active patch as the player moves. */
    private static void drawMapArrow(DrawContext context, double dx, double dz, float playerYaw) {
        int x = context.getScaledWindowWidth() / 2;
        context.getMatrices().push();
        context.getMatrices().translate(x, SPOT_ICON_CENTER_Y, 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) SpotRules.arrowDegrees(dx, dz, playerYaw)));
        drawSpotIcon(context, MAP_ARROW, -SPOT_ICON_SIZE / 2, -SPOT_ICON_SIZE / 2);
        context.getMatrices().pop();
    }

    /** Draws the HUD art at native size, including its translucent pixels. */
    private static void drawSpotIcon(DrawContext context, Identifier texture, int x, int y) {
        RenderSystem.enableBlend();
        context.drawTexture(texture, x, y, 0, 0, SPOT_ICON_SIZE, SPOT_ICON_SIZE, SPOT_ICON_SIZE, SPOT_ICON_SIZE);
        RenderSystem.disableBlend();
    }

    /** Cull patches independently and submit all visible water in one batch. */
    private static void render(WorldRenderContext context) {
        if (!current() || patches.isEmpty() || SpotRules.day(context.world().getTimeOfDay()) != patchDay
                || context.matrixStack() == null) return;
        var consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer buffer = null;
        for (Patch patch : patches) {
            Vec3d center = Vec3d.ofCenter(patch.center);
            if (context.camera().getPos().squaredDistanceTo(center) > SpotRules.VIEW_DISTANCE * SpotRules.VIEW_DISTANCE
                    || (context.frustum() != null && !context.frustum().isVisible(new Box(patch.center).expand(patch.radius)))) continue;
            var fluid = context.world().getFluidState(patch.center);
            if (!fluid.isIn(FluidTags.WATER) || !context.world().isAir(patch.center.up())) continue;
            double surface = fluid.getHeight(context.world(), patch.center);
            Vec3d origin = center.add(0, surface - 0.5 + 0.01, 0);
            if (buffer == null) buffer = consumers.getBuffer(WaterPatchLayer.LAYER);
            WaterPatchLayer.draw(buffer, context, origin.subtract(context.camera().getPos()),
                    patch.radius, patch.center.hashCode());
        }
        if (buffer != null) consumers.draw(WaterPatchLayer.LAYER);
    }
}
