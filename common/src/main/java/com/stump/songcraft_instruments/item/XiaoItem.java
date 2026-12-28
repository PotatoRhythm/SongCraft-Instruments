package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;

/**
 * A xiao, held down and forward from the lips while it's played.
 * See {@link com.stump.songcraft_instruments.client.animation.playing.XiaoPlaying}.
 */
public class XiaoItem extends InstrumentItem {

    public XiaoItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }
}
