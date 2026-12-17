package reeled.fishing;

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

    public static boolean isOnTarget(float elapsedTicks, int targetStart) {
        float marker = position(elapsedTicks);
        return marker >= targetStart && marker <= targetStart + TARGET_WIDTH;
    }
}
