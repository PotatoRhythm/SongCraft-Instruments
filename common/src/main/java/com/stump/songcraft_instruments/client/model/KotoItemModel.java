package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.item.KotoBlockItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class KotoItemModel extends GeoModel<KotoBlockItem> {

    @Override
    public ResourceLocation getModelResource(KotoBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "geo/koto.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(KotoBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "textures/block/koto.png");
    }

    @Override
    public ResourceLocation getAnimationResource(KotoBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "animations/koto.animation.json");
    }

    @Override
    public void setCustomAnimations(KotoBlockItem animatable, long instanceId, AnimationState<KotoBlockItem> animationState) {
        // The item shares the koto's bones, so keep its strings from showing a placed koto's plucked strings,
        // and only show those of a mob playing this koto in its hands
        KotoStringAnimator.animateStrings(this, HeldBlockInstruments.stringsOf(animationState.getData(DataTickets.ITEMSTACK)));
    }
}
