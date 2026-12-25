package reeled.client.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.client.fishing.CatchCelebration;

/** Blends a short zoom into first person world FOV without moving the camera or the player's aim. */
@Mixin(GameRenderer.class)
abstract class CatchCameraMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void reeled$zoomOnCatch(Camera camera, float tickDelta, boolean changingFov,
                                   CallbackInfoReturnable<Double> callback) {
        if (changingFov && !camera.isThirdPerson()) {
            double scale = CatchCelebration.fovScale(tickDelta);
            if (scale != 1.0) callback.setReturnValue(callback.getReturnValueD() * scale);
        }
    }
}
