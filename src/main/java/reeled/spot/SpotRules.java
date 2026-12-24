package reeled.spot;

/** Pure bounded-refresh policy; there is no chunk-owned ticking or background world scan. */
public final class SpotRules {
    public static final long INTERVAL_TICKS = 24000, LIFETIME_TICKS = 12000;
    public static final double SPAWN_CHANCE = 0.70, RADIUS = 2.75;
    public static final int SEARCH_ATTEMPTS = 16, SYNC_INTERVAL_TICKS = 20, VIEW_DISTANCE = 64;
    public static final int BONUS_NONE = 0, BONUS_READY = 1, BONUS_APPLIED = 2;
    private SpotRules() {}
    /** Uses monotonic world age so changing time of day cannot repeatedly reroll spots. */
    public static long epoch(long time) { return Math.floorDiv(time, INTERVAL_TICKS); }
    /** A late refresh never extends its spot into the next refresh interval. */
    public static long expiry(long time) { return Math.min(time + LIFETIME_TICKS, (epoch(time) + 1) * INTERVAL_TICKS); }
    /** Epoch is consumed even when the chance roll or all sixteen candidate positions fail. */
    public static boolean shouldRefresh(long lastEpoch, long now) { return epoch(now) != lastEpoch; }
    /** Catch bonuses use a small surface disc and never broaden the normal species habitat pool. */
    public static boolean contains(double dx, double dy, double dz) { return dx * dx + dz * dz <= RADIUS * RADIUS && Math.abs(dy) <= 1.5; }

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
