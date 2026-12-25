package reeled.spot;



/** Shared placement, snapshot, and catch rules for favorable water. */
public final class SpotRules {
    public static final long DAY_TICKS = 24_000;
    public static final double SPAWN_CHANCE = 0.075;
    public static final float MIN_RADIUS = 1.25f, MAX_RADIUS = 2.75f;
    static final float NORMAL_RADIUS = 1.8f, LARGE_RADIUS = NORMAL_RADIUS * 1.30f;
    static final double LARGE_CHANCE = 0.30;
    public static final int SEARCH_RADIUS_CHUNKS = 3, CHUNKS_PER_TICK = 2;
    public static final int SYNC_INTERVAL_TICKS = 20, VIEW_DISTANCE = 64;
    // A view can meet nine chunks on either axis, plus one distant target for the Map.
    public static final int MAX_SNAPSHOT_SPOTS = 9 * 9 + 1;
    public static final int BONUS_NONE = 0, BONUS_READY = 1, BONUS_APPLIED = 2;
    private SpotRules() {}

    /** Uses Minecraft's daylight clock, which jumps to the next day when players wake. */
    public static long day(long timeOfDay) { return Math.floorDiv(timeOfDay, DAY_TICKS); }

    /** Checks a complete 3x3 minimum and any additional blocks intersected by a larger patch. */
    static boolean coversBlock(int dx, int dz, float radius) {
        double fromX = Math.max(0, Math.abs(dx) - 0.5);
        double fromZ = Math.max(0, Math.abs(dz) - 0.5);
        return fromX * fromX + fromZ * fromZ <= (double) radius * radius;
    }

    /** Catch bonuses use a small surface disc and never broaden the normal species habitat pool. */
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
