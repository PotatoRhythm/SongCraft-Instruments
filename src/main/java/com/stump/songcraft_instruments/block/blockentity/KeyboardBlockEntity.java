package com.stump.songcraft_instruments.block.blockentity;

import com.stump.songcraft_instruments.block.blockentity.keyboard.KeyboardKeys;
import com.stump.songcraft_instruments.block.blockentity.keyboard.KeyboardKeysHolder;
import com.stump.songcraft_instruments.block.partial.InstrumentBlockEntity;
import com.stump.songcraft_instruments.render.util.InstrumentDyeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KeyboardBlockEntity extends InstrumentBlockEntity implements GeoBlockEntity, KeyboardKeysHolder {

    private final AnimatableInstanceCache cache =
            GeckoLibUtil.createInstanceCache(this);
    private final KeyboardKeys keys = new KeyboardKeys();

    public KeyboardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KEYBOARD.get(), pos, state);
    }

    /** The keyboard starts out black */
    public static final int DEFAULT_DYE_COLOR = InstrumentDyeColors.getColor(DyeColor.BLACK);

    @Override
    public int getDefaultDyeColor() {
        return DEFAULT_DYE_COLOR;
    }

    @Override
    public KeyboardKeys getKeyboardKeys() {
        return keys;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }
}