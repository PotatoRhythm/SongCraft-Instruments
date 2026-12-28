package com.stump.songcraft_instruments.client.render;

import com.stump.songcraft_instruments.block.blockentity.KeyboardBlockEntity;
import com.stump.songcraft_instruments.client.model.KeyboardModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class KeyboardRenderer extends AbstractDyeableBlockRenderer<KeyboardBlockEntity> {

    public KeyboardRenderer(BlockEntityRendererProvider.Context context) {
        super(new KeyboardModel());
    }
}