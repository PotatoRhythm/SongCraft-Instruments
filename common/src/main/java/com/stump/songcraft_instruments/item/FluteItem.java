package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A flute, held out sideways from the lips while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.FlutePlaying}.
 */
public class FluteItem extends InstrumentItem {

    public FluteItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
