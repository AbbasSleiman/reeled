package reeled.client.fishing;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import reeled.fishing.FishingParticles;

/** Small, local ankle-level puffs using the artist's complete twelve-frame pull animation. */
public final class FishingPullParticle extends SpriteBillboardParticle {
    private static final int ANIMATION_FRAMES = 12, FRAME_TICKS = 2;
    private static final int LIFETIME_TICKS = ANIMATION_FRAMES * FRAME_TICKS, EMISSION_INTERVAL_TICKS = 6;
    private final SpriteProvider sprites;

    /** Sets exact drift velocities: the vanilla velocity constructor would randomize them. */
    private FishingPullParticle(ClientWorld world, double x, double y, double z,
                                double vx, double vy, double vz, SpriteProvider sprites) {
        super(world, x, y, z);
        this.sprites = sprites;
        velocityX = vx; velocityY = vy; velocityZ = vz;
        velocityMultiplier = 0.90f; maxAge = LIFETIME_TICKS; scale = 0.18f;
        updateSprite();
    }

    /** Registers the factory against the existing fishing_pull JSON and sprite atlas entries. */
    public static void register() {
        ParticleFactoryRegistry.getInstance().register(FishingParticles.PULL, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new FishingPullParticle(world, x, y, z, vx, vy, vz, sprites));
    }

    /** Emits only when pull actually adds velocity, with two small puffs and a bounded, settings-aware rate. */
    static void emit(ClientPlayerEntity player, double pullX, double pullZ) {
        ParticlesMode mode = MinecraftClient.getInstance().options.getParticles().getValue();
        int interval = mode == ParticlesMode.DECREASED ? EMISSION_INTERVAL_TICKS * 2 : EMISSION_INTERVAL_TICKS;
        if (mode == ParticlesMode.MINIMAL || player.age % interval != 0 || !player.isOnGround()) return;
        double length = Math.hypot(pullX, pullZ);
        if (length <= 0) return;
        double dx = pullX / length, dz = pullZ / length;
        for (int side : new int[]{-1, 1}) {
            player.clientWorld.addParticle(FishingParticles.PULL,
                    player.getX() - dz * side * 0.14, player.getY() + 0.035, player.getZ() + dx * side * 0.14,
                    -dx * 0.012, 0.006, -dz * 0.012);
        }
    }

    /** Advances through all frames in order; existing particles finish naturally when pulling stops. */
    @Override public void tick() { super.tick(); if (!dead) updateSprite(); }
    /** Integer frame steps include the last frame before expiry, with exactly two ticks per sprite. */
    private void updateSprite() { setSprite(sprites.getSprite(Math.min(age / FRAME_TICKS, ANIMATION_FRAMES - 1), ANIMATION_FRAMES - 1)); }
    /** Respects transparent edges and vanilla particle culling without a separate world render pass. */
    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
}
