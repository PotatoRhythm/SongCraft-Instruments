package com.stump.songcraft_instruments.client.config.enumType;

import java.util.Locale;

/**
 * How a MIDI sustain pedal (CC 64) holds notes after their keys are let go
 */
public enum SustainPedalMode {
    /** Notes ring on while the pedal is down, like a piano. Without the pedal, letting go of a key stops its note */
    NORMAL,
    /** Notes ring on while the pedal is up, and pressing it stops them. Without a pedal, every note rings out */
    INVERTED;

    /**
     * @param pedalDown Whether the pedal is pressed
     * @return Whether notes should keep ringing after their keys are let go
     */
    public boolean sustains(final boolean pedalDown) {
        return (this == NORMAL) == pedalDown;
    }

    public String getKey() {
        return "button.songcraft_instruments.sustain_pedal." + toString().toLowerCase(Locale.ENGLISH);
    }
}
