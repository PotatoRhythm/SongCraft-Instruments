package com.stump.songcraft_instruments.fabric.platform;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Collects the mod's entries, to all be registered at once by {@link #registerAll}
 */
public final class FabricRegistrar<T> implements Registrar<T> {
    private static final List<FabricRegistrar<?>> REGISTRARS = new ArrayList<>();

    private final Registry<T> registry;
    private final List<Entry<?>> entries = new ArrayList<>();

    @SuppressWarnings("unchecked")
    FabricRegistrar(final ResourceKey<? extends Registry<T>> registry) {
        this.registry = Objects.requireNonNull((Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location()));
    }

    @Override
    public <E extends T> RegistryEntry<E> register(final String name, final Supplier<? extends E> factory) {
        final Entry<E> entry = new Entry<>(new ResourceLocation(SCInstrumentMod.MODID, name), factory);
        entries.add(entry);
        return entry;
    }

    @Override
    public void register() {
        REGISTRARS.add(this);
    }

    /**
     * Fills Minecraft's registries with every entry collected. Goes in the order of the game's own registries,
     * in which each only needs what's in those before it: items come after their blocks and entities.
     */
    @SuppressWarnings("unchecked")
    public static void registerAll() {
        final Registry<Registry<?>> root = (Registry<Registry<?>>) BuiltInRegistries.REGISTRY;
        REGISTRARS.sort(Comparator.comparingInt((registrar) -> root.getId(registrar.registry)));
        REGISTRARS.forEach(FabricRegistrar::registerEntries);
        REGISTRARS.clear();
    }
    private void registerEntries() {
        entries.forEach(Entry::register);
    }


    private final class Entry<E extends T> implements RegistryEntry<E> {
        private final ResourceKey<T> key;
        private final Supplier<? extends E> factory;
        private E value;

        private Entry(final ResourceLocation id, final Supplier<? extends E> factory) {
            this.key = ResourceKey.create(registry.key(), id);
            this.factory = factory;
        }

        private void register() {
            value = Registry.register(registry, key, factory.get());
        }

        @Override
        public E get() {
            return Objects.requireNonNull(value, () -> key + " is not registered yet");
        }
        @SuppressWarnings("unchecked")
        @Override
        public ResourceKey<E> getKey() {
            return (ResourceKey<E>) key;
        }
    }
}
