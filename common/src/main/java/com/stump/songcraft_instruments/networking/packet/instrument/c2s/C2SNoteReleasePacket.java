package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.block.blockentity.looper.LooperConnections;
import com.stump.songcraft_instruments.block.util.LooperSessionState;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.NoteRateLimit;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CNoteReleasePacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Stops one of the player's regular notes early, as a released piano key's note stops.
 * Unlike dampening, the player's other notes keep ringing.
 */
public class C2SNoteReleasePacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    private final NoteSound sound;
    private final int pitch;
    private final ResourceLocation instrumentId;

    /**
     * @param pitch The pitch the note was played with
     * @param instrumentId The instrument the note was played on, for recordings
     */
    public C2SNoteReleasePacket(final NoteSound sound, final int pitch, final ResourceLocation instrumentId) {
        this.sound = sound;
        this.pitch = pitch;
        this.instrumentId = instrumentId;
    }

    public C2SNoteReleasePacket(final FriendlyByteBuf buf) {
        this.sound = NoteSound.readFromNetwork(buf);
        this.pitch = buf.readInt();
        this.instrumentId = buf.readResourceLocation();
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        sound.writeToNetwork(buf);
        buf.writeInt(pitch);
        buf.writeResourceLocation(instrumentId);
    }

    @Override
    public void handle(final PacketContext context) {
        final ServerPlayer player = context.getSender();

        if (player == null || !NoteRateLimit.tryStop(player) || !NoteSoundMetadata.isValidInstrumentId(instrumentId))
            return;
        final int pitch = NoteSoundMetadata.clampPitch(this.pitch);

        // Recorded like a dampen, so the note stops at the same point on playback
        LooperConnections.getGroupSessionLooper(player)
            .filter((looper) -> looper.session().getState() == LooperSessionState.RECORDING)
            .filter((looper) -> looper.session().isInRecordRange(player))
            .ifPresent((looper) ->
                looper.writer().writeRelease(sound, pitch, instrumentId, looper.getTicks(), player.getUUID())
            );

        S2CNoteReleasePacket.sendToLevel(
            new S2CNoteReleasePacket(Optional.of(player.getId()), InitiatorID.fromEntity(player), sound, pitch),
            player.serverLevel()
        );
    }
}
