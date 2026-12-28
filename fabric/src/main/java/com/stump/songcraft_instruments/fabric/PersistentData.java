package com.stump.songcraft_instruments.fabric;

import net.minecraft.nbt.CompoundTag;

/**
 * What Forge calls persistent data: extra data saved along with every entity and block entity. Mixed into both of these.
 */
public interface PersistentData {
    String TAG = "songcraft_instruments:data";

    CompoundTag songcraft_instruments$getPersistentData();

    /**
     * @param current The data so far, or null if there's none yet
     * @return The data in what's loaded, or the current data if there's none in there
     */
    static CompoundTag load(final CompoundTag tag, final CompoundTag current) {
        return tag.contains(TAG, CompoundTag.TAG_COMPOUND) ? tag.getCompound(TAG) : current;
    }
}
