package reeled.fishing;

import net.minecraft.util.Hand;

/** Exposes the casting hand stored in the bobber's synchronized entity data. */
public interface FishingCastHand {
    Hand reeled$getCastingHand();

    void reeled$setCastingHand(Hand hand);
}
