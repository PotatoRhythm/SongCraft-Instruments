package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

/**
 * Stops one regular note of a player or looper performer early, along with its copies relayed by speakers
 */
public class S2CNoteReleasePacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    /**
     * The player who played the note, if a player did
     */
    public final Optional<Integer> entityId;
    /**
     * Who played the note: the player, or a looper's performer. Speakers relay notes under this initiator
     */
    public final InitiatorID source;
    public final NoteSound sound;
    public final int pitch;

    public S2CNoteReleasePacket(final Optional<Integer> entityId, final InitiatorID source,
                                final NoteSound sound, final int pitch) {
        this.entityId = entityId;
        this.source = source;
        this.sound = sound;
        this.pitch = pitch;
    }

    public S2CNoteReleasePacket(final FriendlyByteBuf buf) {
        this.entityId = buf.readOptional(FriendlyByteBuf::readInt);
        this.source = InitiatorID.readFromNetwork(buf);
        this.sound = NoteSound.readFromNetwork(buf);
        this.pitch = buf.readInt();
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeOptional(entityId, FriendlyByteBuf::writeInt);
        source.writeToNetwork(buf);
        sound.writeToNetwork(buf);
        buf.writeInt(pitch);
    }

    /**
     * Notes are started within the play distance, but released for everyone in the level:
     * a player who heard a note start may have since moved out of range. Those not playing it ignore the release.
     */
    public static void sendToLevel(final S2CNoteReleasePacket packet, final ServerLevel level) {
        level.players().forEach((player) -> SCPacketHandler.sendToClient(packet, player));
    }
}
