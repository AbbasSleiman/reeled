package reeled.fishing;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import reeled.fish.FishSpecies.Rarity;
import reeled.fishing.FishingPackets.Phase;
import reeled.artifact.ArtifactBalance;
import reeled.rod.RodType;

/** Owns the hooked fish's stamina, line tension, phase transitions, and outcome on the server. */
final class ReelFight {
    private static final int FIGHT_LIMIT_TICKS = 25 * 20;
    private static final int STEADY_TICKS = 32;
    private static final int WARNING_TICKS = 16;
    private static final int SURGE_TICKS = 16;
    private static final int NORMAL_LANDING_GRACE_TICKS = 8;
    private static final int ADVANCED_LANDING_GRACE_TICKS = 22;
    private static final int WONDROUS_GROUP_SIZE = 3;
    private static final int REEL_INPUT_LEASE_TICKS = 3 * FishingPackets.REEL_REFRESH_TICKS;
    private static final int START_TENSION = 6;
    private static final int COMMON_SNAP_GRACE_MS = 750;
    private static final int SNAP_GRACE_STEP_MS = 90;
    private static final int TICK_MS = 50;
    private static final int REEL_TENSION_PER_TICK = 1;
    private static final int WARNING_TENSION_PER_TICK = 2;
    private static final int SURGE_TENSION_PER_TICK = 8;
    private static final int RELEASE_TENSION_PER_TICK = 4;
    private static final int UNSTEADY_EXTRA_TENSION_PER_TICK = 4;
    private static final int REEL_FATIGUE_PER_TICK = 1;
    private static final int WARNING_FATIGUE_PER_TICK = 2;
    private static final int COMMON_START_STAMINA = 48;
    private static final int RECOVERY_STAMINA = 24;
    private static final int COMMON_RECOVERY_STAMINA = 12;
    private static final int TARGET_EDGE_MARGIN = 2;
    private static final int MAX_CLICK_AGE_TICKS = 8;
    private static final int MAX_CLOCK_LEAD_TICKS = 2;

    enum Outcome { ONGOING, CAUGHT, LINE_SNAPPED, ESCAPED }

    static int baitCost(Outcome outcome) {
        return outcome == Outcome.CAUGHT ? 1 : 0;
    }

    private final RandomGenerator random;
    private final float pullStrength;
    private final int startingStamina;
    private final int snapGraceTicks;
    private int fullTensionTicks;
    private final int recoveryStamina;
    private Phase phase = Phase.STEADY;
    private int elapsedTicks;
    private int phaseStartTick;
    private int reelInputTicks;
    private int stamina;
    private int tension = START_TENSION;
    private final boolean repeatLandings;
    private final int requiredHits;
    private final float targetWidth;
    private final Rarity rarity;
    private final int outwardTicks;
    private final int returnTicks;
    private final int groupSize;
    private int completedHits;
    private int lastHitTick = -1;
    private float lastHitFrame = -1;
    private List<Integer> targetStarts = List.of();
    private boolean usedLandingRetry;
    private boolean unsteady;
    private Outcome outcome = Outcome.ONGOING;
    private int pauseTicks, extraLimitTicks;
    private java.util.function.BooleanSupplier landingProtection = () -> false;

    ReelFight(RandomGenerator random, float pullStrength, Rarity rarity) {
        this(random, pullStrength, rarity, RodType.BASIC);
    }

    ReelFight(RandomGenerator random, float pullStrength, Rarity rarity, RodType rod) {
        this.random = random;
        this.rarity = rarity;
        snapGraceTicks = snapGraceTicks(rarity);
        this.pullStrength = pullStrength;
        boolean common = rarity == Rarity.COMMON;
        startingStamina = rod.fishStamina(common ? COMMON_START_STAMINA : FishingPackets.METER_MAX);
        recoveryStamina = rod.fishStamina(common ? COMMON_RECOVERY_STAMINA : RECOVERY_STAMINA);
        stamina = startingStamina;
        repeatLandings = switch (rarity) {
            case EPIC, LEGENDARY, MYTHIC, WONDROUS -> true;
            default -> false;
        };
        requiredHits = switch (rarity) {
            case EPIC -> 2;
            case LEGENDARY -> random.nextInt(3, 6);
            case MYTHIC -> random.nextInt(3, 7);
            case WONDROUS -> random.nextInt(5, 8);
            default -> 1;
        };
        targetWidth = switch (rarity) {
            case COMMON -> 7.5f;
            case UNCOMMON -> 7.0f;
            case RARE -> 6.0f;
            case EPIC -> 5.5f;
            case LEGENDARY -> 5.0f;
            case MYTHIC -> 4.5f;
            case WONDROUS -> 4.0f;
        };
        outwardTicks = switch (rarity) {
            case EPIC, LEGENDARY -> 25;
            case MYTHIC -> 23;
            case WONDROUS -> 24;
            default -> TimingBar.SWEEP_TICKS;
        };
        returnTicks = repeatLandings ? 40 : TimingBar.SWEEP_TICKS;
        groupSize = switch (rarity) {
            case EPIC, LEGENDARY, MYTHIC -> 2;
            case WONDROUS -> WONDROUS_GROUP_SIZE;
            default -> 1;
        };
    }

    /** Reports whether held reel input is still valid for the current phase. */
    boolean isReeling() {
        return reelInputTicks > 0 && phase.isStruggle();
    }

    /** Treat held input as a short lease so losing focus or missing refreshes lets the line relax. */
    void setReeling(boolean held) {
        if (outcome == Outcome.ONGOING && phase.isStruggle()) {
            reelInputTicks = held ? REEL_INPUT_LEASE_TICKS : 0;
        }
    }

    boolean updateGrip(boolean unsteady) {
        boolean changed = this.unsteady != unsteady;
        this.unsteady = unsteady;
        return changed;
    }

    Outcome tick() {
        if (outcome != Outcome.ONGOING) {
            return outcome;
        }
        if (pauseTicks > 0 && phase.isStruggle()) { pauseTicks--; return outcome; }
        if (++elapsedTicks >= FIGHT_LIMIT_TICKS + extraLimitTicks && !repeatLandings) {
            outcome = Outcome.ESCAPED;
            return outcome;
        }

        // Landing is a separate timing challenge. Holding the button cannot resolve it.
        if (phase == Phase.LANDING) {
            if (elapsedTicks >= landingDeadline()) {
                missLanding();
            }
            return outcome;
        }

        tickStruggle();
        return outcome;
    }

    static int snapGraceTicks(Rarity rarity) {
        int graceMs = COMMON_SNAP_GRACE_MS - rarity.ordinal() * SNAP_GRACE_STEP_MS;
        return (graceMs + TICK_MS - 1) / TICK_MS;
    }

    boolean isAtFullTension() {
        return tension == FishingPackets.METER_MAX;
    }

    private void tickStruggle() {
        if (reelInputTicks > 0) {
            reelInputTicks--;
            int tensionGain = switch (phase) {
                case STEADY -> REEL_TENSION_PER_TICK;
                case WARNING -> WARNING_TENSION_PER_TICK;
                case SURGE -> SURGE_TENSION_PER_TICK;
                default -> throw new IllegalStateException("Expected a struggle phase");
            };
            // Moving while reeling strains the line without putting useful pressure on the fish.
            if (unsteady) {
                tensionGain += UNSTEADY_EXTRA_TENSION_PER_TICK;
            }
            boolean alreadyFull = isAtFullTension();
            tension = Math.min(FishingPackets.METER_MAX, tension + tensionGain);
            // Count time after the meter fills, and give the player time to release before snapping.
            if (alreadyFull && ++fullTensionTicks >= snapGraceTicks) {
                outcome = Outcome.LINE_SNAPPED;
                return;
            }
            // Holding through the warning tires the fish faster. Once it surges, holding only strains the line.
            if (!unsteady && !isAtFullTension() && phase != Phase.SURGE) {
                int fatigue = phase == Phase.WARNING ? WARNING_FATIGUE_PER_TICK : REEL_FATIGUE_PER_TICK;
                stamina = Math.max(0, stamina - fatigue);
            }
        } else {
            tension = Math.max(0, tension - RELEASE_TENSION_PER_TICK);
            fullTensionTicks = 0;
        }

        if (stamina == 0) {
            beginLanding();
        } else if (phase == Phase.STEADY && phaseTicks() >= STEADY_TICKS) {
            startPhase(Phase.WARNING);
        } else if (phase == Phase.WARNING && phaseTicks() >= WARNING_TICKS) {
            startPhase(Phase.SURGE);
        } else if (phase == Phase.SURGE && phaseTicks() >= SURGE_TICKS) {
            startPhase(Phase.STEADY);
        }
    }

    private void beginLanding() {
        startPhase(Phase.LANDING);
        reelInputTicks = 0;
        completedHits = 0;
        lastHitTick = -1;
        lastHitFrame = -1;
        List<Integer> starts = new ArrayList<>(groupSize);
        for (int i = 0; i < Math.min(groupSize, requiredHits); i++) {
            starts.add(rollTarget(starts, -1));
        }
        targetStarts = List.copyOf(starts);
    }

    private int landingTicks() {
        return outwardTicks + returnTicks + (repeatLandings ? ADVANCED_LANDING_GRACE_TICKS : NORMAL_LANDING_GRACE_TICKS);
    }

    private int landingDeadline() {
        return Math.max(phaseStartTick, lastHitTick) + landingTicks();
    }

    private int rollTarget(List<Integer> visible, int replaced) {
        int lastStart = (int) (TimingBar.SWEEP_TICKS - targetWidth - TARGET_EDGE_MARGIN);
        List<Integer> eligible = new ArrayList<>();
        List<Integer> clearOfOldSquare = new ArrayList<>();
        // Keep a gap between live squares and prefer a spot away from the one that just flashed.
        for (int start = TARGET_EDGE_MARGIN; start <= lastStart; start++) {
            int candidate = start;
            if (candidate == replaced || visible.stream().anyMatch(other -> Math.abs(other - candidate) < targetWidth + 1)) {
                continue;
            }
            eligible.add(candidate);
            if (replaced < 0 || Math.abs(replaced - candidate) >= targetWidth + 1) {
                clearOfOldSquare.add(candidate);
            }
        }
        List<Integer> choices = clearOfOldSquare.isEmpty() ? eligible : clearOfOldSquare;
        return choices.get(random.nextInt(choices.size()));
    }

    private TimingBar.Round landingRound() {
        return new TimingBar.Round(targetWidth, outwardTicks, returnTicks, completedHits, requiredHits,
                targetStarts, rarity);
    }

    Outcome click(int landingStartTick, float shownTick) {
        if (outcome != Outcome.ONGOING || phase != Phase.LANDING || landingStartTick != phaseStartTick || unsteady || lastHitTick == elapsedTicks) {
            return outcome;
        }
        // Rewind only within the current landing and a small window around the server clock.
        int earliest = Math.max(phaseStartTick, elapsedTicks - MAX_CLICK_AGE_TICKS);
        if (!(shownTick >= earliest && shownTick <= elapsedTicks + MAX_CLOCK_LEAD_TICKS
                && shownTick < landingDeadline() && shownTick > lastHitFrame)) {
            return outcome;
        }

        int hit = landingRound().hitIndex(shownTick - phaseStartTick);
        if (hit >= 0) {
            lastHitTick = elapsedTicks;
            lastHitFrame = shownTick;
            if (++completedHits == requiredHits) {
                outcome = Outcome.CAUGHT;
            } else {
                // Remove the hit zone and grant time for the next hit while keeping the sweep clock continuous.
                List<Integer> remaining = new ArrayList<>(targetStarts);
                int replaced = remaining.remove(hit);
                if (remaining.size() < requiredHits - completedHits) {
                    remaining.add(rollTarget(remaining, replaced));
                }
                targetStarts = List.copyOf(remaining);
            }
        } else {
            missLanding();
        }
        return outcome;
    }

    private void missLanding() {
        if (usedLandingRetry && !repeatLandings) {
            if (!landingProtection.getAsBoolean()) { outcome = Outcome.ESCAPED; return; }
            extraLimitTicks += reeled.artifact.ArtifactBalance.SECOND_CHANCE_EXTRA_TICKS;
        }
        usedLandingRetry = true;
        stamina = recoveryStamina;
        startPhase(Phase.SURGE);
    }

    private void startPhase(Phase next) {
        phase = next;
        phaseStartTick = elapsedTicks;
    }

    private int phaseTicks() {
        return elapsedTicks - phaseStartTick;
    }

    int completedHits() {
        return completedHits;
    }

    Phase phase() {
        return phase;
    }

    /** The warning starts with a splash and repeats it halfway to the surge. */
    boolean isWarningPulse() {
        return !isPaused() && phase == Phase.WARNING && (phaseTicks() == 0 || phaseTicks() == WARNING_TICKS / 2);
    }

    FishingPackets.View view(int bobberId) {
        // Show each fresh fight at 100% and round up so the meter reaches zero at the landing transition.
        int staminaPercent = (stamina * FishingPackets.METER_MAX + startingStamina - 1) / startingStamina;
        return new FishingPackets.View(bobberId, phase, elapsedTicks, phaseStartTick, staminaPercent, tension,
                phase == Phase.LANDING ? landingRound() : TimingBar.Round.EMPTY, isPaused() ? 0 : pullStrength, unsteady);
    }

    /** Installs a server-owned, cooldown-backed escape prevention callback. */
    void protectLanding(java.util.function.BooleanSupplier protection) { landingProtection = protection; }
    /** Freezes struggle clocks and mechanics only, leaving landing input and results authoritative. */
    void pause(int ticks) { if (phase.isStruggle()) pauseTicks = Math.max(pauseTicks, ticks); }
    /** Exposes the pause to bobber movement and synchronized player-pull feedback. */
    boolean isPaused() { return pauseTicks > 0; }
    /** Only the server's Hourglass effect can invoke this automatic catch path. */
    Outcome autoLand() { if (outcome == Outcome.ONGOING) outcome = Outcome.CAUGHT; return outcome; }
}
