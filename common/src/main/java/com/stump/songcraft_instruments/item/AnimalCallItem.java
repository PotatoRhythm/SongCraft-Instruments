package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * An animal call, a curved horn, held up to the mouth while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.AnimalCallPlaying}.
 */
public class AnimalCallItem extends InstrumentItem {

    public AnimalCallItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
