package com.stump.songcraft_instruments.block.blockentity.drumset;

import com.stump.songcraft_instruments.util.DampedSpring;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>How every part of a drumset is moving, as driven by the notes played on it.</p>
 * <ul>
 *     <li>Drums pulse when hit: their shells swell and squash, ringing out over a few wobbles.
 *     The mounted toms also rock on their arm, and jiggle along when the bass drum is kicked.</li>
 *     <li>The bass drum's pedal is stepped on, swinging its beater into the drum, which thumps as the beater lands.</li>
 *     <li>Cymbals tilt down at the edge facing the drummer and wobble around as they ring out.
 *     Crashes alternate between the two crash cymbals.</li>
 *     <li>The hi-hat's top cymbal follows its pedal stroke for stroke: closed notes slam the pedal down so the cymbals
 *     clank shut right as the note sounds, open notes let it up so the top cymbal lifts a little and rings loose,
 *     and foot notes stomp it shut. Shutting chokes the top cymbal's ringing. A steady pattern keeps the pedal where it
 *     is between notes, and it eases back to rest once the hi-hat is left alone for a moment.</li>
 * </ul>
 * Strokes are harder the louder the note, so MIDI velocity shows in how far everything moves.
 * <p>Purely client-side state; it is never saved or synced. Positions are unitless here:
 * the renderer turns them into angles and distances.</p>
 */
public class DrumsetMotion {
    // The drumset's notes, in the order of every drumset sound type
    public static final int BASS = 0, SNARE = 1, CROSS_STICK = 2, GHOST = 3, HIGH_TOM = 4, LOW_TOM = 5,
        BASS_2 = 6, SNARE_2 = 7, GHOST_2 = 8, MID_TOM = 9,
        CRASH = 10, RIDE = 11, HI_HAT_CLOSED = 12, HI_HAT_OPEN = 13, HI_HAT_FOOT = 14;

    /** The drums that pulse, in the order of {@link #drumPulse} */
    public static final int KICK_DRUM = 0, SNARE_DRUM = 1, TOM_1 = 2, TOM_2 = 3, FLOOR_TOM = 4, DRUM_COUNT = 5;
    /** The cymbals that wobble, in the order of {@link #cymbal} */
    public static final int CRASH_1 = 0, CRASH_2 = 1, RIDE_CYMBAL = 2,
        /** The top hi-hat cymbal on its own, wobbling loose while open */
        HI_HAT_TOP = 3,
        /** Both hi-hat cymbals together, ticking while clamped shut */
        HI_HAT_PAIR = 4,
        CYMBAL_COUNT = 5;

    // Timings are in seconds

    /** How hard the quietest notes hit, compared to the loudest */
    private static final float SOFTEST_STROKE = 0.45f;
    /** How hard ghost notes and cross-sticks hit the snare, compared to full strokes */
    private static final float GHOST_STROKE = 0.3f, CROSS_STICK_STROKE = 0.35f;
    /** The furthest drums and cymbals can be knocked, so that fast rolls build up without flying apart */
    private static final double MAX_PULSE = 1.4, MAX_TILT = 1.6;

    /** How fast each drum's shell rings, and how quickly it dies down, in the order of the drums */
    private static final double[] DRUM_RATE = {8.5, 11, 10, 10, 8}, DRUM_DAMPING = {0.38, 0.3, 0.3, 0.3, 0.33};
    /** How fast the mounted toms rock on their arm */
    private static final double TOM_ROCK_RATE = 4.5, TOM_ROCK_DAMPING = 0.16;
    /** How much the mounted toms jiggle when the bass drum they sit on is kicked */
    private static final double TOM_SYMPATHY = 0.18;

    /** How fast each cymbal wobbles, and how quickly it dies down, in the order of the cymbals */
    private static final double[] CYMBAL_RATE = {3.9, 4.1, 3.1, 6, 12}, CYMBAL_DAMPING = {0.057, 0.058, 0.084, 0.117, 0.29};
    /** How hard each cymbal is struck by a full stroke */
    private static final float RIDE_STROKE = 0.85f, HI_HAT_CLOSED_STROKE = 0.7f, HI_HAT_OPEN_STROKE = 1f;
    /**
     * How much of a strike sends the cymbal wobbling sideways too, so that it swirls around as it settles
     * rather than just rocking back and forth
     */
    private static final double SWIRL = 0.45;

    /** How long the beater takes to swing into the drum from rest, how long it stays buried, and how long it takes back */
    private static final double BEATER_STRIKE_TIME = 0.035, BEATER_HOLD_TIME = 0.03, BEATER_RETURN_TIME = 0.16;
    /** How far past rest the beater swings back as it returns, and how long it takes to settle from there */
    private static final double BEATER_OVERSHOOT = 0.08, BEATER_SETTLE_TIME = 0.12;

    /**
     * How long the foot takes to move the hi-hat pedal all the way from open to shut, from shut to open,
     * and back to rest once it lets go. Shorter moves take less.
     * Shutting is quickest, so the cymbals meet right as the note sounds.
     */
    private static final double HI_HAT_SHUT_TIME = 0.05, HI_HAT_OPEN_TIME = 0.09, HI_HAT_REST_TIME = 0.2;
    /**
     * How long the hi-hat stays shut after a closed note, open after an open note, and shut after a foot note.
     * Long enough for a steady pattern of closed notes to keep it shut between them, rather than pumping the pedal.
     */
    private static final double HI_HAT_CLOSED_HOLD = 1.2, HI_HAT_OPEN_HOLD = 1, HI_HAT_FOOT_HOLD = 0.2;
    /**
     * How long the pedal takes to come back up to rest after a foot note. The foot lifts straight off after a chick,
     * so quick foot notes each show the hi-hat opening back up between them.
     */
    private static final double HI_HAT_FOOT_RELEASE_TIME = 0.1;
    /** How hard the cymbals clank together as they shut, and how high the top one bounces off the bottom one */
    private static final double HI_HAT_CLANK = 0.6, HI_HAT_BOUNCE = 0.7;
    private static final double HI_HAT_BOUNCE_RATE = 16, HI_HAT_BOUNCE_DAMPING = 0.4;
    /** How far a foot note stomps an already shut pedal down further */
    private static final double HI_HAT_STOMP = 0.35;
    private static final double HI_HAT_STOMP_RATE = 9, HI_HAT_STOMP_DAMPING = 0.6;
    /** How quickly the top cymbal's ringing is choked off once the hi-hat is shut */
    private static final double HI_HAT_CHOKE_TIME = 0.03;

    private final DampedSpring[] drums = new DampedSpring[DRUM_COUNT];
    private final DampedSpring[] tomRock = {
        new DampedSpring(TOM_ROCK_RATE, TOM_ROCK_DAMPING), new DampedSpring(TOM_ROCK_RATE, TOM_ROCK_DAMPING)
    };
    /** How far each cymbal is tilted towards the drummer, and sideways */
    private final DampedSpring[] cymbalTilt = new DampedSpring[CYMBAL_COUNT], cymbalSwirl = new DampedSpring[CYMBAL_COUNT];
    /** Which way the next strike of each cymbal swirls, 1 or -1 */
    private final int[] swirlDirection = new int[CYMBAL_COUNT];
    /** Whether the next crash goes to the second crash cymbal */
    private boolean crashOnSecond;
    /** The crash cymbal struck by the last crash */
    private int lastCrash = CRASH_1;

    /** When the beater was last stepped on, and where it was swung from */
    private double beaterStruckAt = Double.NEGATIVE_INFINITY, beaterFrom;

    /**
     * The stroke the foot is moving the hi-hat pedal along: where from and to, when it started and how long it takes.
     * The pedal is 0 at rest, 1 pressed shut and -1 let up open, and the top cymbal follows it directly.
     */
    private double hiHatFrom, hiHatTo, hiHatMovedAt = Double.NEGATIVE_INFINITY, hiHatMoveTime = 1;
    /** Until when the foot holds the pedal where it moved it, before letting it back to rest */
    private double hiHatHoldUntil = Double.NEGATIVE_INFINITY;
    /** How long the pedal takes to come back to rest once the foot lets go of the current stroke */
    private double hiHatReleaseTime = HI_HAT_REST_TIME;
    /** How hard the cymbals clank as the current stroke shuts them */
    private double hiHatClank;
    /** Whether the hi-hat was shut as of the last step, to clank as it first shuts */
    private boolean hiHatShut;
    /** How far the top cymbal is bouncing up off the bottom one, and how far the pedal is stomped past shut */
    private final DampedSpring hiHatBounce = new DampedSpring(HI_HAT_BOUNCE_RATE, HI_HAT_BOUNCE_DAMPING),
        hiHatStomp = new DampedSpring(HI_HAT_STOMP_RATE, HI_HAT_STOMP_DAMPING);

    /** Thumps still to come, once the beater reaches the drum */
    private final List<Thump> thumps = new ArrayList<>();
    private record Thump(double at, double strength) {}

    /**
     * Gaps longer than this between updates, as when the drumset was out of sight,
     * have everything settle at once rather than being stepped through
     */
    private static final double SETTLE_GAP = 2;

    /** How far the motion has been moved along to */
    private double time = now();

    public DrumsetMotion() {
        for (int i = 0; i < DRUM_COUNT; i++)
            drums[i] = new DampedSpring(DRUM_RATE[i], DRUM_DAMPING[i]);
        for (int i = 0; i < CYMBAL_COUNT; i++) {
            cymbalTilt[i] = new DampedSpring(CYMBAL_RATE[i], CYMBAL_DAMPING[i]);
            cymbalSwirl[i] = new DampedSpring(CYMBAL_RATE[i], CYMBAL_DAMPING[i]);
            swirlDirection[i] = (i % 2 == 0) ? 1 : -1;
        }
    }


    /**
     * Plays the given note on the drumset
     * @param note The note's index, as laid out on the drumset's screen
     * @param volume The note's volume, from 0 to 1
     */
    public void hit(final int note, final float volume) {
        final double now = now();
        update(now);

        final float stroke = SOFTEST_STROKE + (1 - SOFTEST_STROKE) * Math.max(0, Math.min(1, volume));

        switch (note) {
            case BASS, BASS_2 -> stepOnBeater(now, stroke);

            case SNARE, SNARE_2 -> pulse(SNARE_DRUM, stroke);
            case GHOST, GHOST_2 -> pulse(SNARE_DRUM, stroke * GHOST_STROKE);
            case CROSS_STICK -> pulse(SNARE_DRUM, stroke * CROSS_STICK_STROKE);

            case HIGH_TOM -> hitTom(0, TOM_1, stroke);
            case MID_TOM -> hitTom(1, TOM_2, stroke);
            case LOW_TOM -> pulse(FLOOR_TOM, stroke);

            case CRASH -> {
                lastCrash = crashOnSecond ? CRASH_2 : CRASH_1;
                strike(lastCrash, stroke);
                crashOnSecond = !crashOnSecond;
            }
            case RIDE -> strike(RIDE_CYMBAL, stroke * RIDE_STROKE);

            case HI_HAT_CLOSED -> {
                moveHiHat(now, 1, HI_HAT_CLOSED_HOLD, HI_HAT_REST_TIME, stroke);
                strike(HI_HAT_PAIR, stroke * HI_HAT_CLOSED_STROKE);
            }
            case HI_HAT_OPEN -> {
                moveHiHat(now, -1, HI_HAT_OPEN_HOLD, HI_HAT_REST_TIME, 0);
                strike(HI_HAT_TOP, stroke * HI_HAT_OPEN_STROKE);
            }
            case HI_HAT_FOOT -> {
                // Already shut, the foot just stomps it down harder
                if (hiHatShut)
                    clankHiHat(stroke);
                moveHiHat(now, 1, HI_HAT_FOOT_HOLD, HI_HAT_FOOT_RELEASE_TIME, stroke);
                hiHatStomp.push(stroke * HI_HAT_STOMP * hiHatStomp.omega());
            }

            default -> {}
        }
    }

    private void pulse(final int drum, final double strength) {
        drums[drum].kick(strength, MAX_PULSE);
    }

    private void hitTom(final int tom, final int drum, final double strength) {
        pulse(drum, strength);
        tomRock[tom].kick(strength, MAX_PULSE);
    }

    private void strike(final int cymbal, final double strength) {
        cymbalTilt[cymbal].kick(strength, MAX_TILT);
        cymbalSwirl[cymbal].push(swirlDirection[cymbal] * strength * SWIRL * cymbalSwirl[cymbal].omega());
        swirlDirection[cymbal] = -swirlDirection[cymbal];
    }

    private void stepOnBeater(final double now, final double strength) {
        // Swing from wherever the beater is, landing sooner if it's already on its way
        beaterFrom = Math.max(0, beater(now));
        beaterStruckAt = now;
        thumps.add(new Thump(now + BEATER_STRIKE_TIME * (1 - beaterFrom), strength));
    }

    /**
     * Moves the hi-hat pedal from wherever it is to the given press, and holds it there for the given time
     * @param releaseTime How long the pedal then takes to come back to rest from all the way down or up
     * @param clank How hard the cymbals clank should this shut them
     */
    private void moveHiHat(final double now, final double press, final double hold, final double releaseTime,
                           final double clank) {
        hiHatHoldUntil = now + hold;
        hiHatReleaseTime = releaseTime;
        hiHatClank = clank;

        final double from = hiHatPedal(now);
        if (from == press && hiHatTo == press)
            return;

        hiHatFrom = from;
        hiHatTo = press;
        hiHatMovedAt = now;
        hiHatMoveTime = Math.abs(press - from) / 2 * ((press > from) ? HI_HAT_SHUT_TIME : HI_HAT_OPEN_TIME);
    }

    /**
     * @return Where the foot has the hi-hat pedal at the given time: 0 at rest, 1 pressed shut and -1 let up open
     */
    private double hiHatPedal(final double now) {
        final double t = Math.min(1, Math.max(0, (now - hiHatMovedAt) / Math.max(hiHatMoveTime, 1e-4)));

        final double eased;
        if (hiHatTo == 0)
            // Eases back to rest
            eased = (1 - Math.cos(Math.PI * t)) / 2;
        else if (hiHatTo > hiHatFrom)
            // Speeds up as it slams shut
            eased = t * t;
        else
            // Snaps open and slows as it lifts
            eased = 1 - (1 - t) * (1 - t);

        return hiHatFrom + (hiHatTo - hiHatFrom) * eased;
    }

    private void clankHiHat(final double strength) {
        strike(HI_HAT_PAIR, strength * HI_HAT_CLANK);
        hiHatBounce.push(strength * HI_HAT_BOUNCE * hiHatBounce.omega());
    }


    /**
     * Moves every part along to the given time
     */
    public void update(final double now) {
        // Long out of sight; everything has long since come to rest
        if (now - time > SETTLE_GAP) {
            settle();
            time = now;
            return;
        }

        while (time < now) {
            final double step = Math.min(DampedSpring.MAX_STEP, now - time);
            time += step;
            step(step);
        }
    }

    private void settle() {
        thumps.clear();

        for (final DampedSpring drum : drums)
            drum.settle();
        for (final DampedSpring rock : tomRock)
            rock.settle();
        for (int i = 0; i < CYMBAL_COUNT; i++) {
            cymbalTilt[i].settle();
            cymbalSwirl[i].settle();
        }

        hiHatFrom = hiHatTo = 0;
        hiHatHoldUntil = Double.NEGATIVE_INFINITY;
        hiHatShut = false;
        hiHatBounce.settle();
        hiHatStomp.settle();
    }

    private void step(final double step) {
        // Thump the bass drum as the beater lands on it
        for (int i = thumps.size() - 1; i >= 0; i--) {
            final Thump thump = thumps.get(i);
            if (thump.at > time)
                continue;

            thumps.remove(i);
            pulse(KICK_DRUM, thump.strength);
            for (final DampedSpring rock : tomRock)
                rock.kick(thump.strength * TOM_SYMPATHY, MAX_PULSE);
        }

        for (final DampedSpring drum : drums)
            drum.step(step);
        for (final DampedSpring rock : tomRock)
            rock.step(step);
        for (int i = 0; i < CYMBAL_COUNT; i++) {
            cymbalTilt[i].step(step);
            cymbalSwirl[i].step(step);
        }

        // Once the foot lets go, the pedal springs back to rest
        if (time >= hiHatHoldUntil && hiHatTo != 0) {
            hiHatFrom = hiHatPedal(time);
            hiHatTo = 0;
            hiHatMovedAt = time;
            hiHatMoveTime = Math.abs(hiHatFrom) * hiHatReleaseTime;
        }

        // The cymbals clank as they meet, and the top one can't ring on while clamped to the bottom one
        final boolean shut = hiHatPedal(time) >= 0.999;
        if (shut && !hiHatShut)
            clankHiHat(hiHatClank);
        hiHatShut = shut;

        if (shut) {
            final double choke = Math.exp(-step / HI_HAT_CHOKE_TIME);
            for (final DampedSpring spring : new DampedSpring[] {cymbalTilt[HI_HAT_TOP], cymbalSwirl[HI_HAT_TOP]}) {
                spring.position *= choke;
                spring.velocity *= choke;
            }
        }

        hiHatBounce.step(step);
        hiHatStomp.step(step);
    }


    /**
     * @return The crash cymbal struck by the last crash note
     */
    public int lastCrash() {
        return lastCrash;
    }

    /**
     * @return How far the given drum's shell has swelled out: 0 at rest, 1 for a full stroke and negative as it
     * squashes back in
     */
    public float drumPulse(final int drum) {
        return (float) drums[drum].position;
    }

    /**
     * @param tom 0 for the first mounted tom, 1 for the second
     * @return How far the given mounted tom has rocked down on its arm: 0 at rest, 1 for a full stroke
     */
    public float tomRock(final int tom) {
        return (float) tomRock[tom].position;
    }

    /**
     * @return How far the given cymbal's edge facing the drummer has tilted down: 0 at rest, 1 for a full stroke
     */
    public float cymbalTilt(final int cymbal) {
        return (float) cymbalTilt[cymbal].position;
    }

    /**
     * @return How far the given cymbal has tilted sideways, as it swirls around
     */
    public float cymbalSwirl(final int cymbal) {
        return (float) cymbalSwirl[cymbal].position;
    }

    /**
     * @return How far the bass drum's beater has swung: 0 at rest and 1 against the drum.
     * Briefly goes below 0 as it swings back past rest.
     */
    public float beater() {
        return (float) beater(time);
    }

    private double beater(final double now) {
        double since = now - beaterStruckAt;

        final double strikeTime = BEATER_STRIKE_TIME * (1 - beaterFrom);
        if (since < strikeTime) {
            final double t = since / strikeTime;
            // Speeds up into the drum
            return beaterFrom + (1 - beaterFrom) * t * t;
        }
        since -= strikeTime;

        if (since < BEATER_HOLD_TIME)
            return 1;
        since -= BEATER_HOLD_TIME;

        if (since < BEATER_RETURN_TIME) {
            final double t = 1 - since / BEATER_RETURN_TIME;
            return -BEATER_OVERSHOOT + (1 + BEATER_OVERSHOOT) * t * t * t;
        }
        since -= BEATER_RETURN_TIME;

        if (since < BEATER_SETTLE_TIME)
            return -BEATER_OVERSHOOT * (1 + Math.cos(Math.PI * since / BEATER_SETTLE_TIME)) / 2;

        return 0;
    }

    /**
     * @return How far the hi-hat pedal is pressed: 0 at rest, 1 pressed shut and -1 lifted open
     */
    public float hiHatPedal() {
        return (float) (hiHatPedal(time) + hiHatStomp.position);
    }

    /**
     * @return How far the top hi-hat cymbal is raised: 0 at rest, -1 shut on the bottom cymbal and 1 lifted open
     */
    public float hiHatLift() {
        // The top cymbal follows the pedal, bouncing up off the bottom one but never sinking into it
        return (float) Math.max(-1, Math.min(1, -hiHatPedal(time) + Math.max(0, hiHatBounce.position)));
    }


    private static double now() {
        return System.nanoTime() / 1e9;
    }
}
