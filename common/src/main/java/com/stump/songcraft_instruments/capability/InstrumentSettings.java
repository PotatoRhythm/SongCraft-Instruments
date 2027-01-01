package com.stump.songcraft_instruments.capability;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * How a player has set up the instrument they are playing, as sent by their client, for other players to see
 *
 * @param instrumentId The instrument's item
 * @param soundKey The translation key of the name of its sound. Empty if it has none
 * @param volume In percent
 * @param transpose In semitones, or null if the instrument can't be transposed
 */
public record InstrumentSettings(ResourceLocation instrumentId, String soundKey, int volume, @Nullable Integer transpose) {
    private static final int MAX_TRANSPOSE = 12, MAX_KEY_LENGTH = 128;

    public InstrumentSettings {
        volume = Mth.clamp(volume, 0, 100);
        if (transpose != null)
            transpose = Mth.clamp(transpose, -MAX_TRANSPOSE, MAX_TRANSPOSE);
    }
    public InstrumentSettings(final FriendlyByteBuf buf) {
        this(buf.readResourceLocation(), buf.readUtf(MAX_KEY_LENGTH), buf.readVarInt(), buf.readNullable(FriendlyByteBuf::readVarInt));
    }

    public void write(final FriendlyByteBuf buf) {
        buf.writeResourceLocation(instrumentId);
        buf.writeUtf(soundKey, MAX_KEY_LENGTH);
        buf.writeVarInt(volume);
        buf.writeNullable(transpose, FriendlyByteBuf::writeVarInt);
    }
}
