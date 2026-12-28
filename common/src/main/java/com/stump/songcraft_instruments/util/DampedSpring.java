package com.stump.songcraft_instruments.util;

/**
 * <p>A value that springs towards a target and wobbles around it as it settles, like a weight on a spring.</p>
 * Hits are applied by {@link #kick kicking} its position or {@link #push pushing} its velocity;
 * several hits in a row add up the way they would on a real spring.
 * <p>Moved along with {@link #advance}, which takes small enough steps to stay stable at any frame rate.</p>
 */
public final class DampedSpring {
    /** The longest step to move the spring along by at once, in seconds */
    public static final double MAX_STEP = 1 / 600d;
    /** Gaps longer than this, in seconds, settle the spring outright rather than stepping through them */
    private static final double SETTLE_GAP = 1;

    /** How fast the spring swings, in radians a second */
    private final double omega;
    /** How quickly its swinging dies down: 0 never, 1 just without wobbling past the target */
    private final double damping;

    public double position, velocity, target;

    /**
     * @param frequency How many times a second the spring swings back and forth
     * @param damping How quickly its swinging dies down: 0 never, 1 just without wobbling past the target
     */
    public DampedSpring(final double frequency, final double damping) {
        this.omega = frequency * Math.PI * 2;
        this.damping = damping;
    }

    /**
     * @return How fast the spring swings, in radians a second
     */
    public double omega() {
        return omega;
    }


    /**
     * Moves the spring along by a single step, which should be no longer than {@link #MAX_STEP}
     */
    public void step(final double time) {
        final double accel = -omega * omega * (position - target) - 2 * damping * omega * velocity;
        velocity += accel * time;
        position += velocity * time;
    }

    /**
     * Moves the spring along by the given time, in seconds
     */
    public void advance(double time) {
        if (time > SETTLE_GAP) {
            settle();
            return;
        }

        while (time > 0) {
            final double step = Math.min(time, MAX_STEP);
            step(step);
            time -= step;
        }
    }

    /**
     * Knocks the spring's position by the given amount at once, keeping it within the given distance of 0
     */
    public void kick(final double amount, final double limit) {
        position = Math.max(-limit, Math.min(limit, position + amount));
    }

    /**
     * Adds the given speed to the spring at once
     */
    public void push(final double speed) {
        velocity += speed;
    }

    /**
     * <p>Sets the spring moving smoothly, so that from rest it would swing out as far as the given amount
     * before springing back, rather than jumping there at once.</p>
     * Hits in quick succession build up, until the spring's speed would swing it out as far as the given limit.
     */
    public void impulse(final double peak, final double limit) {
        final double speedPerPeak = omega / peakRatio();
        velocity = Math.max(-limit * speedPerPeak, Math.min(limit * speedPerPeak, velocity + peak * speedPerPeak));
    }

    /**
     * @return How far the spring swings out from rest for every unit of speed it is set off with, times its omega
     */
    private double peakRatio() {
        if (damping >= 1)
            return Math.exp(-1);

        final double undamped = Math.sqrt(1 - damping * damping);
        return Math.exp(-damping / undamped * Math.atan2(undamped, damping));
    }

    /**
     * Brings the spring to rest at its target
     */
    public void settle() {
        position = target;
        velocity = 0;
    }
}
