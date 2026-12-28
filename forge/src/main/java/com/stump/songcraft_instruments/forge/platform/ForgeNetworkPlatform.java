package com.stump.songcraft_instruments.forge.platform;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.platform.network.INetworkPlatform;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.platform.network.PacketType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ForgeNetworkPlatform implements INetworkPlatform {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(SCInstrumentMod.MODID, "main"),
        () -> SCPacketHandler.PROTOCOL_VERSION,
        SCPacketHandler.PROTOCOL_VERSION::equals,
        SCPacketHandler.PROTOCOL_VERSION::equals
    );

    private int nextId = 0;

    @Override
    public <T extends IModPacket> void register(final PacketType<T> type) {
        CHANNEL.registerMessage(
            nextId++, type.type(), IModPacket::write, type::read,
            (packet, contextSupplier) -> {
                final NetworkEvent.Context context = contextSupplier.get();
                context.setPacketHandled(true);
                context.enqueueWork(() -> type.handle(packet, new PacketContext(context.getSender())));
            },
            Optional.of((type.direction() == PacketDirection.TO_SERVER)
                ? NetworkDirection.PLAY_TO_SERVER : NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    @Override
    public void sendToServer(final IModPacket packet) {
        CHANNEL.sendToServer(packet);
    }
    @Override
    public void sendToClient(final IModPacket packet, final ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
    @Override
    public void sendToTracking(final IModPacket packet, final ServerLevel level, final BlockPos pos) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), packet);
    }
    @Override
    public void sendToTrackingEntityAndSelf(final IModPacket packet, final ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }
}
