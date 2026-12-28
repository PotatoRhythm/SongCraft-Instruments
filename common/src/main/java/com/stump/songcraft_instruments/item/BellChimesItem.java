package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A rack of chime bells, held up in front of the body by its two posts while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.BellChimesPlaying}.
 */
public class BellChimesItem extends InstrumentItem {

    public BellChimesItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
