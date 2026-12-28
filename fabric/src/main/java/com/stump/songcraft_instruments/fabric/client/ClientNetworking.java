package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.fabric.platform.FabricNetworkPlatform;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.ResourceLocation;

/**
 * The client's side of {@link FabricNetworkPlatform}
 */
public final class ClientNetworking {

    private ClientNetworking() {}

    public static <T extends IModPacket> void register(final PacketType<T> type) {
        ClientPlayNetworking.registerGlobalReceiver(FabricNetworkPlatform.channelOf(type.type()), (client, handler, buf, sender) -> {
            final T packet = type.read(buf);
            client.execute(() -> type.handle(packet, new PacketContext(null)));
        });
    }

    public static void sendToServer(final IModPacket packet) {
        final ResourceLocation channel = FabricNetworkPlatform.channelOf(packet.getClass());
        // Fabric, unlike Forge, lets players join servers without the mod
        if (ClientPlayNetworking.canSend(channel))
            ClientPlayNetworking.send(channel, FabricNetworkPlatform.write(packet));
    }
}
