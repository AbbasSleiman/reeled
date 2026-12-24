package reeled.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import org.joml.Matrix4f;
import reeled.spot.WaterInsight;
import reeled.spot.SpotRules;
import reeled.artifact.Artifact;
import reeled.artifact.RodArtifacts;
import reeled.fishing.FishCatalog;
import reeled.item.ReeledRodItem;

/** Bounded client snapshots, a compact Revelation HUD, and a nearby feathered water overlay. */
final class WaterInsightClient {
    private static final RenderLayer SURFACE = WaterPatchLayer.LAYER;
    private static final int SECTORS = 32, BONUS_INDICATOR_Y = 68;
    private static final float INNER_RADIUS_RATIO = 0.72f;
    private static int bonusBobberId = -1, bonusStatus, hourglassTicks;
    private static Identifier dimension;
    private record Patch(BlockPos center, float radius) {}
    private static List<Patch> patches = List.of();
    private static long expires, receivedAt;
    private static String mode = "", habitat = "";
    private static boolean valid, night, rain, sky, favorable;
    private static List<String> fish = List.of();
    private WaterInsightClient() {}

    /** Binds snapshots to their dimension and network handler, preventing stale data after world changes. */
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(WaterInsight.VIEW, (client, handler, buffer, sender) -> {
            Identifier dim = buffer.readIdentifier();
            int size = buffer.readUnsignedByte();
            if (size > SpotRules.MAX_SPOTS) return;
            long until = size == 0 ? 0 : buffer.readLong();
            List<Patch> snapshot = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                BlockPos pos = buffer.readBlockPos();
                float radius = buffer.readFloat();
                if (!(radius > 0 && radius <= SpotRules.RADIUS)) return;
                snapshot.add(new Patch(pos, radius));
            }
            String artifact = buffer.readString(64); int bobberId = buffer.readInt(); int status = buffer.readUnsignedByte(); int cooldown = buffer.readVarInt();
            boolean target = buffer.readBoolean();
            String water = target ? buffer.readString(32) : "";
            boolean isNight = target && buffer.readBoolean(), raining = target && buffer.readBoolean();
            boolean open = target && buffer.readBoolean(), bonus = target && buffer.readBoolean();
            List<String> eligible = new ArrayList<>();
            if (target) {
                int count = buffer.readVarInt();
                if (count < 0 || count > FishCatalog.SPECIES.size()) return;
                for (int i = 0; i < count; i++) eligible.add(buffer.readString(128));
            }
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.world == null) return;
                dimension = dim; patches = List.copyOf(snapshot); expires = until; mode = artifact; valid = target; habitat = water;
                bonusBobberId = bobberId; bonusStatus = status <= SpotRules.BONUS_APPLIED ? status : SpotRules.BONUS_NONE;
                hourglassTicks = Math.max(0, cooldown); night = isNight; rain = raining; sky = open; favorable = bonus; fish = List.copyOf(eligible); receivedAt = client.world.getTime();
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { dimension = null; patches = List.of(); fish = List.of(); mode = ""; bonusBobberId = -1; bonusStatus = SpotRules.BONUS_NONE; hourglassTicks = 0; });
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
        drawBonusIndicator(context);
        drawHourglass(context, rod);
        Artifact equipped = RodArtifacts.equipped(rod, Artifact.Category.REVELATION);
        if (equipped == null || !equipped.id().equals(mode)) return;
        List<Text> lines = new ArrayList<>();
        if (equipped == Artifact.OLD_ANGLERS_MAP) {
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
            if (center == null || client.world.getTime() >= expires) { if (client.player.fishHook == null) lines.add(Text.translatable("spot.reeled.none")); }
            else {
                double dx = center.getX() + 0.5 - client.player.getX(), dz = center.getZ() + 0.5 - client.player.getZ();
                drawMapArrow(context, dx, dz, client.player.getYaw());
            }
        } else if (valid && equipped == Artifact.WATERSIGHT_LENS) {
            drawFishSprites(context);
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
            if (favorable) lines.add(Text.translatable("spot.reeled.bonuses", reeled.artifact.ArtifactBalance.SPOT_RARITY_PERCENT, (int) (reeled.artifact.ArtifactBalance.SPOT_QUALITY_LIFT * 100)));
        }
        if (lines.isEmpty()) return;
        int x = 8, y = context.getScaledWindowHeight() - 90 - lines.size() * 11;
        int width = Math.min(230, context.getScaledWindowWidth() - 16);
        context.fill(x - 3, y - 3, x + width + 3, y + lines.size() * 11 + 2, ReeledTheme.argb(0xb8, ReeledTheme.DEEP_WATER));
        for (Text line : lines) { context.drawTextWithShadow(client.textRenderer, client.textRenderer.trimToWidth(line.getString(), width), x, y, ReeledTheme.SOFT_IVORY); y += 11; }
    }

    /** Shows the lens results as a small side strip of real fish sprites, without species-name text. */
    private static void drawFishSprites(DrawContext context) {
        if (fish.isEmpty()) return;
        var client = MinecraftClient.getInstance();
        int rows = Math.min(6, Math.max(1, (context.getScaledWindowHeight() - 100) / 24));
        int start = (int) (client.world.getTime() / 80 % ((fish.size() + rows - 1) / rows)) * rows;
        int count = Math.min(rows, fish.size() - start), top = (context.getScaledWindowHeight() - count * 24) / 2;
        for (int i = 0; i < count; i++) {
            context.fill(6, top + i * 24, 30, top + i * 24 + 22, ReeledTheme.argb(0x70, ReeledTheme.DEEP_WATER));
            var item = net.minecraft.registry.Registries.ITEM.get(new Identifier(fish.get(start + i)));
            context.drawItem(new net.minecraft.item.ItemStack(item), 10, top + i * 24 + 3);
        }
    }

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
    static void drawHourglassCounter(DrawContext context, int centerX, int y, int color) {
        var font = MinecraftClient.getInstance().textRenderer;
        int seconds = hourglassSeconds();
        String label = seconds < 0 ? "--:--" : seconds == 0 ? Text.translatable("artifact.reeled.ready").getString()
                : String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
        context.getMatrices().push(); context.getMatrices().translate(centerX, y, 0); context.getMatrices().scale(0.75f, 0.75f, 1);
        context.drawTextWithShadow(font, label, -font.getWidth(label) / 2, 0, color); context.getMatrices().pop();
    }
    /** The clue is tied to the authoritative bobber ID and does not require any Revelation artifact. */
    private static void drawBonusIndicator(DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (bonusStatus == SpotRules.BONUS_NONE || client.player.fishHook == null
                || client.player.fishHook.getId() != bonusBobberId) return;
        Text label = Text.translatable(bonusStatus == SpotRules.BONUS_APPLIED
                ? "spot.reeled.cast_bonus_applied" : "spot.reeled.cast_bonus_ready");
        String visible = client.textRenderer.trimToWidth(label.getString(), context.getScaledWindowWidth() - 16);
        int x = (context.getScaledWindowWidth() - client.textRenderer.getWidth(visible)) / 2;
        context.drawTextWithShadow(client.textRenderer, visible, x, BONUS_INDICATOR_Y,
                bonusStatus == SpotRules.BONUS_APPLIED ? ReeledTheme.SUNLIT_BRASS : ReeledTheme.REED_GREEN);
    }

    /** Track the nearest active patch as the player moves. */
    private static void drawMapArrow(DrawContext context, double dx, double dz, float playerYaw) {
        var client = MinecraftClient.getInstance();
        int x = context.getScaledWindowWidth() / 2, y = 34;
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) SpotRules.arrowDegrees(dx, dz, playerYaw)));
        arrowShape(context, 1, 1, ReeledTheme.argb(0xc0, ReeledTheme.DEEP_WATER));
        arrowShape(context, 0, 0, ReeledTheme.argb(255, ReeledTheme.SHALLOW_WATER));
        context.getMatrices().pop();
        Text distance = Text.translatable("spot.reeled.arrow_distance", (int) Math.hypot(dx, dz));
        context.drawTextWithShadow(client.textRenderer, distance, x - client.textRenderer.getWidth(distance) / 2, y + 15, ReeledTheme.MIST_GRAY);
    }

    /** A simple pixel arrow stays legible without a large compass panel or a world-space marker. */
    private static void arrowShape(DrawContext context, int x, int y, int color) {
        for (int row = 0; row < 7; row++) context.fill(x - row, y - 8 + row, x + row + 1, y - 7 + row, color);
        context.fill(x - 1, y - 2, x + 2, y + 9, color);
    }

    /** Cull patches independently and submit all visible water in one batch. */
    private static void render(WorldRenderContext context) {
        if (!current() || patches.isEmpty() || context.world().getTime() >= expires || context.matrixStack() == null) return;
        var consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer buffer = null;
        for (Patch patch : patches) {
            // Still water ends at eight ninths of its block, not the block's upper face.
            Vec3d origin = Vec3d.ofBottomCenter(patch.center).add(0, 8.0 / 9.0 + 0.01, 0);
            if (context.camera().getPos().squaredDistanceTo(origin) > SpotRules.VIEW_DISTANCE * SpotRules.VIEW_DISTANCE
                    || (context.frustum() != null && !context.frustum().isVisible(new Box(patch.center).expand(patch.radius)))) continue;
            if (buffer == null) buffer = consumers.getBuffer(SURFACE);
            drawPatch(context, buffer, patch, origin.subtract(context.camera().getPos()));
        }
        if (buffer != null) consumers.draw(SURFACE);
    }

    private static void drawPatch(WorldRenderContext context, VertexConsumer buffer, Patch patch, Vec3d relative) {
        var matrices = context.matrixStack();
        matrices.push();
        matrices.translate(relative.x, relative.y, relative.z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        double seed = Math.floorMod(patch.center.hashCode() * 7919, 997);
        double time = context.world().getTime() + (double) context.tickDelta() + seed;
        int tint = (int) (58 + 9 * Math.sin(time * 0.065));
        int water = patch.radius < 1.8 ? 0x8BD2C7 : patch.radius < 2.3 ? ReeledTheme.SHALLOW_WATER : 0x479F9E;
        for (int sector = 0; sector < SECTORS; sector++) {
            double a = sector * Math.PI * 2 / SECTORS, b = (sector + 1) * Math.PI * 2 / SECTORS;
            float ax = (float) (Math.sin(a) * radius(a, time, patch.radius)), az = (float) (Math.cos(a) * radius(a, time, patch.radius));
            float bx = (float) (Math.sin(b) * radius(b, time, patch.radius)), bz = (float) (Math.cos(b) * radius(b, time, patch.radius));
            point(buffer, matrix, 0, 0, 0, water, tint);
            point(buffer, matrix, ax * INNER_RADIUS_RATIO, 0, az * INNER_RADIUS_RATIO, water, tint);
            point(buffer, matrix, bx * INNER_RADIUS_RATIO, 0, bz * INNER_RADIUS_RATIO, water, tint);
            point(buffer, matrix, 0, 0, 0, water, tint);
            // Fade to zero across the outer ring rather than drawing a hard white border.
            point(buffer, matrix, ax * INNER_RADIUS_RATIO, 0, az * INNER_RADIUS_RATIO, water, tint);
            point(buffer, matrix, ax, 0, az, water, 0);
            point(buffer, matrix, bx, 0, bz, water, 0);
            point(buffer, matrix, bx * INNER_RADIUS_RATIO, 0, bz * INNER_RADIUS_RATIO, water, tint);
        }
        // Stagger ascent and drift without spawning particle entities.
        int bubbles = (int) (patch.radius * 2.5);
        for (int i = 0; i < bubbles; i++) {
            double phase = (time / (43 + i * 4) + i * 0.618) % 1;
            double angle = i * 2.4 + seed + 0.14 * Math.sin(time * 0.083 + i);
            double distance = patch.radius * (0.32 + 0.21 * (i % 3));
            matrices.push();
            matrices.translate(Math.cos(angle) * distance, 0.035 + phase * 0.49, Math.sin(angle) * distance);
            matrices.multiply(context.camera().getRotation());
            int alpha = (int) (155 * Math.sin(phase * Math.PI));
            float size = (float) (0.022 + 0.017 * phase + 0.006 * (i % 3));
            Matrix4f bubble = matrices.peek().getPositionMatrix();
            edge(buffer, bubble, -size, -size, size, -size + 0.009f, alpha);
            edge(buffer, bubble, -size, size - 0.009f, size, size, alpha);
            edge(buffer, bubble, -size, -size, -size + 0.009f, size, alpha);
            edge(buffer, bubble, size - 0.009f, -size, size, size, alpha);
            matrices.pop();
        }
        matrices.pop();
    }

    /** A stable irregular outline ripples by only a few centimeters and never exceeds the bonus disc. */
    private static double radius(double angle, double time, float size) {
        return size * (0.87 + 0.05 * Math.sin(angle * 3) + 0.04 * Math.cos(angle * 5)
                + 0.035 * Math.sin(time * 0.065 + angle * 4));
    }

    /** Emits one small bubble edge into the same color-only buffer as the surface tint. */
    private static void edge(VertexConsumer out, Matrix4f matrix, float x1, float y1, float x2, float y2, int alpha) {
        point(out, matrix, x1, y1, 0, ReeledTheme.SOFT_IVORY, alpha); point(out, matrix, x2, y1, 0, ReeledTheme.SOFT_IVORY, alpha);
        point(out, matrix, x2, y2, 0, ReeledTheme.SOFT_IVORY, alpha); point(out, matrix, x1, y2, 0, ReeledTheme.SOFT_IVORY, alpha);
    }

    private static void point(VertexConsumer out, Matrix4f matrix, float x, float y, float z, int rgb, int alpha) {
        out.vertex(matrix, x, y, z).color(rgb >> 16, (rgb >> 8) & 255, rgb & 255, alpha).next();
    }
}
