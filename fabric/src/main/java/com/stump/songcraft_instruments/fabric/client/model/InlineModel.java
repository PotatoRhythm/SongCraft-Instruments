package com.stump.songcraft_instruments.fabric.client.model;

import com.google.gson.JsonElement;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * A model written within another's file
 */
record InlineModel(BlockModel model) {
    private static final ItemModelGenerator ITEM_MODEL_GENERATOR = new ItemModelGenerator();

    static InlineModel read(final JsonElement json, final String name) {
        final BlockModel model = BlockModel.fromString(json.toString());
        model.name = name;
        return new InlineModel(model);
    }

    BakedModel bake(final ModelBaker baker, final Function<Material, TextureAtlasSprite> sprites, final ModelState state,
                    final ResourceLocation location, final boolean gui3d) {
        // Flat items, made out of their texture. The game only does so for whole files
        if (model.getRootModel() == ModelBakery.GENERATION_MARKER)
            return ITEM_MODEL_GENERATOR.generateBlockModel(sprites, model).bake(baker, model, sprites, state, location, false);

        return model.bake(baker, model, sprites, state, location, gui3d);
    }
}
