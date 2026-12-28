package com.stump.songcraft_instruments.networking.packet;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.util.LooperRecordStateUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;

import java.util.Optional;

public class LooperRecordStatePacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    private final Optional<InteractionHand> usedHand;
    private final boolean recording;

    public LooperRecordStatePacket(boolean recording, InteractionHand usedHand) {
        this.recording = recording;
        this.usedHand = Optional.ofNullable(usedHand);
    }

    public LooperRecordStatePacket(final FriendlyByteBuf buf) {
        recording = buf.readBoolean();
        usedHand = buf.readOptional((fbb) -> fbb.readEnum(InteractionHand.class));
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeBoolean(recording);
        buf.writeOptional(usedHand, FriendlyByteBuf::writeEnum);
    }

    @Override
    public void handle(final PacketContext context) {
        LooperRecordStateUtil.handle(context.getSender(), usedHand, recording, false);
    }
}
