package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A steel drum, carried by its rim at the player's side, and held level in front of them by its sides while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.SteelDrumPlaying}.
 */
public class SteelDrumItem extends InstrumentItem {

    public SteelDrumItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
