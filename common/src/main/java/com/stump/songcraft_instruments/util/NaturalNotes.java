package com.stump.songcraft_instruments.util;

/**
 * The 7 natural notes of an octave, C to B, as laid out on the rows of a note grid
 */
public abstract class NaturalNotes {
    /** How many natural notes an octave has */
    public static final int COUNT = 7;

    private static final int[] SEMITONES = {0, 2, 4, 5, 7, 9, 11};

    /**
     * @param index The index of a natural note, counting up from a C. Negative for those below it
     * @return How many semitones the note is above that C
     */
    public static int semitoneOf(final int index) {
        return Math.floorDiv(index, COUNT) * 12 + SEMITONES[Math.floorMod(index, COUNT)];
    }

    /**
     * @param semitone Semitones above a C
     * @return Whether the note there is a natural one, rather than a sharp or flat
     */
    public static boolean isNatural(final int semitone) {
        final int inOctave = Math.floorMod(semitone, 12);
        for (final int natural : SEMITONES)
            if (natural == inOctave)
                return true;

        return false;
    }
}
