package com.stump.songcraft_instruments.block.blockentity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Saves the name a block was given on an anvil the way vanilla's containers do
 */
public final class BlockNames {
    private static final String CUSTOM_NAME_TAG = "CustomName";

    private BlockNames() {}

    public static void save(final CompoundTag tag, final @Nullable Component name) {
        if (name != null)
            tag.putString(CUSTOM_NAME_TAG, Component.Serializer.toJson(name));
    }
    public static @Nullable Component load(final CompoundTag tag) {
        return tag.contains(CUSTOM_NAME_TAG, Tag.TAG_STRING)
            ? Component.Serializer.fromJson(tag.getString(CUSTOM_NAME_TAG)) : null;
    }
}
