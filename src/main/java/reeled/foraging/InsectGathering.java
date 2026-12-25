package reeled.foraging;

import java.util.function.IntUnaryOperator;
import java.util.HashMap;
import java.util.Map;

/** Gathering balance, kept independent of world and item registration for verification. */
final class InsectGathering {
    static final int SCOOP_TICKS = 20;
    private static final int MIN_INSECTS = 2;
    private static final int MAX_INSECTS = 7;
    private final Map<Long, Integer> remaining = new HashMap<>();

    InsectGathering() {}

    /** Restores finite supplies, retaining exhausted positions rather than rerolling them. */
    InsectGathering(Map<Long, Integer> saved) {
        saved.forEach((pos, count) -> remaining.put(pos, Math.max(0, Math.min(MAX_INSECTS, count))));
    }

    /** Identifies positions whose initial supply has already been rolled. */
    boolean known(long pos) {
        return remaining.containsKey(pos);
    }

    /** Rolls a block's lifetime supply once; canceled sweeps leave the supply unchanged. */
    int remaining(long pos, IntUnaryOperator nextInt) {
        return remaining.computeIfAbsent(pos, key -> rollCount(nextInt));
    }

    /** Spends one insect after a successful drop; unknown or depleted blocks cannot pay out. */
    boolean consume(long pos) {
        int count = remaining.getOrDefault(pos, 0);
        if (count <= 0) return false;
        remaining.put(pos, count - 1);
        return true;
    }

    /** Returns a detached save snapshot, including exhausted blocks. */
    Map<Long, Integer> snapshot() {
        return Map.copyOf(remaining);
    }

    /** Gives every initial block supply from two through seven an equal chance on the server. */
    static int rollCount(IntUnaryOperator nextInt) {
        return MIN_INSECTS + nextInt.applyAsInt(MAX_INSECTS - MIN_INSECTS + 1);
    }
}
