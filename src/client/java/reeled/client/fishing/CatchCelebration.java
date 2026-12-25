package reeled.client.fishing;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Client effects for a server-confirmed high rarity catch. Only the angler's camera zooms. */
public final class CatchCelebration {
    private static final int DURATION_TICKS = 60;
    private static final int PULSE_INTERVAL_TICKS = 10;
    private static final int ZOOM_EASE_TICKS = 8;
    private static final double ZOOM_AMOUNT = 0.075;
    private static final List<Effect> ACTIVE = new ArrayList<>();
    private static ClientWorld effectWorld;
    private static int ticksLeft;

    private CatchCelebration() {}

    static void play(MinecraftClient client, int anglerId, Vec3d origin, int color) {
        ClientWorld world = client.world;
        if (world == null) return;
        var dust = new DustParticleEffect(new Vector3f((color >> 16 & 255) / 255f,
                (color >> 8 & 255) / 255f, (color & 255) / 255f), 0.9f);
        updateWorld(world);
        Effect effect = new Effect(anglerId, origin, dust);
        ACTIVE.add(effect);
        pulse(client, world, effect);
        if (client.player != null && client.player.getId() == anglerId) ticksLeft = DURATION_TICKS;
    }

    private static void pulse(MinecraftClient client, ClientWorld world, Effect effect) {
        if (client.options.getParticles().getValue() == ParticlesMode.MINIMAL) return;
        int lifetime = Math.min(14, DURATION_TICKS - effect.age);
        Vec3d origin = effect.origin;
        // Space small pulses out so the celebration stays visible without filling the screen.
        burst(client, origin.add(0, 0.16, 0), effect.dust, effect.age == 0 ? 7 : 3, 0.24, effect.age * 0.19, lifetime);
        var glow = client.particleManager.addParticle(ParticleTypes.END_ROD, origin.x, origin.y + 0.23,
                origin.z, 0, 0.025, 0);
        if (glow != null) glow.setMaxAge(lifetime);
        if (world.getEntityById(effect.anglerId) instanceof net.minecraft.entity.player.PlayerEntity angler) {
            burst(client, angler.getPos().add(0, 0.65, 0), effect.dust, effect.age == 0 ? 6 : 3, 0.48,
                    effect.age * 0.19, lifetime);
        }
    }

    private static void burst(MinecraftClient client, Vec3d center, DustParticleEffect dust, int count,
                              double radius, double rotation, int lifetime) {
        for (int i = 0; i < count; i++) {
            double angle = rotation + i * (2 * Math.PI / count);
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            var particle = client.particleManager.addParticle(dust, center.x + x, center.y + (i % 3) * 0.13,
                    center.z + z, x * 0.08, 0.028, z * 0.08);
            if (particle != null) particle.setMaxAge(Math.min(particle.getMaxAge(), lifetime));
        }
    }

    static void tick(MinecraftClient client) {
        updateWorld(client.world);
        if (effectWorld == null || client.isPaused()) return;
        if (ticksLeft > 0) ticksLeft--;
        for (Iterator<Effect> it = ACTIVE.iterator(); it.hasNext();) {
            Effect effect = it.next();
            if (++effect.age >= DURATION_TICKS) {
                it.remove();
            } else if (effect.age % PULSE_INTERVAL_TICKS == 0) {
                pulse(client, effectWorld, effect);
            }
        }
    }

    private static void updateWorld(ClientWorld world) {
        if (world != effectWorld) {
            ACTIVE.clear();
            ticksLeft = 0;
            effectWorld = world;
        }
    }

    public static double fovScale(float tickDelta) {
        if (ticksLeft <= 0) return 1.0;
        double elapsed = DURATION_TICKS - ticksLeft + tickDelta;
        double blend = Math.max(0, Math.min(1, Math.min(elapsed, DURATION_TICKS - elapsed) / ZOOM_EASE_TICKS));
        return 1.0 - ZOOM_AMOUNT * blend * blend * (3 - 2 * blend);
    }

    private static final class Effect {
        private final int anglerId;
        private final Vec3d origin;
        private final DustParticleEffect dust;
        private int age;

        private Effect(int anglerId, Vec3d origin, DustParticleEffect dust) {
            this.anglerId = anglerId;
            this.origin = origin;
            this.dust = dust;
        }
    }
}
