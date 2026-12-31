package com.stump.songcraft_instruments.client.model;

import com.stump.songcraft_instruments.SCInstrumentMod;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

/**
 * The GeckoLib model of an instrument, whether placed or held as an item.
 * Those with parts that move to its notes extend this.
 */
public class InstrumentModel<T extends GeoAnimatable> extends GeoModel<T> {
    private final ResourceLocation model, texture, animation;

    /**
     * @param name The name of the model's geometry, texture and animation files
     * @param textureFolder The folder in {@code textures} its texture is in
     */
    public InstrumentModel(final String name, final String textureFolder) {
        model = new ResourceLocation(SCInstrumentMod.MODID, "geo/" + name + ".geo.json");
        texture = new ResourceLocation(SCInstrumentMod.MODID, "textures/" + textureFolder + "/" + name + ".png");
        animation = new ResourceLocation(SCInstrumentMod.MODID, "animations/" + name + ".animation.json");
    }

    @Override
    public ResourceLocation getModelResource(final T animatable) {
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(final T animatable) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(final T animatable) {
        return animation;
    }
}
