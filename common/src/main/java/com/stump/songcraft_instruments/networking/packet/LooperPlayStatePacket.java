package com.stump.songcraft_instruments.networking.packet;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public class LooperPlayStatePacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;

    public final boolean isPlaying;
    public final BlockPos blockPos;

    public LooperPlayStatePacket(final boolean isPlaying, final BlockPos blockPos) {
        this.isPlaying = isPlaying;
        this.blockPos = blockPos;
    }
    public LooperPlayStatePacket(final FriendlyByteBuf buf) {
        isPlaying = buf.readBoolean();
        blockPos = buf.readBlockPos();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(isPlaying);
        buf.writeBlockPos(blockPos);
    }
}
