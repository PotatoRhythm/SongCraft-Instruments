package com.stump.songcraft_instruments.fabric.platform;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.fabric.client.ClientNetworking;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.Services;
import com.stump.songcraft_instruments.platform.network.INetworkPlatform;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import com.stump.songcraft_instruments.platform.network.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Locale;

/**
 * Sends each type of packet on a channel of its own
 */
public final class FabricNetworkPlatform implements INetworkPlatform {

    public static ResourceLocation channelOf(final Class<?> packetType) {
        return new ResourceLocation(SCInstrumentMod.MODID, packetType.getSimpleName().toLowerCase(Locale.ROOT));
    }
    public static FriendlyByteBuf write(final IModPacket packet) {
        final FriendlyByteBuf buf = PacketByteBufs.create();
        packet.write(buf);
        return buf;
    }

    @Override
    public <T extends IModPacket> void register(final PacketType<T> type) {
        if (type.direction() == PacketDirection.TO_CLIENT) {
            if (Services.PLATFORM.isClient())
                ClientNetworking.register(type);
            return;
        }

        ServerPlayNetworking.registerGlobalReceiver(channelOf(type.type()), (server, player, handler, buf, sender) -> {
            final T packet = type.read(buf);
            server.execute(() -> type.handle(packet, new PacketContext(player)));
        });
    }

    @Override
    public void sendToServer(final IModPacket packet) {
        ClientNetworking.sendToServer(packet);
    }
    @Override
    public void sendToClient(final IModPacket packet, final ServerPlayer player) {
        ServerPlayNetworking.send(player, channelOf(packet.getClass()), write(packet));
    }

    @Override
    public void sendToTracking(final IModPacket packet, final ServerLevel level, final BlockPos pos) {
        sendToAll(packet, PlayerLookup.tracking(level, pos));
    }
    @Override
    public void sendToTrackingEntityAndSelf(final IModPacket packet, final ServerPlayer player) {
        sendToAll(packet, PlayerLookup.tracking(player));
        sendToClient(packet, player);
    }

    private static void sendToAll(final IModPacket packet, final Collection<ServerPlayer> players) {
        if (players.isEmpty())
            return;

        // The same packet for everyone, so that it's only written once
        final var message = ServerPlayNetworking.createS2CPacket(channelOf(packet.getClass()), write(packet));
        players.forEach((player) -> player.connection.send(message));
    }
}
