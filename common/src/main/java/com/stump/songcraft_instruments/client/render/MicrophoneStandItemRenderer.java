package com.stump.songcraft_instruments.client.render;

import com.stump.songcraft_instruments.client.model.MicrophoneStandItemModel;
import com.stump.songcraft_instruments.item.MicrophoneStandBlockItem;

public class MicrophoneStandItemRenderer
        extends AbstractDyeableItemRenderer<MicrophoneStandBlockItem> {

    public MicrophoneStandItemRenderer() {
        super(new MicrophoneStandItemModel());
    }
}