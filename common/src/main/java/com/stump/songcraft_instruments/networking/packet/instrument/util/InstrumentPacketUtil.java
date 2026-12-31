package com.stump.songcraft_instruments.networking.packet.instrument.util;

import com.stump.songcraft_instruments.block.partial.InstrumentBlockEntity;
import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.entity.MusicListeners;
import com.stump.songcraft_instruments.event.InstrumentOpenStateChangedEvent;
import com.stump.songcraft_instruments.event.ModEvents;
import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.OpenInstrumentPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.S2CNotePacket;
import com.stump.songcraft_instruments.util.CommonUtil;
import com.stump.songcraft_instruments.util.SpeakerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

/**
 * A helper for sending Genshin Instrument packets.
 * Server-side.
 */
public class InstrumentPacketUtil {
    public static final int PLAY_DISTANCE = 32;

    //#region Generic Note Sound impls

    /**
     * Sends play note packets in the specified {@link InstrumentPacketUtil#PLAY_DISTANCE}.
     * @param initiator The entity producing the sounds
     * @param sound The sound to initiate
     * @param soundMeta Additional metadata of the used sound
     * @param notePacketDelegate The constructor of the sound packet to be sent
     * @param <T> The sound object type
     * @param <P> The packet type
     *
     * @return The sent packet
     */
    public static <T, P extends S2CNotePacket<T>> P sendPlayerPlayNotePackets(Entity initiator,
                                                                              T sound, NoteSoundMetadata soundMeta,
                                                                              S2CNotePacketDelegate<T, P> notePacketDelegate) {
        return sendPlayerPlayNotePackets(
            initiator, sound, soundMeta, notePacketDelegate,
            noteListeners(initiator.level(), soundMeta.pos())
        );
    }
    /**
     * Sends play note packets to the given listeners.
     * @param initiator The entity producing the sounds
     * @param sound The sound to initiate
     * @param soundMeta Additional metadata of the used sound
     * @param notePacketDelegate The constructor of the sound packet to be sent
     * @param listeners The players to send the packet to
     * @param <T> The sound object type
     * @param <P> The packet type
     *
     * @return The sent packet
     */
    public static <T, P extends S2CNotePacket<T>> P sendPlayerPlayNotePackets(Entity initiator,
                                                                              T sound, NoteSoundMetadata soundMeta,
                                                                              S2CNotePacketDelegate<T, P> notePacketDelegate,
                                                                              List<? extends Player> listeners) {
        final P packet = notePacketDelegate.create(
            Optional.of(initiator.getId()), sound, soundMeta
        );

        for (final Player listener : listeners)
            SCPacketHandler.sendToClient(packet, (ServerPlayer)listener);


        // The end of a note is nothing new to hear
        if (!packet.startsNote())
            return packet;

        // Trigger an instrument game event
        // This is done so that sculk sensors can pick up the instrument's sound
        initiator.level().gameEvent(
            GameEvent.INSTRUMENT_PLAY, soundMeta.pos(),
            GameEvent.Context.of(initiator)
        );
        // Mobs around turn to listen to them
        if (soundMeta.volume() > 0)
            MusicListeners.hearNote(initiator.level(), initiator, initiator.position());

        return packet;
    }

    /**
     * Sends play note packets in the specified {@link InstrumentPacketUtil#PLAY_DISTANCE}.
     * This method treats the sound as it was NOT produced by a player.
     * @param level The world that the sound should initiate in
     * @param sound The sound to initiate
     * @param soundMeta Additional metadata of the used sound
     * @param notePacketDelegate The constructor of the sound packet to be sent
     * @param <T> The sound object type
     * @param <P> The packet type
     *
     * @return The sent packet
     */
    public static <T, P extends S2CNotePacket<T>> P sendPlayNotePackets(Level level, T sound, NoteSoundMetadata soundMeta,
                                               S2CNotePacketDelegate<T, P> notePacketDelegate) {
        return sendPlayNotePackets(
            level, sound, soundMeta, notePacketDelegate,
            noteListeners(level, soundMeta.pos())
        );
    }
    /**
     * Sends play note packets to the given listeners.
     * This method treats the sound as it was NOT produced by a player.
     * @param level The world that the sound should initiate in
     * @param sound The sound to initiate
     * @param soundMeta Additional metadata of the used sound
     * @param notePacketDelegate The constructor of the sound packet to be sent
     * @param listeners The players to send the packet to
     * @param <T> The sound object type
     * @param <P> The packet type
     *
     * @return The sent packet
     */
    public static <T, P extends S2CNotePacket<T>> P sendPlayNotePackets(Level level, T sound, NoteSoundMetadata soundMeta,
                                               S2CNotePacketDelegate<T, P> notePacketDelegate,
                                               List<? extends Player> listeners) {

        final P packet = notePacketDelegate.create(
            Optional.empty(), sound, soundMeta
        );

        for (final Player listener : listeners)
            SCPacketHandler.sendToClient(packet, (ServerPlayer)listener);


        // The end of a note is nothing new to hear
        if (!packet.startsNote())
            return packet;

        final BlockState bs = level.getBlockState(soundMeta.pos());
        // The sound may have been coming from a block
        if (bs != Blocks.AIR.defaultBlockState())
            level.gameEvent(
                GameEvent.INSTRUMENT_PLAY, soundMeta.pos(),
                GameEvent.Context.of(bs)
            );
            // idk what else
        else
            level.gameEvent(null, GameEvent.INSTRUMENT_PLAY, soundMeta.pos());

        if (soundMeta.volume() > 0)
            MusicListeners.hearNote(level, null, soundMeta.pos().getCenter());

        return packet;
    }


    /**
     * @return The list of Note Sound listeners in the provided area
     */
    public static List<Player> noteListeners(Level level, BlockPos pos) {
        return CommonUtil.getPlayersInArea(level,
            new AABB(pos).inflate(PLAY_DISTANCE)
        );
    }
    /**
     * Notes are started within the play distance, but released for everyone in the level:
     * a player who heard a note start may have since moved out of range, or died, and would otherwise keep hearing it.
     * Those who don't ignore its release.
     * @return Everyone in the level. Unlike {@link Level#players()}, includes those on the death screen
     */
    public static List<? extends Player> releaseListeners(Level level) {
        if (level.getServer() == null)
            return level.players();

        return level.getServer().getPlayerList().getPlayers().stream()
            .filter((player) -> player.level() == level)
            .toList();
    }

    //#endregion
    /*-----------------*/


    public static void setInstrumentClosed(final ServerPlayer player) {
        // Whatever the player's game didn't release itself
        SustainedNotes.releaseAll(player);

        // No need to go through the hassle if it's already closed
        if (!InstrumentOpenProvider.isOpen(player))
            return;

        // Release anything still held on the instrument's speakers, while the open instrument is still known
        SpeakerUtil.releaseHeldNotes(player);

        // The block instrument no longer counts the player as one of its users
        if (!InstrumentOpenProvider.isItem(player)) {
            final BlockPos instrumentPos = InstrumentOpenProvider.getBlockPos(player);
            if (instrumentPos != null && player.level().isLoaded(instrumentPos)
                    && player.level().getBlockEntity(instrumentPos) instanceof InstrumentBlockEntity ibe)
                ibe.users.remove(player.getUUID());
        }

        // Update the capability on server
        InstrumentOpenProvider.setClosed(player);

        // And clients
        player.level().players().forEach((oPlayer) ->
            SCPacketHandler.sendToClient(
                new NotifyInstrumentOpenPacket(player.getUUID()),
                (ServerPlayer) oPlayer
            )
        );

        final boolean isItem = InstrumentOpenProvider.isItem(player);

        // Fire server event
        ModEvents.post(new InstrumentOpenStateChangedEvent(false, player,
            isItem
                ? Optional.empty()
                : Optional.of(InstrumentOpenProvider.getBlockPos(player)),
            isItem
                ? Optional.of(InstrumentOpenProvider.getHand(player))
                : Optional.empty()
        ));
    }


    // Item/block stuff
    /**
     * Sends an instrument open packet as an item
     */
    public static boolean sendOpenPacket(ServerPlayer player, InteractionHand usedHand, OpenInstrumentPacketSender onOpenRequest) {
        return sendOpenPacket(player, usedHand, onOpenRequest, null);
    }
    /**
     * Sends an instrument open packet as a block
     */
    public static boolean sendOpenPacket(ServerPlayer player, OpenInstrumentPacketSender onOpenRequest, BlockPos pos) {
        return sendOpenPacket(player, null, onOpenRequest, pos);
    }
    private static boolean sendOpenPacket(ServerPlayer player, InteractionHand usedHand, OpenInstrumentPacketSender onOpenRequest,
            BlockPos pos) {

        NotifyInstrumentOpenPacket instrumentOpenPacket;

        if (pos == null) {
            InstrumentOpenProvider.setOpen(player, usedHand);
            instrumentOpenPacket = new NotifyInstrumentOpenPacket(player.getUUID(), usedHand);
        } else {
            InstrumentOpenProvider.setOpen(player, pos);
            instrumentOpenPacket = new NotifyInstrumentOpenPacket(player.getUUID(), pos);
        }

        player.level().players().forEach((otherPlayer) ->
            SCPacketHandler.sendToClient(
                instrumentOpenPacket,
                (ServerPlayer) otherPlayer
            )
        );

        // Fire server-side event
        ModEvents.post(new InstrumentOpenStateChangedEvent(true, player,
            (pos == null) ? Optional.empty() : Optional.of(pos),
            (pos == null) ? Optional.of(usedHand) : Optional.empty()
        ));

        // Send open packet after everyone is aware of the state
        onOpenRequest.send(player);
        return true;
    }

    public static void sendOpenPacket(ServerPlayer player, ResourceLocation instrumentID) {
        SCPacketHandler.sendToClient(new OpenInstrumentPacket(instrumentID), player);
    }
}
