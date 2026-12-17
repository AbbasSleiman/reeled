package reeled.mixin;

import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fishing.FishingSessions;

/** Routes a tracked bobber's wet ticks and retrieval to Reeled while keeping vanilla movement. */
@Mixin(FishingBobberEntity.class)
abstract class FishingBobberMixin {
    @Inject(method = "tickFishingLogic", at = @At("HEAD"), cancellable = true)
    private void reeled$replaceVanillaBites(BlockPos pos, CallbackInfo callback) {
        // This vanilla method runs only on the server while the bobber is floating in water.
        if (FishingSessions.markInWater((FishingBobberEntity) (Object) this)) {
            callback.cancel();
        }
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void reeled$cancelFight(ItemStack usedItem, CallbackInfoReturnable<Integer> callback) {
        if (FishingSessions.retractFight((FishingBobberEntity) (Object) this)) {
            // Reeled already handled durability on the original casting rod.
            callback.setReturnValue(0);
        }
    }
}
