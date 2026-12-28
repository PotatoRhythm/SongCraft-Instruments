package com.stump.songcraft_instruments.networking.packet.instrument.c2s;

import com.stump.songcraft_instruments.entity.performer.MobPerformers;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.platform.network.PacketContext;
import com.stump.songcraft_instruments.platform.network.PacketDirection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.allay.Allay;

/**
 * Tells the server the sound type a player plays an instrument with as they hand it to an allay,
 * for the allay to play it the same way. Sound types are client settings, which the server doesn't otherwise know.
 * @see MobPerformers#takeSoundType
 */
public class C2SAllaySoundTypePacket implements IModPacket {
    public static final PacketDirection NETWORK_DIRECTION = PacketDirection.TO_SERVER;

    /** How close the allay must be to the player, in blocks; past an entity's interaction range */
    private static final double MAX_DISTANCE = 8;

    private final int allayId;
    private final ResourceLocation itemId, soundType;

    public C2SAllaySoundTypePacket(final int allayId, final ResourceLocation itemId, final ResourceLocation soundType) {
        this.allayId = allayId;
        this.itemId = itemId;
        this.soundType = soundType;
    }
    public C2SAllaySoundTypePacket(final FriendlyByteBuf buf) {
        allayId = buf.readVarInt();
        itemId = buf.readResourceLocation();
        soundType = buf.readResourceLocation();
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeVarInt(allayId);
        buf.writeResourceLocation(itemId);
        buf.writeResourceLocation(soundType);
    }

    @Override
    public void handle(final PacketContext context) {
        final ServerPlayer player = context.getSender();
        if ((player == null) || !(player.level().getEntity(allayId) instanceof Allay allay)
                || (allay.distanceToSqr(player) > MAX_DISTANCE * MAX_DISTANCE))
            return;

        MobPerformers.takeSoundType(allay, player, itemId, soundType);
    }
}
