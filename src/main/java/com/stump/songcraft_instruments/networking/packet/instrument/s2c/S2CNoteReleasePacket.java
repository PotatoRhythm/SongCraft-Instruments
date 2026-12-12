package com.stump.songcraft_instruments.networking.packet.instrument.s2c;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.networking.IModPacket;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.NoteSoundInstances;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent.Context;

import java.util.Optional;

/**
 * Stops one regular note of a player or looper performer early, along with its copies relayed by speakers
 */
public class S2CNoteReleasePacket implements IModPacket {

    public static final NetworkDirection NETWORK_DIRECTION = NetworkDirection.PLAY_TO_CLIENT;

    /**
     * The player who played the note, if a player did
     */
    private final Optional<Integer> entityId;
    /**
     * Who played the note: the player, or a looper's performer. Speakers relay notes under this initiator
     */
    private final InitiatorID source;
    private final NoteSound sound;
    private final int pitch;

    public S2CNoteReleasePacket(final Optional<Integer> entityId, final InitiatorID source,
                                final NoteSound sound, final int pitch) {
        this.entityId = entityId;
        this.source = source;
        this.sound = sound;
        this.pitch = pitch;
    }

    public S2CNoteReleasePacket(final FriendlyByteBuf buf) {
        this.entityId = buf.readOptional(FriendlyByteBuf::readInt);
        this.source = InitiatorID.readFromNetwork(buf);
        this.sound = NoteSound.readFromNetwork(buf);
        this.pitch = buf.readInt();
    }

    @Override
    public void write(final FriendlyByteBuf buf) {
        buf.writeOptional(entityId, FriendlyByteBuf::writeInt);
        source.writeToNetwork(buf);
        sound.writeToNetwork(buf);
        buf.writeInt(pitch);
    }

    /**
     * Notes are started within the play distance, but released for everyone in the level:
     * a player who heard a note start may have since moved out of range. Those not playing it ignore the release.
     */
    public static void sendToLevel(final S2CNoteReleasePacket packet, final ServerLevel level) {
        level.players().forEach((player) -> SCPacketHandler.sendToClient(packet, player));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void handle(final Context context) {
        final Minecraft minecraft = Minecraft.getInstance();

        if ((minecraft.level == null) || (minecraft.player == null))
            return;

        // Without server audio, the player's own notes play locally and were already released when they sent this
        if (entityId.isPresent() && (entityId.get() == minecraft.player.getId()) && !ModClientConfigs.SERVER_AUDIO.get())
            return;

        NoteSoundInstances.release(entityId.orElse(-1), source, sound, pitch);
    }
}
