package com.stump.songcraft_instruments.networking.packet.record;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Asks the player's client to list their record files, as they ran {@code /screcord files}
 */
public class S2CRecordFilesListPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public S2CRecordFilesListPacket() {}
    public S2CRecordFilesListPacket(final FriendlyByteBuf buf) {}
}
