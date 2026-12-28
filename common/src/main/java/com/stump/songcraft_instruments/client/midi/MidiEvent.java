package com.stump.songcraft_instruments.client.midi;

import javax.sound.midi.MidiMessage;

public class MidiEvent {

    public final MidiMessage message;
    public final long timeStamp;

    public MidiEvent(final MidiMessage message, final long timeStamp) {
        this.message = message;
        this.timeStamp = timeStamp;
    }
    
}
