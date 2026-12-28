package com.stump.songcraft_instruments.networking.packet;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.util.LooperRecordStateUtil;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A C2S packet requesting the recording the player is part of to start over.
 */
public class LooperRestartPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    public LooperRestartPacket() {}
    public LooperRestartPacket(final FriendlyByteBuf buf) {}

    @Override
    public void handle(final PacketContext context) {
        LooperRecordStateUtil.handleRestart(context.getSender());
    }
}
