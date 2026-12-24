package reeled.fishing;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Registers the supplied pull-particle resource on both sides; animation stays client-owned. */
public final class FishingParticles {
    public static final DefaultParticleType PULL = FabricParticleTypes.simple();
    private FishingParticles() {}
    /** Reuses the existing twelve-frame particle definition without modifying artwork. */
    public static void register() { Registry.register(Registries.PARTICLE_TYPE, new Identifier("reeled", "fishing_pull"), PULL); }
}
