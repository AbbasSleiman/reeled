package reeled.fishing;

import java.util.random.RandomGenerator;
import reeled.fishing.FishSpecies.Rarity;
import reeled.fishing.FishingPackets.Phase;

/** Owns the hooked fish's stamina, line tension, phase transitions, and outcome on the server. */
final class ReelFight {
    private static final int FIGHT_LIMIT_TICKS = 25 * 20;
    private static final int STEADY_TICKS = 32;
    private static final int WARNING_TICKS = 16;
    private static final int SURGE_TICKS = 16;
    private static final int LANDING_TICKS = 2 * TimingBar.SWEEP_TICKS + 8;
    private static final int REEL_INPUT_LEASE_TICKS = 3 * FishingPackets.REEL_REFRESH_TICKS;
    private static final int START_TENSION = 6;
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
    private final int recoveryStamina;
    private Phase phase = Phase.STEADY;
    private int elapsedTicks;
    private int phaseStartTick;
    private int reelInputTicks;
    private int stamina;
    private int tension = START_TENSION;
    private int targetStart;
    private boolean usedLandingRetry;
    private boolean unsteady;
    private Outcome outcome = Outcome.ONGOING;

    ReelFight(RandomGenerator random, float pullStrength, Rarity rarity) {
        this(random, pullStrength, rarity, RodType.BASIC);
    }

    ReelFight(RandomGenerator random, float pullStrength, Rarity rarity, RodType rod) {
        this.random = random;
        this.pullStrength = pullStrength;
        boolean common = rarity == Rarity.COMMON;
        startingStamina = rod.fishStamina(common ? COMMON_START_STAMINA : FishingPackets.METER_MAX);
        recoveryStamina = rod.fishStamina(common ? COMMON_RECOVERY_STAMINA : RECOVERY_STAMINA);
        stamina = startingStamina;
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
        if (++elapsedTicks >= FIGHT_LIMIT_TICKS) {
            outcome = Outcome.ESCAPED;
            return outcome;
        }

        // Landing is a separate timing challenge. Holding the button cannot resolve it.
        if (phase == Phase.LANDING) {
            if (phaseTicks() >= LANDING_TICKS) {
                missLanding();
            }
            return outcome;
        }

        tickStruggle();
        return outcome;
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
            tension = Math.min(FishingPackets.METER_MAX, tension + tensionGain);
            if (tension == FishingPackets.METER_MAX) {
                outcome = Outcome.LINE_SNAPPED;
                return;
            }
            // Holding through the warning tires the fish faster. Once it surges, holding only strains the line.
            if (!unsteady && phase != Phase.SURGE) {
                int fatigue = phase == Phase.WARNING ? WARNING_FATIGUE_PER_TICK : REEL_FATIGUE_PER_TICK;
                stamina = Math.max(0, stamina - fatigue);
            }
        } else {
            tension = Math.max(0, tension - RELEASE_TENSION_PER_TICK);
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
        // Keep landings away from the ends so the marker crosses a readable window in either direction.
        targetStart = random.nextInt(TARGET_EDGE_MARGIN,
                TimingBar.SWEEP_TICKS - TimingBar.TARGET_WIDTH - TARGET_EDGE_MARGIN + 1);
    }

    Outcome click(int landingStartTick, float shownTick) {
        if (outcome != Outcome.ONGOING || phase != Phase.LANDING || landingStartTick != phaseStartTick || unsteady) {
            return outcome;
        }
        // Rewind only within the current landing and a small window around the server clock.
        int earliest = Math.max(phaseStartTick, elapsedTicks - MAX_CLICK_AGE_TICKS);
        if (!(shownTick >= earliest && shownTick <= elapsedTicks + MAX_CLOCK_LEAD_TICKS
                && shownTick < phaseStartTick + LANDING_TICKS)) {
            return outcome;
        }

        if (TimingBar.isOnTarget(shownTick - phaseStartTick, targetStart)) {
            outcome = Outcome.CAUGHT;
        } else {
            missLanding();
        }
        return outcome;
    }

    private void missLanding() {
        if (usedLandingRetry) {
            outcome = Outcome.ESCAPED;
            return;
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

    Phase phase() {
        return phase;
    }

    /** The warning starts with a splash and repeats it halfway to the surge. */
    boolean isWarningPulse() {
        return phase == Phase.WARNING && (phaseTicks() == 0 || phaseTicks() == WARNING_TICKS / 2);
    }

    FishingPackets.View view(int bobberId) {
        // Show each fresh fight at 100% and round up so the meter reaches zero at the landing transition.
        int staminaPercent = (stamina * FishingPackets.METER_MAX + startingStamina - 1) / startingStamina;
        return new FishingPackets.View(bobberId, phase, elapsedTicks, phaseStartTick, staminaPercent, tension,
                targetStart, pullStrength, unsteady);
    }
}
