package reeled.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import reeled.fishing.FishingCastHand;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtils;

/** Renders the vanilla fishing rod with Reeled's GeckoLib rig and publishes its posed line attachment. */
public final class FishingRodRenderer {
    private static final String LINE_TIP = "line_tip";
    private static final int CAST_START_WINDOW_TICKS = 4;
    private static final int CAST_RENDER_WINDOW_TICKS = 25;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("cast").thenLoop("idle");
    private static LivingEntity holder;

    private final Map<FishingBobberEntity, RodPose> castPoses = new WeakHashMap<>();
    private final RodPose idle = new RodPose(-1, IDLE);
    private final GeoObjectRenderer<RodPose> renderer = new GeoObjectRenderer<>(new RodModel()) {
        @Override
        public long getInstanceId(RodPose pose) {
            return pose.id;
        }
    };
    private FishingBobberEntity renderedBobber;
    private boolean firstPerson;

    private FishingRodRenderer() {
        renderer.addRenderLayer(new GeoRenderLayer<>(renderer) {
            @Override
            public void renderForBone(MatrixStack matrices, RodPose pose, GeoBone bone, RenderLayer layer,
                                      VertexConsumerProvider buffers, VertexConsumer buffer, float tickDelta,
                                      int light, int overlay) {
                if (renderedBobber != null && LINE_TIP.equals(bone.getName())) {
                    Vector3f tip = matrices.peek().getPositionMatrix().transformPosition(
                            bone.getPivotX() / 16, bone.getPivotY() / 16, bone.getPivotZ() / 16, new Vector3f());
                    FishingLineRenderPass.captureTip(renderedBobber, firstPerson, tip);
                }
            }
        });
    }

    static void register() {
        FishingRodRenderer rod = new FishingRodRenderer();
        BuiltinItemRendererRegistry.INSTANCE.register(Items.FISHING_ROD, rod::render);
    }

    /** The Fabric built-in item callback omits the living holder supplied by the vanilla entry point. */
    public static void withHolder(LivingEntity entity, Runnable render) {
        LivingEntity previous = holder;
        holder = entity;
        try {
            render.run();
        } finally {
            holder = previous;
        }
    }

    private void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices,
                        VertexConsumerProvider buffers, int light, int overlay) {
        FishingBobberEntity previousBobber = renderedBobber;
        boolean previousFirstPerson = firstPerson;
        renderedBobber = getCastBobber(mode);
        firstPerson = mode.isFirstPerson();

        RodPose pose = idle;
        if (renderedBobber != null && renderedBobber.age < CAST_RENDER_WINDOW_TICKS) {
            pose = castPoses.computeIfAbsent(renderedBobber, bobber -> bobber.age < CAST_START_WINDOW_TICKS
                    ? new RodPose(bobber.getId(), CAST) : idle);
        }

        // Held frames pivot around the grip. Inventory and world displays center the whole rod.
        matrices.push();
        matrices.translate(0, -(isHeld(mode) ? 3 : 13) / 16.0, 0);
        try {
            RenderLayer layer = RenderLayer.getEntityCutoutNoCull(renderer.getTextureLocation(pose));
            VertexConsumer vertices = ItemRenderer.getDirectItemGlintConsumer(buffers, layer, false, stack.hasGlint());
            renderer.render(matrices, pose, buffers, layer, vertices, light);
        } finally {
            matrices.pop();
            renderedBobber = previousBobber;
            firstPerson = previousFirstPerson;
        }
    }

    private static FishingBobberEntity getCastBobber(ModelTransformationMode mode) {
        if (!isHeld(mode) || !(holder instanceof PlayerEntity player) || player.fishHook == null
                || player.fishHook.isRemoved()) {
            return null;
        }
        FishingBobberEntity bobber = player.fishHook;
        Hand hand = ((FishingCastHand) bobber).reeled$getCastingHand();
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean left = mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND
                || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND;
        return (left == (arm == Arm.LEFT)) ? bobber : null;
    }

    private static boolean isHeld(ModelTransformationMode mode) {
        return mode.isFirstPerson() || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND
                || mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND;
    }

    /** A one-shot controller per bobber lets players cast independently without modifying item NBT. */
    private static final class RodPose implements GeoAnimatable {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private final long id;
        private final RawAnimation animation;

        private RodPose(long id, RawAnimation animation) {
            this.id = id;
            this.animation = animation;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "rod", 0, state -> state.setAndContinue(animation)));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public double getTick(Object context) {
            return RenderUtils.getCurrentTick();
        }
    }

    private static final class RodModel extends GeoModel<RodPose> {
        private static final Identifier MODEL = new Identifier("reeled", "geo/wooden_fishing_rod.geo.json");
        private static final Identifier TEXTURE = new Identifier("reeled", "textures/item/wooden_fishing_rod.png");
        private static final Identifier ANIMATIONS = new Identifier("reeled", "animations/wooden_fishing_rod.animation.json");

        @Override
        public Identifier getModelResource(RodPose pose) {
            return MODEL;
        }

        @Override
        public Identifier getTextureResource(RodPose pose) {
            return TEXTURE;
        }

        @Override
        public Identifier getAnimationResource(RodPose pose) {
            return ANIMATIONS;
        }
    }
}
