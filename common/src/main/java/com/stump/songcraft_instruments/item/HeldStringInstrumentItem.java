package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A string instrument that's held on the body while it's played: the electric guitar, bass guitar, cello or double bass.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.HeldStringPlaying}.
 */
public class HeldStringInstrumentItem extends InstrumentItem {

    public HeldStringInstrumentItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
