package com.stump.songcraft_instruments.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/**
 * A key mapping only in use on an instrument's screen. Kept out of the keys the game looks up as they're pressed
 * and out of conflicts with the game's own, by {@link com.stump.songcraft_instruments.mixins.fabric.client.KeyMappingMixin}
 */
public final class InstrumentKeyMapping extends KeyMapping {
    public InstrumentKeyMapping(final String name, final InputConstants.Type type, final int key, final String category) {
        super(name, type, key, category);
    }
}
