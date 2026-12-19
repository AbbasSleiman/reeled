package reeled.mixin;

import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reeled.fishing.FishingSessions;
import reeled.fishing.FishSpecies.Bait;
import reeled.fishing.RodCast;
import reeled.fishing.RodType;
import reeled.item.ReeledRodItem;

/** Routes a tracked bobber's wet ticks and retrieval to Reeled while keeping vanilla movement. */
@Mixin(FishingBobberEntity.class)
abstract class FishingBobberMixin implements RodCast {
    @Unique
    private static final TrackedData<String> REELED_ROD =
            DataTracker.registerData(FishingBobberEntity.class, TrackedDataHandlerRegistry.STRING);
    @Unique
    private static final TrackedData<Boolean> REELED_ROD_OFF_HAND =
            DataTracker.registerData(FishingBobberEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    @Unique
    private static final TrackedData<String> REELED_BAITED =
            DataTracker.registerData(FishingBobberEntity.class, TrackedDataHandlerRegistry.STRING);

    @Unique
    private static final TrackedData<Long> REELED_BITE_DIP_TICK =
            DataTracker.registerData(FishingBobberEntity.class, TrackedDataHandlerRegistry.LONG);

    @Unique
    private static final TrackedData<Boolean> REELED_SWIMMING =
            DataTracker.registerData(FishingBobberEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    @Unique
    private int reeled$swimLerpTicks;
    @Unique
    private double reeled$swimTargetX;
    @Unique
    private double reeled$swimTargetZ;

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void reeled$initRodAppearance(CallbackInfo callback) {
        var tracker = ((FishingBobberEntity) (Object) this).getDataTracker();
        tracker.startTracking(REELED_ROD, RodType.BASIC.id());
        tracker.startTracking(REELED_ROD_OFF_HAND, false);
        tracker.startTracking(REELED_BAITED, "");
        tracker.startTracking(REELED_BITE_DIP_TICK, -1L);
        tracker.startTracking(REELED_SWIMMING, false);
    }

    @Override
    public RodType reeled$rodType() {
        return RodType.fromId(((FishingBobberEntity) (Object) this).getDataTracker().get(REELED_ROD));
    }

    @Override
    public Hand reeled$rodHand() {
        return ((FishingBobberEntity) (Object) this).getDataTracker().get(REELED_ROD_OFF_HAND)
                ? Hand.OFF_HAND : Hand.MAIN_HAND;
    }

    @Override
    public void reeled$setRod(RodType type, Hand hand) {
        var tracker = ((FishingBobberEntity) (Object) this).getDataTracker();
        tracker.set(REELED_ROD, type.id());
        tracker.set(REELED_ROD_OFF_HAND, hand == Hand.OFF_HAND);
    }

    @Override
    public Bait reeled$bait() {
        String id = ((FishingBobberEntity) (Object) this).getDataTracker().get(REELED_BAITED);
        return Bait.byId(id);
    }

    @Override
    public void reeled$setBait(Bait bait) {
        ((FishingBobberEntity) (Object) this).getDataTracker().set(REELED_BAITED, bait == null ? "" : bait.id());
    }

    @Override
    public long reeled$biteDipTick() {
        return ((FishingBobberEntity) (Object) this).getDataTracker().get(REELED_BITE_DIP_TICK);
    }

    @Override
    public void reeled$markBiteDip() {
        if (reeled$rodType() != RodType.BASIC) {
            var bobber = (FishingBobberEntity) (Object) this;
            bobber.getDataTracker().set(REELED_BITE_DIP_TICK, bobber.getWorld().getTime());
        }
    }

    @Override
    public void reeled$startSwimming() {
        ((FishingBobberEntity) (Object) this).getDataTracker().set(REELED_SWIMMING, true);
    }

    @Inject(method = "updateTrackedPositionAndAngles", at = @At("HEAD"))
    private void reeled$receiveSwimPosition(double x, double y, double z, float yaw, float pitch,
                                            int steps, boolean interpolate, CallbackInfo callback) {
        var bobber = (FishingBobberEntity) (Object) this;
        if (bobber.getDataTracker().get(REELED_SWIMMING)) {
            // Vanilla ignores position packets for bobbers. Blend the tracked X/Z while keeping its local buoyancy.
            reeled$swimTargetX = x;
            reeled$swimTargetZ = z;
            reeled$swimLerpTicks = bobber.getType().getTrackTickInterval();
        }
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/projectile/FishingBobberEntity;move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V"),
            index = 1)
    private Vec3d reeled$applySwimMotion(Vec3d velocity) {
        var bobber = (FishingBobberEntity) (Object) this;
        if (!bobber.getDataTracker().get(REELED_SWIMMING)) {
            return velocity;
        }
        if (!bobber.getWorld().isClient) {
            return FishingSessions.swimInWater(bobber, velocity);
        }
        if (reeled$swimLerpTicks <= 0) {
            return new Vec3d(0, velocity.y, 0);
        }
        double stepX = (reeled$swimTargetX - bobber.getX()) / reeled$swimLerpTicks;
        double stepZ = (reeled$swimTargetZ - bobber.getZ()) / reeled$swimLerpTicks;
        reeled$swimLerpTicks--;
        return new Vec3d(stepX, velocity.y, stepZ);
    }

    // Vanilla validates both hands against its own item before letting the bobber stay.
    @Redirect(method = "removeIfInvalid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"), require = 2)
    private boolean reeled$canKeepCasting(ItemStack stack, Item vanillaRod) {
        return ReeledRodItem.isSupported(stack);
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
