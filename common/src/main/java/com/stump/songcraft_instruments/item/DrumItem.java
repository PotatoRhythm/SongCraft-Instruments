package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A hand drum, held upright in front of the waist with both hands on its head while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.DrumPlaying}.
 */
public class DrumItem extends InstrumentItem {

    public DrumItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
