package reeled.fishing;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import reeled.fish.FishSpecies.Bait;
import reeled.fish.FishSpecies.Habitat;
import reeled.registry.ReeledItems;
import reeled.rod.ReeledRodItem;
import reeled.rod.RodBait;
import reeled.artifact.*;
import reeled.spot.WaterSpots;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import reeled.artifact.Artifact;
import reeled.artifact.ArtifactBalance;
import reeled.artifact.ArtifactLoot;
import reeled.artifact.ArtifactProgress;
import reeled.artifact.RodArtifacts;
import reeled.debug.FishingPlaytest;
import reeled.fish.FishCatalog;
import reeled.fish.FishSpecies;
import reeled.fish.FishStacks;
import reeled.journal.FishJournal;
import reeled.rod.RodCast;
import reeled.rod.RodType;
import reeled.spot.SpotRules;

/** Owns active casts and applies input, cleanup, and catches on the server thread. */
public final class FishingSessions {
    private static final int DRY_GRACE_TICKS = 10;
    private static final int REEL_SOUND_INTERVAL_TICKS = 10;
    private static final int STRUGGLE_VIEW_INTERVAL_TICKS = 2;
    private static final int LANDING_VIEW_INTERVAL_TICKS = 8;
    private static final Map<ServerPlayerEntity, Cast> CASTS = new HashMap<>();

    private FishingSessions() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Cast cast = CASTS.remove(handler.player);
            if (cast != null) {
                discardBobber(cast);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CASTS.clear());
        ServerPlayNetworking.registerGlobalReceiver(FishingPackets.REEL_STATE,
                (server, player, handler, buffer, responseSender) -> {
                    if (buffer.readableBytes() != FishingPackets.REEL_STATE_BYTES) {
                        return;
                    }
                    var input = FishingPackets.ReelState.decode(buffer);
                    server.execute(() -> acceptReelState(player, input));
                });
        ServerPlayNetworking.registerGlobalReceiver(FishingPackets.LANDING_CLICK,
                (server, player, handler, buffer, responseSender) -> {
                    if (buffer.readableBytes() != FishingPackets.CLICK_BYTES) {
                        return;
                    }
                    FishingPackets.Click click = FishingPackets.Click.decode(buffer);
                    server.execute(() -> acceptClick(player, click));
                });
    }

    /** Captures the casting stack; changing the item in that hand ends this cast. */
    public static void trackCast(ServerPlayerEntity player, Hand hand, FishingBobberEntity bobber) {
        Cast previous = CASTS.get(player);
        if (previous != null && previous.bobber == bobber) {
            return;
        }
        if (previous != null) {
            close(previous);
        }
        // Each cast rolls one fresh wait so the splash doesn't arrive on a fixed beat.
        int waitTicks = BiteTiming.rollWaitTicks(player.getRandom()::nextInt, EnchantmentHelper.getLevel(Enchantments.LURE, player.getStackInHand(hand)));
        CASTS.put(player, new Cast(player, hand, player.getStackInHand(hand), bobber, waitTicks));
        // Notify immediately instead of waiting until the unbaited bobber's first bite attempt.
        if (RodBait.read(player.getStackInHand(hand)).isEmpty()
                && ServerPlayNetworking.canSend(player, FishingPackets.BAIT_REQUIRED)) {
            var packet = PacketByteBufs.create();
            packet.writeBoolean(hand == Hand.MAIN_HAND);
            ServerPlayNetworking.send(player, FishingPackets.BAIT_REQUIRED, packet);
        }
    }

    /** Returns whether this wet tick belongs to Reeled and should skip vanilla loot logic. */
    public static boolean markInWater(FishingBobberEntity bobber) {
        Cast cast = findCast(bobber);
        if (cast == null) {
            return false;
        }
        cast.wetThisTick = true;
        if (cast.swim == null) {
            cast.swimOrigin = bobber.getPos();
            cast.swim = new FishSwim(bobber.getId());
            ((RodCast) bobber).reeled$startSwimming();
        }
        return true;
    }

    /** Supplies horizontal movement to the vanilla move call while preserving its vertical buoyancy. */
    public static Vec3d swimInWater(FishingBobberEntity bobber, Vec3d velocity) {
        Cast cast = findCast(bobber);
        if (cast == null || cast.swim == null) {
            return velocity;
        }
        if (!cast.wetThisTick || (cast.fight != null && cast.fight.isPaused())) {
            return new Vec3d(0, velocity.y, 0);
        }

        Vec3d position = bobber.getPos();
        boolean surge = cast.fight != null && cast.fight.phase() == FishingPackets.Phase.SURGE;
        boolean reeling = cast.fight != null && cast.fight.isReeling();
        FishSwim.Step step = cast.swim.step(position.x - cast.swimOrigin.x, position.z - cast.swimOrigin.z,
                surge, reeling);
        if (canSwimTo(bobber, step.x(), step.z())) {
            return new Vec3d(step.x(), velocity.y, step.z());
        }
        // Slide along a bank when one axis is clear and keep that step inside the same tether.
        if (cast.swim.contains(position.x + step.x() - cast.swimOrigin.x, position.z - cast.swimOrigin.z)
                && canSwimTo(bobber, step.x(), 0)) {
            cast.swim.keepVelocity(step.x(), 0);
            return new Vec3d(step.x(), velocity.y, 0);
        }
        if (cast.swim.contains(position.x - cast.swimOrigin.x, position.z + step.z() - cast.swimOrigin.z)
                && canSwimTo(bobber, 0, step.z())) {
            cast.swim.keepVelocity(0, step.z());
            return new Vec3d(0, velocity.y, step.z());
        }
        cast.swim.keepVelocity(0, 0);
        return new Vec3d(0, velocity.y, 0);
    }

    private static boolean canSwimTo(FishingBobberEntity bobber, double x, double z) {
        BlockPos next = BlockPos.ofFloored(bobber.getX() + x, bobber.getY(), bobber.getZ() + z);
        return bobber.getWorld().getFluidState(next).isIn(FluidTags.WATER)
                && bobber.getWorld().isSpaceEmpty(bobber, bobber.getBoundingBox().stretch(x, 0, z));
    }

    /** A right click during the fight forfeits the hooked fish and uses normal rod durability. */
    public static boolean retractFight(FishingBobberEntity bobber) {
        Cast cast = findCast(bobber);
        if (cast == null || cast.fight == null) {
            return false;
        }
        CASTS.remove(cast.player);
        boolean valid = isValid(cast);
        close(cast);
        if (valid) {
            damageRod(cast);
            showResult(cast, "retracted");
        }
        return true;
    }

    private static Cast findCast(FishingBobberEntity bobber) {
        if (bobber.getPlayerOwner() instanceof ServerPlayerEntity player) {
            Cast cast = CASTS.get(player);
            if (cast != null && cast.bobber == bobber) {
                return cast;
            }
        }
        return null;
    }

    private static Cast activeCast(ServerPlayerEntity player, int bobberId) {
        Cast cast = CASTS.get(player);
        return cast != null && cast.fight != null && cast.bobber.getId() == bobberId && isValid(cast) ? cast : null;
    }

    private static void acceptReelState(ServerPlayerEntity player, FishingPackets.ReelState input) {
        Cast cast = activeCast(player, input.bobberId());
        if (cast != null) {
            // Input only updates intent. The fight applies stamina and tension changes once per server tick.
            cast.fight.setReeling(input.held());
        }
    }

    private static void acceptClick(ServerPlayerEntity player, FishingPackets.Click click) {
        Cast cast = activeCast(player, click.bobberId());
        if (cast == null) {
            return;
        }

        // A movement packet can arrive between server ticks. Check its displacement before scoring the click.
        if (cast.grip.withNewPosition(cast.player.getX(), cast.player.getY(), cast.player.getZ(),
                cast.player.isSneaking())) {
            return;
        }
        FishingPackets.Phase previousPhase = cast.fight.phase();
        int previousHits = cast.fight.completedHits();
        ReelFight.Outcome outcome = cast.fight.click(click.landingStartTick(), click.shownTick());
        if (outcome != ReelFight.Outcome.ONGOING) {
            // Remove ownership before closing the fight or granting loot. Late clicks can no longer match it.
            CASTS.remove(player);
            finishFight(cast, outcome);
        } else if (cast.fight.phase() != previousPhase || cast.fight.completedHits() != previousHits) {
            sendView(cast);
        }
    }

    private static void tick() {
        var casts = CASTS.values().iterator();
        while (casts.hasNext()) {
            Cast cast = casts.next();
            if (!isValid(cast)) {
                casts.remove();
                close(cast);
                continue;
            }

            boolean wet = cast.wetThisTick;
            cast.wetThisTick = false;
            if (cast.fight == null) {
                if (wet && !cast.splashedOnEntry) {
                    cast.splashedOnEntry = true;
                    splash(cast, 0.55f, 1.0f, 6);
                }
                if (wet && --cast.biteWaitTicks == 0 && !beginFight(cast)) {
                    casts.remove();
                    close(cast);
                }
                continue;
            }

            // Allow the bobber to briefly cross the water surface during normal movement.
            cast.dryTicks = wet ? 0 : cast.dryTicks + 1;
            if (cast.dryTicks >= DRY_GRACE_TICKS) {
                casts.remove();
                close(cast);
                showResult(cast, "interrupted");
                continue;
            }
            // Keep the fight on the same clock as the client even during brief surface crossings.
            FishingPackets.Phase previousPhase = cast.fight.phase();
            boolean unsteady = cast.grip.sample(cast.player.getX(), cast.player.getY(), cast.player.getZ(),
                    cast.player.isSneaking());
            boolean gripChanged = cast.fight.updateGrip(unsteady);
            boolean wasFull = cast.fight.isAtFullTension();
            Artifact anomaly = RodArtifacts.equipped(cast.rod, Artifact.Category.ANOMALY);
            ArtifactProgress progress = ArtifactProgress.get(cast.player);
            if (anomaly == Artifact.BORROWED_MOMENT && !cast.fight.isPaused()
                    && (previousPhase == FishingPackets.Phase.WARNING || previousPhase == FishingPackets.Phase.SURGE)
                    && progress.use(cast.player, anomaly, ArtifactBalance.BORROWED_COOLDOWN))
                cast.fight.pause(ArtifactBalance.BORROWED_PAUSE_TICKS);
            boolean automatic = anomaly == Artifact.STILLWATER_HOURGLASS
                    && cast.player.getServerWorld().getTime() - cast.hookedAt >= ArtifactBalance.AUTO_LAND_DELAY
                    && progress.use(cast.player, anomaly, ArtifactBalance.HOURGLASS_COOLDOWN);
            ReelFight.Outcome outcome = automatic ? cast.fight.autoLand() : cast.fight.tick();
            if (outcome != ReelFight.Outcome.ONGOING) {
                // Remove ownership before closing the view, damaging the rod, or granting loot.
                casts.remove();
                finishFight(cast, outcome);
            } else {
                if (cast.fight.isWarningPulse()) {
                    ((RodCast) cast.bobber).reeled$markBiteDip();
                    splash(cast, 0.55f, 1.25f, 7);
                }
                tickReelSound(cast);
                int viewInterval = cast.fight.phase().isStruggle()
                        ? STRUGGLE_VIEW_INTERVAL_TICKS : LANDING_VIEW_INTERVAL_TICKS;
                if (++cast.ticksSinceView >= viewInterval || gripChanged || wasFull != cast.fight.isAtFullTension() || cast.fight.phase() != previousPhase) {
                    sendView(cast);
                }
            }
        }
    }

    private static boolean isValid(Cast cast) {
        ServerPlayerEntity player = cast.player;
        FishingBobberEntity bobber = cast.bobber;
        return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && player.fishHook == bobber && bobber.getWorld() == player.getWorld()
                && !bobber.isRemoved() && player.getServerWorld().getEntityById(bobber.getId()) == bobber
                && player.getStackInHand(cast.hand) == cast.rod && ReeledRodItem.isSupported(cast.rod);
    }

    private static boolean beginFight(Cast cast) {
        if (!ServerPlayNetworking.canSend(cast.player, FishingPackets.FIGHT_VIEW)) {
            showResult(cast, "client_required");
            return false;
        }
        Bait bait = ReeledItems.baitType(RodBait.read(cast.rod));
        if (bait == null) {
            showResult(cast, "worm_required");
            return false;
        }

        RegistryEntry<Biome> biome = cast.player.getServerWorld().getBiome(cast.bobber.getBlockPos());
        Random random = new Random(cast.player.getRandom().nextLong());
        RodType rod = ReeledRodItem.typeOf(cast.rod);
        WaterSpots spots = WaterSpots.get(cast.player.getServerWorld());
        boolean favorable = spots.contains(cast.player.getServerWorld(), cast.bobber.getX(), cast.bobber.getY(), cast.bobber.getZ());
        cast.spotBonus = favorable;
        Artifact fortune = RodArtifacts.equipped(cast.rod, Artifact.Category.FORTUNE);
        var selected = FishingPlaytest.enabled() ? java.util.Optional.of(FishingPlaytest.species(cast.player))
                : FishCatalog.select(habitatAt(biome), bait, random, fortune, ArtifactProgress.get(cast.player).streak(cast.player), EnchantmentHelper.getLevel(Enchantments.LUCK_OF_THE_SEA, cast.rod), cast.player.getServerWorld().isNight(), favorable);
        if (selected.isEmpty()) {
            showResult(cast, "no_fish");
            return false;
        }

        // Use the same specimen for pull strength and the awarded item, including after a landing retry.
        FishSpecies species = selected.get();
        FishSpecies.Rarity rarity = FishingPlaytest.enabled() ? FishingPlaytest.rarity(cast.player) : species.rarity();
        if (FishingPlaytest.enabled()) {
            cast.player.sendMessage(Text.literal("Playtest: " + rarity.name()), true);
        }
        FishSpecies.Measurements measurements = species.rollMeasurements(random, favorable ? ArtifactBalance.SPOT_QUALITY_LIFT : 0);
        float pullStrength = FishingPull.strength(measurements.lengthCm(), rarity);
        cast.hookedFish = ReeledItems.createCatch(species, measurements);
        cast.swim.hook(measurements.lengthCm(), pullStrength);
        RodCast visual = (RodCast) cast.bobber;
        visual.reeled$setBait(bait);
        visual.reeled$markBiteDip();
        cast.fight = new ReelFight(random, pullStrength, rarity, rod);
        cast.hookedAt = cast.player.getServerWorld().getTime();
        if (RodArtifacts.equipped(cast.rod, Artifact.Category.ANOMALY) == Artifact.SECOND_CHANCE_TOKEN)
            cast.fight.protectLanding(() -> ArtifactProgress.get(cast.player).use(cast.player, Artifact.SECOND_CHANCE_TOKEN, ArtifactBalance.SECOND_CHANCE_COOLDOWN));
        if (RodArtifacts.equipped(cast.rod, Artifact.Category.ANOMALY) == Artifact.TWIN_CURRENT_IDOL && random.nextDouble() < ArtifactBalance.TWIN_CHANCE)
            cast.bonusFish = ReeledItems.createCatch(species, species.rollMeasurements(random, favorable ? ArtifactBalance.SPOT_QUALITY_LIFT : 0));
        cast.grip = new FishingGrip(cast.player.getX(), cast.player.getY(), cast.player.getZ(), pullStrength);
        sendView(cast);
        splash(cast, 0.8f, 1.0f, 12);
        return true;
    }

    /** Classifies the bobber's biome once. Deep oceans need to be checked before oceans. */
    public static Habitat habitatAt(RegistryEntry<Biome> biome) {
        if (biome.isIn(BiomeTags.IS_DEEP_OCEAN)) {
            return Habitat.DEEP_OCEAN;
        }
        if (biome.matchesKey(BiomeKeys.WARM_OCEAN) || biome.matchesKey(BiomeKeys.LUKEWARM_OCEAN)) {
            return Habitat.WARM_OCEAN;
        }
        if (biome.isIn(BiomeTags.IS_OCEAN)) {
            return Habitat.OCEAN;
        }
        if (biome.matchesKey(BiomeKeys.FROZEN_RIVER)) {
            return Habitat.COLD_RIVER;
        }
        if (biome.isIn(BiomeTags.IS_RIVER)) {
            return Habitat.RIVER;
        }
        if (biome.matchesKey(BiomeKeys.SWAMP) || biome.matchesKey(BiomeKeys.MANGROVE_SWAMP)) {
            return Habitat.SWAMP;
        }
        if (biome.matchesKey(BiomeKeys.LUSH_CAVES)) {
            return Habitat.LUSH_CAVE;
        }
        if (biome.isIn(BiomeTags.IS_FOREST)) {
            return Habitat.FOREST_WATER;
        }
        return Habitat.INLAND;
    }

    /** Repeat the bite and surge cues at the bobber so they can be read in the world as well as on the HUD. */
    private static void splash(Cast cast, float volume, float pitch, int particles) {
        FishingBobberEntity bobber = cast.bobber;
        ServerWorld world = cast.player.getServerWorld();
        world.playSound(null, bobber.getX(), bobber.getY(), bobber.getZ(),
                FishingSounds.SPLASH, SoundCategory.NEUTRAL, volume, pitch);
        world.spawnParticles(ParticleTypes.SPLASH, bobber.getX(), bobber.getY(), bobber.getZ(),
                particles, 0.2, 0.08, 0.2, 0.08);
    }

    private static void tickReelSound(Cast cast) {
        if (cast.ticksUntilReelSound > 0) {
            cast.ticksUntilReelSound--;
        }
        // Keep the ratchet tied to held input and leave the surge cue room to be heard.
        if (cast.ticksUntilReelSound == 0 && cast.fight.isReeling()
                && cast.fight.phase() != FishingPackets.Phase.SURGE) {
            playAtRod(cast, FishingSounds.REEL, 0.55f);
            cast.ticksUntilReelSound = REEL_SOUND_INTERVAL_TICKS;
        }
    }

    private static void playAtRod(Cast cast, SoundEvent sound, float volume) {
        ServerPlayerEntity player = cast.player;
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundCategory.NEUTRAL, volume, 1.0f);
    }

    private static void sendView(Cast cast) {
        ServerPlayNetworking.send(cast.player, FishingPackets.FIGHT_VIEW, cast.fight.view(cast.bobber.getId()).encode());
        cast.ticksSinceView = 0;
    }

    /** Identifies the exact cast so delayed bonus indicators cannot attach to a newly thrown bobber. */
    public record SpotFeedback(int bobberId, int status) {}

    /** Reports current placement before a bite and the bonus actually used for the specimen after a bite. */
    public static SpotFeedback spotFeedback(ServerPlayerEntity player) {
        Cast cast = CASTS.get(player);
        if (cast == null || !isValid(cast)) return new SpotFeedback(-1, reeled.spot.SpotRules.BONUS_NONE);
        boolean hooked = cast.fight != null;
        boolean inside = !hooked && WaterSpots.get(player.getServerWorld()).contains(player.getServerWorld(),
                cast.bobber.getX(), cast.bobber.getY(), cast.bobber.getZ());
        return new SpotFeedback(cast.bobber.getId(), reeled.spot.SpotRules.bonusStatus(hooked, inside, cast.spotBonus));
    }

    private static void finishFight(Cast cast, ReelFight.Outcome outcome) {
        int baitCost = ReelFight.baitCost(outcome);
        if (baitCost > 0) {
            ItemStack bait = RodBait.read(cast.rod);
            if (!bait.isEmpty()) {
                bait.decrement(baitCost);
                RodBait.write(cast.rod, bait);
                cast.player.getInventory().markDirty();
            }
            // Send the leap while the bobber can still identify nearby watching players.
            FishLanding.send(cast.player, cast.bobber, cast.hookedFish);
            FishingPlaytest.advance(cast.player);
            splash(cast, 0.7f, 1.15f, 14);
        }
        close(cast);
        damageRod(cast);
        switch (outcome) {
            case CAUGHT -> {
                playAtRod(cast, FishingSounds.REEL_FINISH, 0.8f);
                FishSpecies caughtSpecies = ReeledItems.speciesOf(cast.hookedFish.getItem());
                var measurements = reeled.fish.FishStacks.measurements(cast.hookedFish);
                if (caughtSpecies != null && !measurements.isEmpty()) {
                    reeled.journal.FishJournal.get(cast.player).record(cast.player, caughtSpecies, measurements.get(0));
                }
                Text fishName = cast.hookedFish.getName();
                // The inventory helper drops the fish at the player if there is no space.
                ArtifactProgress.get(cast.player).caught(cast.player, caughtSpecies != null && caughtSpecies.rarity().ordinal() >= FishSpecies.Rarity.RARE.ordinal());
                cast.player.getInventory().offerOrDrop(cast.hookedFish);
                if (!cast.bonusFish.isEmpty()) {
                    var extra = reeled.fish.FishStacks.measurements(cast.bonusFish);
                    if (caughtSpecies != null && !extra.isEmpty()) reeled.journal.FishJournal.get(cast.player).record(cast.player, caughtSpecies, extra.get(0));
                    cast.player.getInventory().offerOrDrop(cast.bonusFish);
                }
                ArtifactLoot.fishingReward(cast.player);
                cast.player.sendMessage(Text.translatable("fishing.reeled.caught", fishName), true);
            }
            case LINE_SNAPPED -> showResult(cast, "line_snapped");
            case ESCAPED -> showResult(cast, "escaped");
            default -> throw new IllegalArgumentException("A fishing fight must be resolved before finishing");
        }
    }

    private static void damageRod(Cast cast) {
        cast.rod.damage(1, cast.player, player -> {
            player.sendToolBreakStatus(cast.hand);
            for (Artifact.Category category : Artifact.Category.values()) {
                ItemStack item = RodArtifacts.read(cast.rod, category);
                if (!item.isEmpty()) { RodArtifacts.write(cast.rod, category, ItemStack.EMPTY); player.getInventory().offerOrDrop(item); }
            }
            // Durability can run out on either outcome. Return any unspent bait before the rod disappears.
            ItemStack bait = RodBait.read(cast.rod);
            if (!bait.isEmpty()) {
                RodBait.write(cast.rod, ItemStack.EMPTY);
                player.getInventory().offerOrDrop(bait);
            }
        });
    }

    private static void showResult(Cast cast, String result) {
        cast.player.sendMessage(Text.translatable("fishing.reeled." + result), true);
    }

    private static void close(Cast cast) {
        if (cast.fight != null && ServerPlayNetworking.canSend(cast.player, FishingPackets.FIGHT_VIEW)) {
            var closed = FishingPackets.View.closed(cast.bobber.getId());
            ServerPlayNetworking.send(cast.player, FishingPackets.FIGHT_VIEW, closed.encode());
        }
        discardBobber(cast);
    }

    private static void discardBobber(Cast cast) {
        // Vanilla clears the player's hook reference when removing a bobber. Leave newer casts alone.
        if (cast.player.fishHook == cast.bobber && !cast.bobber.isRemoved()) {
            cast.bobber.discard();
        }
    }

    /** Binds a cast and its optional hooked fish and fight to a player, bobber, and rod. */
    private static final class Cast {
        private final ServerPlayerEntity player;
        private final Hand hand;
        private final ItemStack rod;
        private final FishingBobberEntity bobber;
        private int biteWaitTicks;
        private boolean wetThisTick;
        private boolean splashedOnEntry;
        private int ticksUntilReelSound;
        private ReelFight fight;
        private FishingGrip grip;
        private ItemStack hookedFish;
        private ItemStack bonusFish = ItemStack.EMPTY;
        private long hookedAt;
        private boolean spotBonus;
        private Vec3d swimOrigin;
        private FishSwim swim;
        private int dryTicks;
        private int ticksSinceView;

        private Cast(ServerPlayerEntity player, Hand hand, ItemStack rod, FishingBobberEntity bobber,
                     int biteWaitTicks) {
            this.player = player;
            this.hand = hand;
            this.rod = rod;
            this.bobber = bobber;
            this.biteWaitTicks = biteWaitTicks;
        }
    }
}
