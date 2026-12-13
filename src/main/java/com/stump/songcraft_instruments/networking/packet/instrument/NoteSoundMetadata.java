package com.stump.songcraft_instruments.networking.packet.instrument;

import com.stump.songcraft_instruments.networking.buttonidentifier.NoteButtonIdentifier;
import com.stump.songcraft_instruments.sound.NoteSound;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import com.stump.songcraft_instruments.recording.RecordingCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Metadata to be passed around in instrument packets; usually tied to a {@link NoteSound}.
 * @param pos The position of the sound being produced
 * @param instrumentId The ID of the instrument initiating the sound
 * @param pitch The pitch of the sound to initiate
 * @param volume The volume of the sound to initiate
 * @param noteIdentifier The identifier of the note
 */
public record NoteSoundMetadata(
    BlockPos pos,

    int pitch,
    int volume,
    int particleColor,
    ResourceLocation instrumentId,
    Optional<NoteButtonIdentifier> noteIdentifier
) {
    public static NoteSoundMetadata read(final FriendlyByteBuf buf) {
        return new NoteSoundMetadata(
                buf.readBlockPos(),

                buf.readInt(),
                buf.readInt(),
                buf.readInt(),

                buf.readResourceLocation(),
                buf.readOptional(NoteButtonIdentifier::readFromNetwork)
        );
    }

    /**
     * How far from the player a note sent by them may come from: the instrument block they play is within reach,
     * and their own held instrument is where they are
     */
    public static final int MAX_SOURCE_DIST = 16;
    /**
     * The furthest a note sent by a player may be from its sound's base pitch, past any MIDI keyboard's range
     */
    public static final int MAX_PITCH = 127;
    public static final int MAX_VOLUME = 100;

    /**
     * Keeps metadata sent by a player's client to what an unmodified client could send. Server only.
     * A note said to come from too far away comes from the player instead.
     * @return The kept metadata, or null if it is unusable (its instrument ID is too long to be recorded)
     */
    public @Nullable NoteSoundMetadata sanitize(final ServerPlayer player) {
        if (!isValidInstrumentId(instrumentId))
            return null;

        return new NoteSoundMetadata(
            pos.closerToCenterThan(player.position(), MAX_SOURCE_DIST) ? pos : player.blockPosition(),
            clampPitch(pitch),
            Mth.clamp(volume, 0, MAX_VOLUME),
            particleColor,
            instrumentId,
            noteIdentifier
        );
    }

    public static int clampPitch(final int pitch) {
        return Mth.clamp(pitch, -MAX_PITCH, MAX_PITCH);
    }
    /**
     * @return Whether the instrument ID sent by a client can be recorded
     */
    public static boolean isValidInstrumentId(final ResourceLocation instrumentId) {
        return instrumentId.toString().length() <= RecordingCodec.MAX_STRING_LENGTH;
    }

    public void write(final FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);

        buf.writeInt(pitch);
        buf.writeInt(volume);
        buf.writeInt(particleColor);

        buf.writeResourceLocation(instrumentId);
        buf.writeOptional(noteIdentifier, (fbb, identifier) -> identifier.writeToNetwork(fbb));
    }
}
