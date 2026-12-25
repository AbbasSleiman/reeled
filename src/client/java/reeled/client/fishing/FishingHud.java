package reeled.client.fishing;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import reeled.fishing.FishingPackets;
import reeled.fishing.FishingPackets.Phase;
import reeled.fishing.FishingPull;
import reeled.fishing.TimingBar;
import reeled.client.ui.FishRarityColors;
import reeled.client.ui.ReeledTheme;

/** Shows server fight state and routes the attack binding to reeling or landing. */
public final class FishingHud {
    private static final int CLOCK_RESYNC_TICKS = 2;
    private static final int HIGH_TENSION = 75;
    private FishingPackets.View view;
    private ClientWorld fightWorld;
    private int clockTick;
    private int drawnLanding = -1;
    private float drawnTick;
    private boolean attackWasHeld;
    private boolean sentReelHeld;
    private int ticksSinceReelInput;
    private boolean recoverySurge;
    private int flashedStart = -1;
    private int flashStartedAt;

    public void register() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> handleAttack(client, clicks));
        HudRenderCallback.EVENT.register(this::draw);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientPlayNetworking.registerGlobalReceiver(FishingPackets.FIGHT_VIEW,
                (client, handler, buffer, responseSender) -> {
                    FishingPackets.View snapshot = FishingPackets.View.decode(buffer);
                    client.execute(() -> acceptView(client, snapshot));
                });
    }

    private void acceptView(MinecraftClient client, FishingPackets.View snapshot) {
        if (snapshot.phase() == Phase.CLOSED) {
            if (view != null && view.bobberId() == snapshot.bobberId()) {
                clear();
            }
            return;
        }

        if (view == null || view.bobberId() != snapshot.bobberId() || fightWorld != client.world) {
            clear();
            clockTick = snapshot.elapsedTicks();
            animationTicks = 0;
            previousStamina = stamina = snapshot.stamina();
            previousTension = tension = snapshot.tension();
        } else if (snapshot.phase() != view.phase() || snapshot.phaseStartTick() != view.phaseStartTick()) {
            recoverySurge = view.phase() == Phase.LANDING && snapshot.phase() == Phase.SURGE;
            clockTick = snapshot.elapsedTicks();
            drawnLanding = -1;
        } else if (Math.abs(clockTick - snapshot.elapsedTicks()) >= CLOCK_RESYNC_TICKS) {
            // The landing marker moves between snapshots. Small packet delays need no correction.
            clockTick = snapshot.elapsedTicks();
        }
        if (snapshot.phase() != Phase.LANDING || view == null || view.phaseStartTick() != snapshot.phaseStartTick()) {
            flashedStart = -1;
        } else if (snapshot.landing().completed() > view.landing().completed()) {
            flashedStart = -1;
            for (int oldStart : view.landing().starts()) {
                if (!snapshot.landing().starts().contains(oldStart)) {
                    flashedStart = oldStart;
                    flashStartedAt = animationTicks;
                    break;
                }
            }
        }
        fightWorld = client.world;
        view = snapshot;
    }

    private void clear() {
        view = null;
        fightWorld = null;
        drawnLanding = -1;
        sentReelHeld = false;
        ticksSinceReelInput = 0;
        recoverySurge = false;
        flashedStart = -1;
        FishingLineRenderer.clearLocalLine();
    }

    private boolean isActive(MinecraftClient client) {
        return view != null && client.world == fightWorld && client.player != null
                && client.player.fishHook != null && client.player.fishHook.getId() == view.bobberId();
    }

    private void tick(MinecraftClient client) {
        attackWasHeld = client.options.attackKey.isPressed();
        if (view == null) {
            return;
        }
        if (!isActive(client)) {
            clear();
            return;
        }
        if (!client.isPaused()) {
            clockTick++;
            animationTicks++;
            previousStamina = stamina;
            previousTension = tension;
            stamina = view.stamina();
            tension = view.tension();
            if (view.phase().isStruggle() && view.pullStrength() > 0.0f) {
                applyFishPull(client.player, view.pullStrength());
            }
        }
        syncReelInput(client);
    }

    private static void applyFishPull(ClientPlayerEntity player, float pullStrength) {
        if (!player.isAlive() || player.isSpectator() || player.hasVehicle()
                || player.getAbilities().flying || player.isFallFlying() || player.fishHook == null) {
            return;
        }
        // Only a live server fight enables pull. Apply it to local movement so vanilla handles collisions and sync.
        Vec3d velocity = player.getVelocity();
        double offsetX = player.fishHook.getX() - player.getX();
        double offsetZ = player.fishHook.getZ() - player.getZ();
        FishingPull.Delta delta = FishingPull.velocityDelta(
                velocity.x, velocity.z, offsetX, offsetZ, pullStrength, player.isSneaking());
        if (delta.x() != 0.0 || delta.z() != 0.0) {
            player.setVelocity(velocity.add(delta.x(), 0.0, delta.z()));
            FishingPullParticle.emit(player, delta.x(), delta.z());
        }
    }

    private void syncReelInput(MinecraftClient client) {
        // Menus and focus loss release the line, and the server expires held input if refreshes stop.
        boolean held = view.phase().isStruggle() && attackWasHeld
                && client.currentScreen == null && client.isWindowFocused() && !client.options.hudHidden;
        if (!client.isPaused()) {
            FishingLineRenderer.tickLocalLine(view.bobberId(), held, view.tension());
        }
        if ((held != sentReelHeld || (held && ++ticksSinceReelInput >= FishingPackets.REEL_REFRESH_TICKS))
                && ClientPlayNetworking.canSend(FishingPackets.REEL_STATE)) {
            ClientPlayNetworking.send(FishingPackets.REEL_STATE, new FishingPackets.ReelState(view.bobberId(), held).encode());
            sentReelHeld = held;
            ticksSinceReelInput = 0;
        }
    }

    private boolean handleAttack(MinecraftClient client, int clicks) {
        if (!isActive(client) || client.currentScreen != null || client.options.hudHidden) {
            return false;
        }
        // Require a fresh press and a rendered landing so a held reel cannot click through the transition.
        if (view.phase() == Phase.LANDING && clicks > 0 && !attackWasHeld && client.isWindowFocused()
                && drawnLanding == view.phaseStartTick() && ClientPlayNetworking.canSend(FishingPackets.LANDING_CLICK)) {
            var click = new FishingPackets.Click(view.bobberId(), drawnLanding, drawnTick);
            ClientPlayNetworking.send(FishingPackets.LANDING_CLICK, click.encode());
        }
        return true;
    }

    private void draw(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isActive(client) || client.currentScreen != null || client.options.hudHidden) {
            drawnLanding = -1;
            return;
        }

        int height = context.getScaledWindowHeight();
        float scale = Math.min(1f, Math.min((height - 8) / 192f, context.getScaledWindowWidth() / 360f));
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(8, Math.round((height - 192 * scale) / 2), 0);
        matrices.scale(scale, scale, 1);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        art(context, 0, 0, 0, 0, 84, 192);
        float time = animationTicks + tickDelta;
        drawFish(context, time);
        if (view.phase() == Phase.LANDING) {
            drawLanding(context, client, clockTick + tickDelta, time);
        } else {
            drawStruggle(context, client, time);
        }
        matrices.pop();
    }

    private static final Identifier HUD = new Identifier("reeled", "textures/gui/fishing_hud.png");
    private int animationTicks;
    private float previousStamina, previousTension, stamina, tension;

    private static void art(DrawContext ctx, int x, int y, int u, int v, int w, int h) {
        ctx.drawTexture(HUD, x, y, u, v, w, h, 160, 192);
    }

    private static void label(DrawContext ctx, Text text, int x, int y, int limit, int color) {
        var font = MinecraftClient.getInstance().textRenderer;
        int width = font.getWidth(text);
        float scale = Math.min(1f, (float) limit / Math.max(1, width));
        var m = ctx.getMatrices();
        m.push();
        m.translate(x, y, 0);
        m.scale(scale, scale, 1);
        ctx.drawText(font, text, -width / 2, 0, color, false);
        m.pop();
    }

    private void drawFish(DrawContext ctx, float time) {
        float wave = time * 0.15f;
        int tail = Math.round(1 + (float) Math.sin(time * (view.phase() == Phase.SURGE ? 0.65 : 0.32)));
        var m = ctx.getMatrices();
        m.push();
        m.translate(Math.sin(wave * 0.6) * 2, Math.sin(wave) * 1.3, 0);
        art(ctx, 32, 9, 88 + tail * 23, 153, 20, 10);
        m.pop();
        for (int i = 0; i < 3; i++) {
            int x = 22 + i * 16 + (int) (3 * Math.sin(wave + i));
            ctx.fill(x, 20, x + 5, 21, ReeledTheme.argb(255, ReeledTheme.RIVER_WATER));
        }
    }

    private void drawStruggle(DrawContext ctx, MinecraftClient client, float time) {
        boolean full = view.tension() == FishingPackets.METER_MAX;
        boolean high = view.tension() >= HIGH_TENSION;
        boolean warning = view.phase() == Phase.WARNING;
        boolean surge = view.phase() == Phase.SURGE;
        float fraction = time - animationTicks;
        meter(ctx, 24, "stamina", view.stamina(), previousStamina + fraction * (stamina - previousStamina),
                88, ReeledTheme.SHALLOW_WATER, time, false);
        meter(ctx, 60, "tension", view.tension(), full ? FishingPackets.METER_MAX
                        : previousTension + fraction * (tension - previousTension),
                high ? 128 : 108, full ? ReeledTheme.CORAL_RED : high ? ReeledTheme.AMBER : ReeledTheme.SHALLOW_WATER, time, full);
        // The notch marks the high-tension threshold. Warnings use the live value, independent of interpolation.
        ctx.fill(48, 64, 53, 66, ReeledTheme.argb(255, ReeledTheme.AMBER));
        ctx.fill(67, 64, 72, 66, ReeledTheme.argb(255, ReeledTheme.AMBER));
        if (high || warning || surge) {
            art(ctx, 38, 59 + Math.round((float) Math.sin(time * 0.25)), 103, 177, 8, 8);
        }
        Text hint = full ? Text.translatable("fishing.reeled.release_now") : switch (view.phase()) {
            case WARNING -> Text.translatable("fishing.reeled.warning");
            case SURGE -> Text.translatable(recoverySurge ? "fishing.reeled.recovery" : "fishing.reeled.surge");
            default -> high ? Text.translatable("fishing.reeled.relax")
                    : Text.translatable("fishing.reeled.hold", client.options.attackKey.getBoundKeyLocalizedText());
        };
        boolean pull = view.pullStrength() > 0;
        label(ctx, hint, 42, pull || view.unsteady() ? 162 : 168, 66, full ? ReeledTheme.DANGER_TEXT : high || surge || warning ? ReeledTheme.AMBER : ReeledTheme.SOFT_IVORY);
        if (view.unsteady()) {
            label(ctx, Text.translatable("fishing.reeled.unsteady"), 42, 174, 66, ReeledTheme.AMBER);
        } else if (pull) {
            boolean braced = client.player.isSneaking();
            Text brace = braced ? Text.translatable("fishing.reeled.braced")
                    : Text.translatable("fishing.reeled.brace", client.options.sneakKey.getBoundKeyLocalizedText());
            label(ctx, brace, 42, 174, 66, braced ? ReeledTheme.REED_GREEN : ReeledTheme.MIST_GRAY);
        }
    }

    private static void meter(DrawContext ctx, int center, String key, int value, float amount,
                              int u, int color, float time, boolean full) {
        label(ctx, Text.translatable("fishing.reeled." + key), center, 27, 32, full ? ReeledTheme.DANGER_TEXT : color);
        art(ctx, center - 12, 36, 88, 0, 24, 108);
        int height = Math.round(100 * amount / FishingPackets.METER_MAX);
        int top = 140 - height;
        if (full) {
            ctx.fillGradient(center - 8, top, center + 8, 140, ReeledTheme.argb(255, ReeledTheme.CORAL_RED), ReeledTheme.argb(255, ReeledTheme.DANGER_SHADOW));
        } else {
            for (int y = top; y < 140; y += 35) {
                art(ctx, center - 8, y, u, y == top ? 112 : 113, 16, Math.min(35, 140 - y));
            }
        }
        for (int y = 50; y < 140; y += 10) {
            ctx.fill(center - 8, y, center - 5, y + 1, ReeledTheme.argb(0x99, ReeledTheme.RIVER_WATER));
            ctx.fill(center + 5, y, center + 8, y + 1, ReeledTheme.argb(0x99, ReeledTheme.RIVER_WATER));
        }
        for (int i = 0; i < 3; i++) {
            int y = 138 - (int) ((time * 0.55f + 33 * i) % 100);
            if (y <= top + 1) continue;
            int x = center - 3 + i * 3 + Math.round((float) Math.sin(time * 0.1 + i));
            ctx.fill(x, y, x + 1, y + 2, ReeledTheme.argb(0x77, ReeledTheme.SOFT_IVORY));
        }
        label(ctx, Text.literal(value + "%"), center, 146, 32, ReeledTheme.SOFT_IVORY);
    }

    private void drawLanding(DrawContext ctx, MinecraftClient client, float shownTick, float time) {
        float phaseTick = Math.max(0, shownTick - view.phaseStartTick());
        float step = 100f / TimingBar.SWEEP_TICKS;
        TimingBar.Round landing = view.landing();
        float marker = 140 - landing.position(phaseTick) * step;
        label(ctx, Text.translatable("fishing.reeled.landing"), 42, 27, 66, ReeledTheme.REED_GREEN);
        art(ctx, 22, 36, 114, 0, 40, 108);
        int color = FishRarityColors.color(landing.rarity());
        // The glow is cosmetic. The bright rim still marks the exact hittable area.
        for (int start : landing.starts()) {
            int bottom = 140 - Math.round(start * step);
            int top = 140 - Math.round((start + landing.width()) * step);
            int glow = 26 + Math.round(12 * (float) Math.sin(time * 0.12 + start * 0.35));
            ctx.fill(24, top - 2, 60, bottom + 2, (glow << 24) | color);
            ctx.fill(26, top, 58, bottom, 0xFF000000 | color);
            ctx.fill(27, top + 1, 57, bottom - 1, ReeledTheme.argb(0xAA, ReeledTheme.DEEP_WATER));
            ctx.fill(27, top + 1, 57, top + 2, 0x66000000 | color);
        }
        float flash = 1.0f - (time - flashStartedAt) / 7.0f;
        if (flashedStart >= 0 && flash > 0) {
            int bottom = 140 - Math.round(flashedStart * step);
            int top = 140 - Math.round((flashedStart + landing.width()) * step);
            ctx.fill(23, top - 2, 61, bottom + 2, (Math.round(140 * flash) << 24) | color);
        }
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, marker, 0);
        art(ctx, 22, -2, 88, 168, 40, 4);
        ctx.getMatrices().pop();
        Text progress = landing.required() > 1
                ? Text.translatable("fishing.reeled.landing_progress", landing.completed(), landing.required())
                : Text.translatable("fishing.reeled.target");
        label(ctx, progress, 42, 146, 68, color);
        Text hint = view.unsteady() ? Text.translatable("fishing.reeled.unsteady")
                : attackWasHeld ? Text.translatable("fishing.reeled.release_to_land")
                : Text.translatable("fishing.reeled.click", client.options.attackKey.getBoundKeyLocalizedText());
        label(ctx, hint, 42, 168, 66, view.unsteady() ? ReeledTheme.AMBER : ReeledTheme.SOFT_IVORY);
        drawnTick = shownTick;
        drawnLanding = view.phaseStartTick();
    }
}
