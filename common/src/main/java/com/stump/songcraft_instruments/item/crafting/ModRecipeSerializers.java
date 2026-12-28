package com.stump.songcraft_instruments.item.crafting;

import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

public class ModRecipeSerializers {

    public static final Registrar<RecipeSerializer<?>> RECIPES = Registrar.create(Registries.RECIPE_SERIALIZER);
    public static void register() {
        RECIPES.register();
    }

    public static final RegistryEntry<RecipeSerializer<RecordCloningRecipe>> RECORD_CLONING = RECIPES.register(
        "crafting_special_recordcloning",
        () -> new SimpleCraftingRecipeSerializer<>(RecordCloningRecipe::new))
    ;

    public static final RegistryEntry<RecipeSerializer<RecordErasingRecipe>> RECORD_ERASING = RECIPES.register(
        "crafting_special_recorderasing",
        () -> new SimpleCraftingRecipeSerializer<>(RecordErasingRecipe::new))
    ;

}
