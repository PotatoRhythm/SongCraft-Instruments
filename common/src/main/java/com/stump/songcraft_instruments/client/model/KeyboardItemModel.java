package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.item.KeyboardBlockItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class KeyboardItemModel extends GeoModel<KeyboardBlockItem> {

    @Override
    public ResourceLocation getModelResource(KeyboardBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "geo/keyboard.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(KeyboardBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "textures/block/keyboard.png");
    }

    @Override
    public ResourceLocation getAnimationResource(KeyboardBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "animations/keyboard.animation.json");
    }

    @Override
    public void setCustomAnimations(KeyboardBlockItem animatable, long instanceId, AnimationState<KeyboardBlockItem> animationState) {
        // The item shares the keyboard's bones, so keep its keys from showing a keyboard's pressed keys,
        // and only show those of a mob playing this keyboard in its hands
        KeyboardKeyAnimator.animateKeys(this, HeldBlockInstruments.keysOf(animationState.getData(DataTickets.ITEMSTACK)));
    }
}
