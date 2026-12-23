package reeled.client;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import reeled.Reeled;
import reeled.fishing.RodCast;
import reeled.fishing.RodType;

/** Resolves a bobber's cosmetic layers and the cast-model predicate from its tracked rod type. */
public record RodVisuals(RenderLayer bobber, int edge, int thread, int glint) {
    private static final Map<RodType, RodVisuals> CUSTOM = new EnumMap<>(RodType.class);
    private static final RodVisuals BASIC = new RodVisuals(RenderLayer.getEntityCutout(
            new Identifier(Reeled.MOD_ID, "textures/entity/bobber/fishing_rod.png")), 0x685348, 0xcfb28d, 0xffe9c6);

    static void register() {
        add(RodType.IRON, 0x654437, 0xd1a67c, 0xf8e1ba);
        add(RodType.RAINFOREST, 0x39552f, 0xa9ca54, 0xe9f498);
        add(RodType.RIVERWOOD, 0x17535a, 0x72bab0, 0xa6f4df);
        add(RodType.DEEPWATER, 0x373868, 0x77b9dc, 0xc2d2fb);
    }

    private static void add(RodType type, int edge, int thread, int glint) {
        Identifier texture = new Identifier(Reeled.MOD_ID, "textures/entity/bobber/" + type.id() + ".png");
        CUSTOM.put(type, new RodVisuals(RenderLayer.getEntityCutout(texture), edge, thread, glint));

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
