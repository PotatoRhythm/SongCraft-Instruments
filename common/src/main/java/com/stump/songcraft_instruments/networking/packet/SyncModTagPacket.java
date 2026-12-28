package com.stump.songcraft_instruments.networking.packet;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Syncs the given mod tag on the client to the block position.
 * Primarily used to update block instruments for looper record states.
 */
public class SyncModTagPacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_CLIENT;
    
    public final CompoundTag modTag;
    public final BlockPos pos;

    public SyncModTagPacket(final CompoundTag modTag, final BlockPos pos) {
        this.modTag = modTag;
        this.pos = pos;
    }
    public SyncModTagPacket(final FriendlyByteBuf buf) {
        // We don't need to read over 0x20000 or however many zeroes.
        modTag = buf.readNbt();
        pos = buf.readBlockPos();
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeNbt(modTag);
        buf.writeBlockPos(pos);
    }
}
