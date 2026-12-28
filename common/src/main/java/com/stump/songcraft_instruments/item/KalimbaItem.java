package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A kalimba, held in front of the chest in both hands while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.KalimbaPlaying}.
 */
public class KalimbaItem extends InstrumentItem {

    public KalimbaItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
