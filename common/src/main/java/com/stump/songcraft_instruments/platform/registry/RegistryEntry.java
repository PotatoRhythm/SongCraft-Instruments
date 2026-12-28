package com.stump.songcraft_instruments.platform.registry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * An entry of the mod in one of Minecraft's registries. Only there to {@link #get} once it is registered,
 * though its key is known from the start.
 */
public interface RegistryEntry<T> extends Supplier<T> {
    ResourceKey<T> getKey();

    default ResourceLocation getId() {
        return getKey().location();
    }
}
