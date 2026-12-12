package com.stump.songcraft_instruments.client.config.enumType;

import java.util.Locale;

/**
 * What a grid instrument does with MIDI notes past the pitches its samples cover
 */
public enum MidiOutOfRangeType {
    /** Pitches the nearest sample up or down, as far as audio allows; notes beyond that aren't played */
    STRETCH,
    /** Pitches the nearest sample up to an octave past the samples; notes further out move by octaves to within that */
    FOLD,
    /** Doesn't play notes past the samples */
    IGNORE;

    /** How far past its samples' range a note may be pitched in {@link #FOLD} mode, in semitones */
    public static final int FOLD_STRETCH_LIMIT = 12;

    public String getKey() {
        return "button.songcraft_instruments.midi_out_of_range." + toString().toLowerCase(Locale.ENGLISH);
    }
}
