package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * An ocarina, held up to the mouth while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.OcarinaPlaying}.
 */
public class OcarinaItem extends InstrumentItem {

    public OcarinaItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
