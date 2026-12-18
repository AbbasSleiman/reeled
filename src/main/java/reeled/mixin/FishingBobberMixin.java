package reeled.mixin;

import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fishing.FishingSessions;
import reeled.fishing.FishingCastHand;

/** Routes a tracked bobber's wet ticks and retrieval to Reeled while keeping vanilla movement. */
@Mixin(FishingBobberEntity.class)
abstract class FishingBobberMixin implements FishingCastHand {
    @Unique
    private static final TrackedData<Boolean> REELED_OFF_HAND =
            DataTracker.registerData(FishingBobberEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void reeled$trackCastingHand(CallbackInfo callback) {
        ((FishingBobberEntity) (Object) this).getDataTracker().startTracking(REELED_OFF_HAND, false);
    }

    @Override
    public Hand reeled$getCastingHand() {
        return ((FishingBobberEntity) (Object) this).getDataTracker().get(REELED_OFF_HAND) ? Hand.OFF_HAND : Hand.MAIN_HAND;
    }

    @Override
    public void reeled$setCastingHand(Hand hand) {
        ((FishingBobberEntity) (Object) this).getDataTracker().set(REELED_OFF_HAND, hand == Hand.OFF_HAND);
    }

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
