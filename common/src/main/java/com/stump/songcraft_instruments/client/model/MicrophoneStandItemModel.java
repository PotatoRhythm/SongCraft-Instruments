package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.animation.parts.HeldBlockInstruments;
import com.stump.songcraft_instruments.item.MicrophoneStandBlockItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class MicrophoneStandItemModel extends GeoModel<MicrophoneStandBlockItem> {

    @Override
    public ResourceLocation getModelResource(MicrophoneStandBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "geo/microphone_stand.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MicrophoneStandBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "textures/block/microphone_stand.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MicrophoneStandBlockItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "animations/microphone_stand.animation.json");
    }

    @Override
    public void setCustomAnimations(MicrophoneStandBlockItem animatable, long instanceId, AnimationState<MicrophoneStandBlockItem> animationState) {
        // The item shares the stand's bones, so keep its mic from following a placed stand's pulse,
        // and only follow that of a mob singing into this stand in its hands
        MicrophonePulseAnimator.animateMic(this, HeldBlockInstruments.pulseOf(animationState.getData(DataTickets.ITEMSTACK)));
    }
}
