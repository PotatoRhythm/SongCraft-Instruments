package com.stump.songcraft_instruments.fabric.client.model;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Does what Forge's {@code separate_transforms} model loader does: an item shown with another model
 * in each of its {@code perspectives}, and with its {@code base} in the rest
 */
final class SeparateTransformsModel implements UnbakedModel {
    private final InlineModel root, base;
    private final Map<ItemDisplayContext, InlineModel> perspectives;

    private SeparateTransformsModel(final InlineModel root, final InlineModel base, final Map<ItemDisplayContext, InlineModel> perspectives) {
        this.root = root;
        this.base = base;
        this.perspectives = perspectives;
    }

    static SeparateTransformsModel read(final JsonObject json, final String name) {
        final JsonObject perspectivesJson = GsonHelper.getAsJsonObject(json, "perspectives");
        final Map<ItemDisplayContext, InlineModel> perspectives = new EnumMap<>(ItemDisplayContext.class);
        for (final ItemDisplayContext context : ItemDisplayContext.values()) {
            final String key = context.getSerializedName();
            if (perspectivesJson.has(key))
                perspectives.put(context, InlineModel.read(perspectivesJson.get(key), name + "/" + key));
        }

        return new SeparateTransformsModel(
            InlineModel.read(json, name),
            InlineModel.read(GsonHelper.getAsJsonObject(json, "base"), name + "/base"),
            perspectives
        );
    }

    @Override
    public Collection<ResourceLocation> getDependencies() {
        return Stream.concat(Stream.of(root, base), perspectives.values().stream())
            .flatMap((part) -> part.model().getDependencies().stream())
            .distinct().toList();
    }
    @Override
    public void resolveParents(final Function<ResourceLocation, UnbakedModel> resolver) {
        root.model().resolveParents(resolver);
        base.model().resolveParents(resolver);
        perspectives.values().forEach((perspective) -> perspective.model().resolveParents(resolver));
    }

    @Override
    public BakedModel bake(final ModelBaker baker, final Function<Material, TextureAtlasSprite> sprites,
                           final ModelState state, final ResourceLocation location) {
        final boolean blockLight = root.model().getGuiLight().lightLikeBlock();
        final Map<ItemDisplayContext, BakedModel> baked = new EnumMap<>(ItemDisplayContext.class);
        perspectives.forEach((context, model) -> baked.put(context, model.bake(baker, sprites, state, location, blockLight)));

        return new Baked(
            base.bake(baker, sprites, state, location, blockLight), baked,
            new ItemOverrides(baker, root.model(), root.model().getOverrides()), blockLight
        );
    }


    private static final class Baked extends ForwardingBakedModel implements TransformedModel {
        private final Map<ItemDisplayContext, BakedModel> perspectives;
        private final ItemOverrides overrides;
        private final boolean blockLight;

        private Baked(final BakedModel base, final Map<ItemDisplayContext, BakedModel> perspectives,
                      final ItemOverrides overrides, final boolean blockLight) {
            this.wrapped = base;
            this.perspectives = perspectives;
            this.overrides = overrides;
            this.blockLight = blockLight;
        }

        @Override
        public BakedModel applyTransform(final ItemDisplayContext context, final PoseStack poseStack, final boolean leftHand) {
            return TransformedModel.applyTransform(perspectives.getOrDefault(context, wrapped), context, poseStack, leftHand);
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
        @Override
        public boolean isGui3d() {
            return true;
        }
        @Override
        public boolean usesBlockLight() {
            return blockLight;
        }
    }
}
