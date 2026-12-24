package reeled.artifact;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Pure per-player streak and cooldown state, shared across rods and saved by ArtifactProgress. */
public final class ArtifactLedger {
    private final EnumMap<Artifact, Long> ready = new EnumMap<>(Artifact.class);
    private int streak;
    private static final int COOLDOWN_VERSION = 1, LEGACY_HOURGLASS_TICKS = 5 * 60 * 20;
    /** Starts a player with no streak or active cooldowns. */
    public ArtifactLedger() {}
    /** Ignores unknown future fields and bounds persisted streaks to the configured cap. */
    public ArtifactLedger(Map<String, Long> saved) {
        streak = (int) Math.max(0, Math.min(streakCap(), saved.getOrDefault("streak", 0L)));
        for (Artifact artifact : Artifact.values()) {
            long value = saved.getOrDefault(artifact.id(), 0L);
            // Old saves stored only the deadline. Recover the original start to apply the shorter duration once.
            if (artifact == Artifact.STILLWATER_HOURGLASS && saved.getOrDefault("cooldown_version", 0L) < COOLDOWN_VERSION)
                value = Math.max(0, value - (LEGACY_HOURGLASS_TICKS - ArtifactBalance.HOURGLASS_COOLDOWN));
            if (value > 0) ready.put(artifact, value);
        }
    }
    /** Calculates the useful dry-streak length from the two tuning values. */
    private static int streakCap() { return (ArtifactBalance.KNOT_CAP_PERCENT + ArtifactBalance.KNOT_STEP_PERCENT - 1) / ArtifactBalance.KNOT_STEP_PERCENT; }
    /** Returns the number of successful catches since the last Rare-or-higher catch, capped for Fortune Knot. */
    public int streak() { return streak; }
    /** Only completed catches change the streak, independent of which rod is held. */
    public void caught(boolean rare) { streak = rare ? 0 : Math.min(streakCap(), streak + 1); }
    /** Consumes availability once; subsequent callers in the same tick cannot retrigger an effect. */
    public boolean use(Artifact artifact, long now, int cooldown) {
        if (now < ready.getOrDefault(artifact, 0L)) return false;
        ready.put(artifact, now + Math.max(1, cooldown));
        return true;
    }
    /** Read-only remaining ticks; clients receive this duration instead of the server's absolute clock. */
    public long remaining(Artifact artifact, long now) { return Math.max(0, ready.getOrDefault(artifact, 0L) - now); }
    /** Returns a detached representation for persistence and save/reload tests. */
    public Map<String, Long> snapshot() {
        Map<String, Long> result = new HashMap<>(); result.put("streak", (long) streak);
        result.put("cooldown_version", (long) COOLDOWN_VERSION);
        ready.forEach((artifact, time) -> result.put(artifact.id(), time));
        return Map.copyOf(result);
    }
}
