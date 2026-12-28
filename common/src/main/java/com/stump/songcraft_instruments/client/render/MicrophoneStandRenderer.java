package com.stump.songcraft_instruments.client.render;

import com.stump.songcraft_instruments.block.blockentity.MicrophoneStandBlockEntity;
import com.stump.songcraft_instruments.client.model.MicrophoneStandModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class MicrophoneStandRenderer extends AbstractDyeableBlockRenderer<MicrophoneStandBlockEntity> {

    public MicrophoneStandRenderer(BlockEntityRendererProvider.Context context) {
        super(new MicrophoneStandModel());
    }
}