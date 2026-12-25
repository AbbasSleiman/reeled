package reeled.rod;

import net.minecraft.util.Hand;
import reeled.fish.FishSpecies;

/** Exposes a cast's entity-tracked rod skin and casting hand to the client. */
public interface RodCast {
    RodType reeled$rodType();

    Hand reeled$rodHand();

    FishSpecies.Bait reeled$bait();

    void reeled$setBait(FishSpecies.Bait bait);

    void reeled$startSwimming();

    long reeled$biteDipTick();

    void reeled$markBiteDip();

    void reeled$setRod(RodType type, Hand hand);
}
