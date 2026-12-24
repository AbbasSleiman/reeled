package reeled.spot;

/** Pure bounded-refresh policy; there is no chunk-owned ticking or background world scan. */
public final class SpotRules {
    public static final long INTERVAL_TICKS = 24000, LIFETIME_TICKS = 12000;
    public static final double SPAWN_CHANCE = 0.70, RADIUS = 2.75;
    public static final int MAX_SPOTS = 4;
    public static final int SEARCH_ATTEMPTS = 16, SYNC_INTERVAL_TICKS = 20, VIEW_DISTANCE = 64;
    public static final int BONUS_NONE = 0, BONUS_READY = 1, BONUS_APPLIED = 2;
    private SpotRules() {}
    /** Uses monotonic world age so changing time of day cannot repeatedly reroll spots. */
    public static long epoch(long time) { return Math.floorDiv(time, INTERVAL_TICKS); }
    /** A late refresh never extends its spot into the next refresh interval. */
    public static long expiry(long time) { return Math.min(time + LIFETIME_TICKS, (epoch(time) + 1) * INTERVAL_TICKS); }
    /** Epoch is consumed even when the chance roll or all sixteen candidate positions fail. */
    public static boolean shouldRefresh(long lastEpoch, long now) { return epoch(now) != lastEpoch; }
    /** Dry logins defer placement; an actual search or chance omission still consumes the whole interval. */
    public static boolean shouldSearch(long lastEpoch, long now, boolean surfaceWaterPresent) {
        return surfaceWaterPresent && shouldRefresh(lastEpoch, now);
    }
    /** Repairs old empty saves once without disturbing active patches or versioned chance omissions. */
    public static long restoredEpoch(long savedEpoch, boolean hasPatch, int placementVersion) {
        return placementVersion < 1 && !hasPatch ? Long.MIN_VALUE : savedEpoch;
    }
    /** Tries observed water first, then a rotated coverage grid rather than sixteen random misses. */
    public static Position candidate(int attempt, int localX, int localZ, int rotation) {
        if (attempt == 0) return new Position(Math.max(3, Math.min(12, localX)), Math.max(3, Math.min(12, localZ)));
        int index = Math.floorMod(attempt - 1 + rotation, SEARCH_ATTEMPTS);
        return new Position(3 + index % 4 * 3, 3 + index / 4 * 3);
    }
    /** Inset coordinates keep every patch and its probes inside the same loaded chunk. */
    public record Position(int x, int z) {}
    /** Catch bonuses use a small surface disc and never broaden the normal species habitat pool. */
    public static boolean contains(double dx, double dy, double dz) { return contains(dx, dy, dz, RADIUS); }
    public static boolean contains(double dx, double dy, double dz, double radius) {
        return dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= 1.5;
    }

    /** A hooked fish keeps its actual rolled bonuses even if it swims out or the patch expires afterward. */
    public static int bonusStatus(boolean hooked, boolean inside, boolean applied) {
        return hooked ? (applied ? BONUS_APPLIED : BONUS_NONE) : (inside ? BONUS_READY : BONUS_NONE);
    }

    /** Rotates an upward HUD arrow relative to Minecraft yaw (zero faces south, positive yaw turns west). */
    public static double arrowDegrees(double dx, double dz, double playerYaw) {
        double relative = Math.toDegrees(Math.atan2(-dx, dz)) - playerYaw;
        return ((relative + 180) % 360 + 360) % 360 - 180;
    }
}
