package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.server.NoteRateLimit;
import com.stump.songcraft_instruments.util.ParticleColorUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent.Context;

import java.util.Optional;

/**
 * A generic instrument note packet,
 * notifying that a specific note should be played in the level
 * @param <T> The sound object type
 */
public abstract class C2SNotePacket<T> implements IModPacket {
    public static final NetworkDirection NETWORK_DIRECTION = NetworkDirection.PLAY_TO_SERVER;

    public final T sound;
    public final NoteSoundMetadata meta;


    public C2SNotePacket(T sound, NoteSoundMetadata meta) {
        this.sound = sound;
        this.meta = meta;
    }
    @OnlyIn(Dist.CLIENT)
    public C2SNotePacket(NoteButton noteButton, T sound, int pitch) {
        this(sound, new NoteSoundMetadata(
            noteButton.getSoundSourcePos(),
            pitch, noteButton.instrumentScreen.volume,
            ParticleColorUtil.getNoteRGB(noteButton.soundIndex(), pitch),
            noteButton.instrumentScreen.getInstrumentId(),
            Optional.ofNullable(noteButton.getIdentifier())
        ));
    }


    public C2SNotePacket(FriendlyByteBuf buf) {
        sound = readSound(buf);
        meta = NoteSoundMetadata.read(buf);
    }
    @Override
    public void write(final FriendlyByteBuf buf) {
        writeSound(buf);
        meta.write(buf);
    }

    protected abstract T readSound(FriendlyByteBuf buf);
    protected abstract void writeSound(FriendlyByteBuf buf);


    @Override
    public void handle(final Context context) {
        final ServerPlayer player = context.getSender();
        if (player == null)
            return;

        // Notes (and stops) past the limit are neither played to others nor recorded
        if (isNewNote() ? !NoteRateLimit.tryPlay(player) : !NoteRateLimit.tryStop(player))
            return;

        // Kept to what an unmodified client sends: near the player, at a sensible volume and pitch
        final NoteSoundMetadata sanitized = meta.sanitize(player);
        if (sanitized == null)
            return;

        sendPlayNotePackets(player, sanitized);
    }
    /**
     * @param meta This packet's metadata, {@link NoteSoundMetadata#sanitize sanitized}
     */
    protected abstract void sendPlayNotePackets(final ServerPlayer player, final NoteSoundMetadata meta);

    /**
     * @return Whether this packet starts a note, counting towards the {@link NoteRateLimit}
     */
    protected boolean isNewNote() {
        return true;
    }
}
