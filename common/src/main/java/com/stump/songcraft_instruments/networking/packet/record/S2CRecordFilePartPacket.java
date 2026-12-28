package com.stump.songcraft_instruments.networking.packet.record;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.recording.RecordTransfers;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A part of a record file the player exported, to be saved on their computer once every part arrived
 */
public class S2CRecordFilePartPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public final String fileName;
    public final int part, parts;
    public final byte[] data;

    public S2CRecordFilePartPacket(final String fileName, final int part, final int parts, final byte[] data) {
        this.fileName = fileName;
        this.part = part;
        this.parts = parts;
        this.data = data;
    }
    public S2CRecordFilePartPacket(final FriendlyByteBuf buf) {
        fileName = buf.readUtf(RecordTransfers.MAX_FILE_NAME_LENGTH);
        part = buf.readVarInt();
        parts = buf.readVarInt();
        data = buf.readByteArray(RecordTransfers.PART_SIZE);
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeUtf(fileName, RecordTransfers.MAX_FILE_NAME_LENGTH);
        buf.writeVarInt(part);
        buf.writeVarInt(parts);
        buf.writeByteArray(data);
    }
}
