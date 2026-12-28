package com.stump.songcraft_instruments.fabric.client.model;

import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.mob.FoxCarriedInstruments;
import com.stump.songcraft_instruments.client.render.LooperRenderer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * Loads the mod's models that Forge has a special loader for, and changes those of its items once baked
 */
public final class ModModels {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final FileToIdConverter MODELS = FileToIdConverter.json("models");

    private ModModels() {}

    public static void register() {
        PreparableModelLoadingPlugin.register(ModModels::load, ModModels::apply);
    }

    private static CompletableFuture<Map<ResourceLocation, UnbakedModel>> load(final ResourceManager resources, final Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            final Map<ResourceLocation, UnbakedModel> models = new HashMap<>();
            resources.listResources("models", (file) ->
                file.getNamespace().equals(SCInstrumentMod.MODID) && file.getPath().endsWith(".json")
            ).forEach((file, resource) -> {
                final ResourceLocation id = MODELS.fileToId(file);
                final UnbakedModel model = readSpecial(id, resource);
                if (model != null)
                    models.put(id, model);
            });
            return models;
        }, executor);
    }

    /**
     * @return The model, or null if it's one that the game loads by itself
     */
    private static @Nullable UnbakedModel readSpecial(final ResourceLocation id, final Resource resource) {
        try (BufferedReader reader = resource.openAsReader()) {
            final String text = reader.lines().collect(Collectors.joining("\n"));
            if (!text.contains("\"loader\""))
                return null;

            final JsonObject json = GsonHelper.parse(text, true);
            final String loader = GsonHelper.getAsString(json, "loader", "");
            return switch (loader) {
                case "forge:composite" -> CompositeModel.read(json, id.toString());
                case "songcraft_instruments:separate_transforms", "forge:separate_transforms" ->
                    SeparateTransformsModel.read(json, id.toString());
                default -> null;
            };
        } catch (Exception e) {
            LOGGER.error("Error reading model {}", id, e);
            return null;
        }
    }

    private static void apply(final Map<ResourceLocation, UnbakedModel> models, final ModelLoadingPlugin.Context plugin) {
        plugin.addModels(LooperRenderer.MODELS);
        plugin.resolveModel().register((context) -> models.get(context.id()));
        // Last, so that the models wrapped are as they'd be rendered
        plugin.modifyModelAfterBake().register(ModelModifier.WRAP_LAST_PHASE, (model, context) -> wrapItem(model, context.id()));
    }

    private static @Nullable BakedModel wrapItem(final @Nullable BakedModel model, final ResourceLocation id) {
        if ((model == null) || !(id instanceof ModelResourceLocation location)
                || !location.getNamespace().equals(SCInstrumentMod.MODID) || !location.getVariant().equals("inventory"))
            return model;

        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(location.getNamespace(), location.getPath()))
            .map((item) -> FoxCarriedInstruments.wrapModel(item, model))
            .orElse(model);
    }
}
