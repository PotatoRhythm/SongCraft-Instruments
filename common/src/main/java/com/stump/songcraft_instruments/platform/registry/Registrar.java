package com.stump.songcraft_instruments.platform.registry;

import com.stump.songcraft_instruments.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.function.Supplier;

/**
 * Collects the mod's entries for one of Minecraft's registries, to be registered
 * once the mod loader gets to that registry
 * @param <T> The type of the registry's entries
 */
public interface Registrar<T> {

    static <T> Registrar<T> create(final ResourceKey<? extends Registry<T>> registry) {
        return Services.PLATFORM.createRegistrar(registry);
    }

    /**
     * @param name The entry's path under the mod's namespace
     * @param factory Creates the entry, called once it's registered
     */
    <E extends T> RegistryEntry<E> register(String name, Supplier<? extends E> factory);

    /**
     * Hands the entries collected to the mod loader. Called once, as the mod is constructed.
     */
    void register();
}
