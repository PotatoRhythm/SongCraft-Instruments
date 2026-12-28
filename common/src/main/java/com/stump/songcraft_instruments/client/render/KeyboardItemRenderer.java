package com.stump.songcraft_instruments.client.render;

import com.stump.songcraft_instruments.block.blockentity.KeyboardBlockEntity;
import com.stump.songcraft_instruments.client.model.KeyboardItemModel;
import com.stump.songcraft_instruments.item.KeyboardBlockItem;

public class KeyboardItemRenderer
        extends AbstractDyeableItemRenderer<KeyboardBlockItem> {

    public KeyboardItemRenderer() {
        super(new KeyboardItemModel());
    }

    @Override
    protected int getDefaultDyeColor() {
        return KeyboardBlockEntity.DEFAULT_DYE_COLOR;
    }
}