package reeled.fishing;

import java.util.List;
import reeled.fishing.FishSpecies.Rarity;

/** Shared timing bar dimensions and motion so the client draws the same marker the server judges. */
public final class TimingBar {
    public static final int SWEEP_TICKS = 32;
    public static final int TARGET_WIDTH = 6;

    private TimingBar() {}

    /** Returns the marker position in the range 0 to SWEEP_TICKS, reversing at each end. */
    public static float position(float elapsedTicks) {
        float sweep = elapsedTicks % (2 * SWEEP_TICKS);
        return SWEEP_TICKS - Math.abs(sweep - SWEEP_TICKS);
    }

    /** Per-target timing and visible zones shared by the server and HUD. */
    public record Round(float width, int outwardTicks, int returnTicks, int completed, int required,
                        List<Integer> starts, Rarity rarity) {
        public static final Round EMPTY = new Round(TARGET_WIDTH, SWEEP_TICKS, SWEEP_TICKS, 0, 1, List.of(), Rarity.COMMON);

        public float position(float elapsedTicks) {
            float tick = Math.max(0, elapsedTicks) % (outwardTicks + returnTicks);
            return tick <= outwardTicks ? SWEEP_TICKS * tick / outwardTicks
                    : SWEEP_TICKS * (1 - (tick - outwardTicks) / returnTicks);
        }

        public boolean hits(float elapsedTicks) {
            return hitIndex(elapsedTicks) >= 0;
        }

        /** Returns the visible target under the marker, or -1 when the marker is outside all targets. */
        public int hitIndex(float elapsedTicks) {
            float marker = position(elapsedTicks);
            for (int i = 0; i < starts.size(); i++) {
                int start = starts.get(i);
                if (marker >= start && marker <= start + width) return i;
            }
            return -1;
        }
    }

    public static boolean isOnTarget(float elapsedTicks, int targetStart) {
        float marker = position(elapsedTicks);
        return marker >= targetStart && marker <= targetStart + TARGET_WIDTH;
    }
}
