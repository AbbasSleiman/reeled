package reeled.client.rod;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.rod.RodCast;
import reeled.rod.RodType;
import reeled.rod.FishingLineStyle;

/** Resolves a bobber's cosmetic layers and the cast-model predicate from its tracked rod type. */
public record RodVisuals(RenderLayer bobber, int edge, int thread, int glint, float width) {
    private static final Map<RodType, RodVisuals> CUSTOM = new EnumMap<>(RodType.class);
    // Keep the basic float red-and-white; every upgraded tier uses the same custom silhouette.
    private static final RodVisuals BASIC = create(null, RodType.BASIC);

    public static void register() {
        for (RodType type : RodType.values()) {
            if (type != RodType.BASIC) add(type);
        }
    }

    /** Couples each tier's colored bobber with the material of its fishing line. */
    private static RodVisuals create(RenderLayer bobber, RodType type) {
        FishingLineStyle line = FishingLineStyle.of(type);
        return new RodVisuals(bobber, line.edge(), line.thread(), line.glint(), line.width());
    }

    /** Registers the tier's float texture and cast predicate using its stable item ID. */
    private static void add(RodType type) {
        Identifier texture = new Identifier(Reeled.MOD_ID, "textures/entity/bobber/" + type.id() + ".png");
        CUSTOM.put(type, create(RenderLayer.getEntityCutout(texture), type));
        var item = Registries.ITEM.get(new Identifier(Reeled.MOD_ID, type.id()));
        ModelPredicateProviderRegistry.register(item, new Identifier(Reeled.MOD_ID, "cast"),
                (stack, world, entity, seed) -> {
                    if (entity instanceof PlayerEntity player && player.fishHook instanceof RodCast cast
                            && cast.reeled$rodType() == type && player.getStackInHand(cast.reeled$rodHand()) == stack) {
                        return 1.0f;
                    }
                    return 0.0f;
                });
    }

    public static RodVisuals of(FishingBobberEntity bobber) {
        return bobber instanceof RodCast cast ? CUSTOM.getOrDefault(cast.reeled$rodType(), BASIC) : BASIC;
    }
}
