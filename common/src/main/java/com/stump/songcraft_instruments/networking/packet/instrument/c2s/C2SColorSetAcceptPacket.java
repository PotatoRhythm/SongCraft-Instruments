package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CColorSetAddPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.util.ParticleShareUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public class C2SColorSetAcceptPacket implements IModPacket {

    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    private final String encoded;

    public C2SColorSetAcceptPacket(String encoded) {
        this.encoded = encoded;
    }

    public C2SColorSetAcceptPacket(FriendlyByteBuf buf) {
        this.encoded = buf.readUtf();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(encoded);
    }

    @Override
    public void handle(PacketContext context) {
        ServerPlayer sender = context.getSender();
        if (sender == null) { return; }
        if (!encoded.startsWith(ParticleShareUtil.PREFIX + ":")) { return; }
        SCPacketHandler.sendToClient(new S2CColorSetAddPacket(encoded), sender);
    }
}