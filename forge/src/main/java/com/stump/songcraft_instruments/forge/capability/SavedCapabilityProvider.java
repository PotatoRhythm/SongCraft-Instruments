package com.stump.songcraft_instruments.forge.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Provides a single capability, created once it's first needed
 * @param <C> The capability's data
 */
public final class SavedCapabilityProvider<C> implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    private final Capability<C> capability;
    private final Supplier<C> factory;
    private final BiConsumer<C, CompoundTag> saver, loader;

    private C data;
    private final LazyOptional<C> optional = LazyOptional.of(this::getData);

    public SavedCapabilityProvider(final Capability<C> capability, final Supplier<C> factory,
                                   final BiConsumer<C, CompoundTag> saver, final BiConsumer<C, CompoundTag> loader) {
        this.capability = capability;
        this.factory = factory;
        this.saver = saver;
        this.loader = loader;
    }

    private @NotNull C getData() {
        return (data == null) ? (data = factory.get()) : data;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(final @NotNull Capability<T> capability, final @Nullable Direction side) {
        return this.capability.orEmpty(capability, optional);
    }

    @Override
    public CompoundTag serializeNBT() {
        final CompoundTag tag = new CompoundTag();
        saver.accept(getData(), tag);
        return tag;
    }
    @Override
    public void deserializeNBT(final CompoundTag tag) {
        loader.accept(getData(), tag);
    }
}
