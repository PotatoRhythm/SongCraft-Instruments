package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A saxophone, whose players' arms move along with the notes they play
 */
public class SaxophoneItem extends WindInstrumentItem {

    public SaxophoneItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
