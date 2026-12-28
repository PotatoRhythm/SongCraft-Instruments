package com.stump.songcraft_instruments.fabric.client.model;

import com.google.gson.JsonObject;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Does what Forge's {@code forge:composite} model loader does: a model made of all the models in its {@code children}
 */
final class CompositeModel implements UnbakedModel {
    private final InlineModel root;
    private final List<InlineModel> children;

    private CompositeModel(final InlineModel root, final List<InlineModel> children) {
        this.root = root;
        this.children = children;
    }

    static CompositeModel read(final JsonObject json, final String name) {
        final List<InlineModel> children = new ArrayList<>();
        GsonHelper.getAsJsonObject(json, "children").entrySet().forEach((child) ->
            children.add(InlineModel.read(child.getValue(), name + "/" + child.getKey()))
        );
        return new CompositeModel(InlineModel.read(json, name), children);
    }

    @Override
    public Collection<ResourceLocation> getDependencies() {
        return Stream.concat(Stream.of(root), children.stream())
            .flatMap((part) -> part.model().getDependencies().stream())
            .distinct().toList();
    }
    @Override
    public void resolveParents(final Function<ResourceLocation, UnbakedModel> resolver) {
        root.model().resolveParents(resolver);
        children.forEach((child) -> child.model().resolveParents(resolver));
    }

    @Override
    public BakedModel bake(final ModelBaker baker, final Function<Material, TextureAtlasSprite> sprites,
                           final ModelState state, final ResourceLocation location) {
        final SimpleBakedModel.Builder builder = new SimpleBakedModel.Builder(
            root.model(), new ItemOverrides(baker, root.model(), root.model().getOverrides()), true
        ).particle(sprites.apply(root.model().getMaterial("particle")));

        final RandomSource random = RandomSource.create();
        for (final InlineModel child : children) {
            final BakedModel model = child.bake(baker, sprites, state, location, true);
            for (final BakedQuad quad : model.getQuads(null, null, random))
                builder.addUnculledFace(quad);
            for (final Direction side : Direction.values())
                for (final BakedQuad quad : model.getQuads(null, side, random))
                    builder.addCulledFace(side, quad);
        }
        return builder.build();
    }
}
