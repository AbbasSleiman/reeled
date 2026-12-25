package reeled.fishing;



/** Integrates the fish's horizontal pull with water drag and a fixed tether around the cast point. */
final class FishSwim {
    private static final double IDLE_RADIUS = 0.40;
    private static final double STEERING = 0.035;
    private static final double DRAG = 0.72;
    private static final double NORMAL_SPEED = 0.060; // Blocks per tick.
    private static final double SURGE_SPEED = 0.098;
    private static final double IDLE_SPEED = 0.026;
    private static final double REEL_SPEED = 0.050;
    private static final int LARGE_FISH_CM = 150;
    private static final float STRONG_FISH_PULL = 0.45f;

    private double heading;
    private double radius = IDLE_RADIUS;
    private double velocityX;
    private double velocityZ;

    FishSwim(int seed) {
        heading = seed * 2.399963;
    }

    void hook(int lengthCm, float strength) {
        radius = lengthCm >= LARGE_FISH_CM && strength >= STRONG_FISH_PULL
                ? 3.0 : 1.0 + Math.min(1.0, strength * 2.0);
    }

    boolean contains(double x, double z) {
        return x * x + z * z <= radius * radius;
    }

    Step step(double x, double z, boolean surge, boolean reeling) {
        heading += surge ? 0.085 : 0.045;
        double reach = radius * (surge ? 0.94 : reeling ? 0.49 : 0.76);
        double targetX = Math.cos(heading) * reach;
        double targetZ = Math.sin(heading) * reach;
        velocityX = velocityX * DRAG + (targetX - x) * STEERING;
        velocityZ = velocityZ * DRAG + (targetZ - z) * STEERING;

        double speed = Math.hypot(velocityX, velocityZ);
        double limit = surge ? SURGE_SPEED : reeling ? REEL_SPEED : radius == IDLE_RADIUS ? IDLE_SPEED : NORMAL_SPEED;
        if (speed > limit) {
            velocityX *= limit / speed;
            velocityZ *= limit / speed;
        }

        // Project the next step inside the tether before Minecraft applies water and block collisions.
        double nextX = x + velocityX;
        double nextZ = z + velocityZ;
        double distance = Math.hypot(nextX, nextZ);
        if (distance > radius) {
            keepVelocity(nextX * radius / distance - x, nextZ * radius / distance - z);
        }
        return new Step(velocityX, velocityZ);
    }

    void keepVelocity(double x, double z) {
        velocityX = x;
        velocityZ = z;
    }

    record Step(double x, double z) {}
}
