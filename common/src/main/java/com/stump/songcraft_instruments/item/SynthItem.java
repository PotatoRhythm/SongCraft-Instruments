package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A synth, held level in front of the waist with both hands on its keys while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.SynthPlaying}.
 */
public class SynthItem extends InstrumentItem {

    public SynthItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
