package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Optional;

/**
 * A generic S2C packet notifying the client to play
 * a specific note.
 * @param <T> The sound object type
 */
public abstract class S2CNotePacket<T> implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public final Optional<Integer> initiatorID;
    public final Optional<InitiatorID> oInitiatorID;
    public final T sound;
    public final NoteSoundMetadata meta;

    /**
     * Constructs a packet with an entity initiator.
     */
    public S2CNotePacket(Optional<Integer> initiatorID, T sound, NoteSoundMetadata meta) {
        this(initiatorID, Optional.empty(), sound, meta);
    }

    /**
     * Constructs a packet with an optional entity initiator and
     * an optional custom initiator.
     */
    public S2CNotePacket(Optional<Integer> initiatorID, Optional<InitiatorID> oInitiatorID,
            T sound, NoteSoundMetadata meta) {
        this.initiatorID = initiatorID;
        this.oInitiatorID = oInitiatorID;
        this.sound = sound;
        this.meta = meta;
    }

    public S2CNotePacket(FriendlyByteBuf buf) {
        initiatorID = buf.readOptional(FriendlyByteBuf::readInt);
        oInitiatorID = buf.readOptional(InitiatorID::readFromNetwork);
        sound = readSound(buf);
        meta = NoteSoundMetadata.read(buf);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeOptional(initiatorID, FriendlyByteBuf::writeInt);
        buf.writeOptional(oInitiatorID, (buffer, initiatorID) -> initiatorID.writeToNetwork(buffer));
        writeSound(buf);
        meta.write(buf);
    }

    /**
     * @return Whether the packet starts a note, rather than ends one
     */
    public boolean startsNote() {
        return true;
    }

    protected abstract T readSound(FriendlyByteBuf buf);
    protected abstract void writeSound(FriendlyByteBuf buf);
}