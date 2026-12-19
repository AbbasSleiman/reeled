package reeled.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import reeled.fishing.RodCast;
import reeled.fishing.RodType;

/** Poses the enlarged billboard, line eye, and Worm together without moving the fishing entity. */
public record BobberMotion(boolean custom, double heave, float roll) {
    static final double LINE_HEIGHT = 0.25;
    private static final float SIZE = 0.66f;
    private static final float EYE_Y = 0.375f; // Pixel row 2 on the 16px sprite.
    private static final float HOOK_Y = -0.375f; // Pixel row 14.
    private static final float DIP_TICKS = 9.0f;
    private static final BobberMotion BASIC = new BobberMotion(false, 0, 0);

    public static BobberMotion sample(FishingBobberEntity bobber, float tickDelta) {
        RodCast cast = (RodCast) bobber;
        RodType type = cast.reeled$rodType();
        if (type == RodType.BASIC) {
            return BASIC;
        }

        double liveliness = switch (type) {
            case IRON -> 0.70;
            case RAINFOREST -> 1.20;
            case RIVERWOOD -> 1.0;
            case DEEPWATER -> 0.85;
            default -> 1.0;
        };
        double time = bobber.age + tickDelta;
        double wave = time * (0.15 + liveliness * 0.05) + bobber.getId() * 0.57;
        boolean wet = bobber.isTouchingWater() || bobber.getWorld().getFluidState(
                BlockPos.ofFloored(bobber.getPos().add(0, -0.15, 0))).isIn(FluidTags.WATER);
        double heave = wet ? Math.sin(wave) * 0.035 * liveliness : 0.0;
        float roll = (float) (Math.sin(wave * 0.8) * (wet ? 8.0 : 15.0) * liveliness);

        // Keep the pull sharp at the bite and let the float ease out of the dip.
        long dipTick = cast.reeled$biteDipTick();
        if (dipTick >= 0) {
            float elapsed = Math.max(0, bobber.getWorld().getTime() - dipTick + tickDelta);
            float progress = MathHelper.clamp(elapsed / DIP_TICKS, 0, 1);
            heave -= Math.sin(Math.PI * progress) * (1.0 - progress) * 0.46;
            roll += (float) (Math.sin(progress * 2 * Math.PI) * (1.0 - progress) * 23);
        }
        return new BobberMotion(true, heave, roll);
    }

    public void scaleSprite(MatrixStack matrices, float x, float y, float z) {
        if (custom) {
            matrices.translate(0, LINE_HEIGHT + heave, 0);
            matrices.scale(SIZE, SIZE, SIZE);
        } else {
            matrices.scale(x, y, z);
        }
    }

    public void alignSprite(MatrixStack matrices) {
        if (custom) {
            // Rock around the line eye at the top of the float.
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
            matrices.translate(0, -EYE_Y, 0);
        }
    }

    void alignBait(MatrixStack matrices, MinecraftClient client) {
        if (custom) {
            scaleSprite(matrices, SIZE, SIZE, SIZE);
            matrices.multiply(client.getEntityRenderDispatcher().getRotation());
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
            alignSprite(matrices);
            matrices.translate(0, HOOK_Y, 0.015);
            matrices.scale(0.34f, 0.34f, 0.34f);
        } else {
            matrices.translate(0, -0.16, 0);
            matrices.multiply(client.gameRenderer.getCamera().getRotation());
            matrices.scale(0.20f, 0.20f, 0.20f);
        }
    }
}
