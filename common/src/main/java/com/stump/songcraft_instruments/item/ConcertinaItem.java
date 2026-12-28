package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A concertina, held out in front of the chest by both its ends while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.ConcertinaPlaying}.
 */
public class ConcertinaItem extends InstrumentItem {

    public ConcertinaItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
