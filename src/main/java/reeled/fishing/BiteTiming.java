package reeled.fishing;

import java.util.function.IntUnaryOperator;

/** Default server bite timing, in wet ticks; comparable to vanilla with a slightly longer upper end. */
final class BiteTiming {
    private static final int MIN_WAIT_TICKS = 5 * 20;
    private static final int MAX_WAIT_TICKS = 35 * 20;

    private BiteTiming() {}

    /** Rolls one inclusive 5-35 second wait per cast; time on land does not advance it. */
    static int rollWaitTicks(IntUnaryOperator nextInt) {
        return rollWaitTicks(nextInt, 0);
    }
    /** Lure changes only bite speed: five seconds per level with a one-second lower bound. */
    static int rollWaitTicks(IntUnaryOperator nextInt, int lure) {
        int base = MIN_WAIT_TICKS + nextInt.applyAsInt(MAX_WAIT_TICKS - MIN_WAIT_TICKS + 1);
        return Math.max(20, base - Math.max(0, Math.min(5, lure)) * 100);
    }
}