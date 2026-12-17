package reeled.client;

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
import net.minecraft.util.math.Vec3d;
import reeled.fishing.FishingPackets;
import reeled.fishing.FishingPackets.Phase;
import reeled.fishing.FishingPull;
import reeled.fishing.TimingBar;

/** Shows server fight state and routes the attack binding to reeling or landing. */
final class FishingHud {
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

    void register() {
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
        } else if (snapshot.phase() != view.phase()) {
            recoverySurge = view.phase() == Phase.LANDING && snapshot.phase() == Phase.SURGE;
            clockTick = snapshot.elapsedTicks();
            drawnLanding = -1;
        } else if (Math.abs(clockTick - snapshot.elapsedTicks()) >= CLOCK_RESYNC_TICKS) {
            // The landing marker moves between snapshots. Small packet delays need no correction.
            clockTick = snapshot.elapsedTicks();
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

        int width = Math.min(176, context.getScaledWindowWidth() - 16);
        int x = (context.getScaledWindowWidth() - width) / 2;
        int y = context.getScaledWindowHeight() - 88;
        int panelHeight = view.phase().isStruggle() ? 52 : 43;
        context.fill(x - 5, y - 5, x + width + 5, y + panelHeight, 0xE81B2528);
        if (view.phase() == Phase.LANDING) {
            drawLanding(context, client, x, y, width, clockTick + tickDelta);
        } else {
            drawStruggle(context, client, x, y, width);
        }
    }

    private void drawStruggle(DrawContext context, MinecraftClient client, int x, int y, int width) {
        Text hint = switch (view.phase()) {
            case WARNING -> Text.translatable("fishing.reeled.warning");
            case SURGE -> Text.translatable(recoverySurge ? "fishing.reeled.recovery" : "fishing.reeled.surge");
            default -> view.tension() >= HIGH_TENSION
                    ? Text.translatable("fishing.reeled.relax")
                    : Text.translatable("fishing.reeled.hold", client.options.attackKey.getBoundKeyLocalizedText());
        };
        int hintColor = switch (view.phase()) {
            case WARNING -> 0xFFD792;
            case SURGE -> 0xFFC3A5;
            default -> 0xFFFFFF;
        };
        context.drawCenteredTextWithShadow(client.textRenderer, hint, x + width / 2, y, hintColor);
        int tensionColor = view.tension() >= HIGH_TENSION ? 0xFFFF8875 : 0xFFF3B96D;
        drawMeter(context, client, x, y + 14, width, "fishing.reeled.stamina", view.stamina(), 0xFF7CD8AD);
        drawMeter(context, client, x, y + 28, width, "fishing.reeled.tension", view.tension(), tensionColor);
        if (view.pullStrength() > 0.0f) {
            boolean braced = client.player.isSneaking();
            Text brace = braced
                    ? Text.translatable("fishing.reeled.braced")
                    : Text.translatable("fishing.reeled.brace", client.options.sneakKey.getBoundKeyLocalizedText());
            context.drawCenteredTextWithShadow(client.textRenderer, brace, x + width / 2, y + 40,
                    braced ? 0xC9FFDC : 0xE3E9E8);
        }
    }

    private static void drawMeter(DrawContext context, MinecraftClient client, int x, int y, int width,
                                  String label, int value, int color) {
        int labelWidth = client.textRenderer.getWidth(Text.translatable(label, FishingPackets.METER_MAX));
        int barX = Math.min(x + labelWidth + 6, x + width - 1);
        int fill = Math.round((x + width - barX) * (value / (float) FishingPackets.METER_MAX));
        context.drawTextWithShadow(client.textRenderer, Text.translatable(label, value), x, y, 0xFFFFFF);
        context.fill(barX, y + 1, x + width, y + 8, 0xFF324548);
        context.fill(barX, y + 1, barX + fill, y + 8, color);
    }

    private void drawLanding(DrawContext context, MinecraftClient client, int x, int y, int width, float shownTick) {
        float phaseTick = Math.max(0, shownTick - view.phaseStartTick());
        float pixelsPerUnit = (float) width / TimingBar.SWEEP_TICKS;
        int targetLeft = x + Math.round(view.targetStart() * pixelsPerUnit);
        int targetRight = x + Math.round((view.targetStart() + TimingBar.TARGET_WIDTH) * pixelsPerUnit);
        int marker = x + Math.round(TimingBar.position(phaseTick) * pixelsPerUnit);

        Text hint = attackWasHeld
                ? Text.translatable("fishing.reeled.release_to_land")
                : Text.translatable("fishing.reeled.click", client.options.attackKey.getBoundKeyLocalizedText());
        context.drawCenteredTextWithShadow(client.textRenderer,
                Text.translatable("fishing.reeled.landing"), x + width / 2, y, 0xC9FFDC);

        // Outline the target and marker so the intersection stays readable without relying on color alone.
        context.fill(x, y + 13, x + width, y + 27, 0xFF324548);
        context.fill(targetLeft, y + 13, targetRight, y + 27, 0xFFC9FFDC);
        context.fill(targetLeft + 1, y + 14, targetRight - 1, y + 26, 0xFF4C916D);
        context.fill(marker - 2, y + 10, marker + 2, y + 30, 0xFF11191B);
        context.fill(marker - 1, y + 10, marker + 1, y + 30, 0xFFFFF3D4);
        context.drawCenteredTextWithShadow(client.textRenderer, hint, x + width / 2, y + 32, 0xFFFFFF);

        drawnTick = shownTick;
        drawnLanding = view.phaseStartTick();
    }
}
