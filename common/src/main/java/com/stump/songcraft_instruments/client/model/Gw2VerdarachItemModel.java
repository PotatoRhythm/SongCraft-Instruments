package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.item.Gw2VerdarachItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class Gw2VerdarachItemModel extends GeoModel<Gw2VerdarachItem> {
    @Override
    public ResourceLocation getModelResource(Gw2VerdarachItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "geo/gw2_verdarach.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(Gw2VerdarachItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "textures/item/gw2_verdarach.png");
    }

    @Override
    public ResourceLocation getAnimationResource(Gw2VerdarachItem animatable) {
        return new ResourceLocation(SCInstrumentMod.MODID, "animations/gw2_verdarach.animation.json");
    }
}
