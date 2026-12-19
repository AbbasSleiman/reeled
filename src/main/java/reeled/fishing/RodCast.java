package reeled.fishing;

import net.minecraft.util.Hand;

/** Exposes a cast's entity-tracked rod skin and casting hand to the client. */
public interface RodCast {
    RodType reeled$rodType();

    Hand reeled$rodHand();

    boolean reeled$hasBait();

    void reeled$setBait(boolean baited);

    void reeled$startSwimming();

    long reeled$biteDipTick();

    void reeled$markBiteDip();

    void reeled$setRod(RodType type, Hand hand);
}
