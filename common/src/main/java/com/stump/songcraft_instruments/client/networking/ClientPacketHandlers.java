package com.stump.songcraft_instruments.client.networking;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.capability.RecordingCapabilityProvider;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.InstrumentScreenRegistry;
import com.stump.songcraft_instruments.client.gui.instrument.LooperOverlayInjector;
import com.stump.songcraft_instruments.client.mob.NoteDancingParrots;
import com.stump.songcraft_instruments.client.sound.HeldNoteSoundPlayer;
import com.stump.songcraft_instruments.client.sound.HeldNoteSounds;
import com.stump.songcraft_instruments.client.sound.NoteSoundInstances;
import com.stump.songcraft_instruments.client.sound.NoteSoundPlayer;
import com.stump.songcraft_instruments.event.InstrumentOpenStateChangedEvent;
import com.stump.songcraft_instruments.event.ModEvents;
import com.stump.songcraft_instruments.networking.packet.LooperConnectionsPacket;
import com.stump.songcraft_instruments.networking.packet.LooperPlayStatePacket;
import com.stump.songcraft_instruments.networking.packet.LooperUnplayablePacket;
import com.stump.songcraft_instruments.networking.packet.SyncModTagPacket;
import com.stump.songcraft_instruments.networking.packet.instrument.s2c.*;
import com.stump.songcraft_instruments.networking.packet.record.S2CRecordFilePartPacket;
import com.stump.songcraft_instruments.networking.packet.record.S2CRecordFilesListPacket;
import com.stump.songcraft_instruments.networking.packet.record.S2CRecordImportRequestPacket;
import com.stump.songcraft_instruments.platform.Services;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import static com.stump.songcraft_instruments.networking.SCPacketHandler.setClientHandler;

/**
 * What the client does with the packets the server sends it. Those the client sends are handled by their own classes.
 */
public final class ClientPacketHandlers {
    private static final Minecraft MINECRAFT = Minecraft.getInstance();

    private ClientPacketHandlers() {}

    public static void register() {
        // Instruments
        setClientHandler(OpenInstrumentPacket.class, (packet) -> InstrumentScreenRegistry.setScreenByID(packet.instrumentType));
        setClientHandler(NotifyInstrumentOpenPacket.class, ClientPacketHandlers::onInstrumentOpen);
        setClientHandler(S2CInstrumentSettingsPacket.class, ClientPacketHandlers::onInstrumentSettings);

        // Notes
        setClientHandler(S2CNoteSoundPacket.class, (packet) ->
            NoteSoundPlayer.playFromServer(packet.sound, packet.initiatorID, packet.oInitiatorID, packet.meta));
        setClientHandler(S2CHeldNoteSoundPacket.class, (packet) ->
            HeldNoteSoundPlayer.playFromServer(packet.sound, packet.initiatorID, packet.oInitiatorID, packet.meta, packet.phase));
        setClientHandler(S2CNoteReleasePacket.class, ClientPacketHandlers::onNoteRelease);
        setClientHandler(S2CDampenNotesPacket.class, ClientPacketHandlers::onDampenNotes);
        setClientHandler(S2CLooperDampenPacket.class, ClientPacketHandlers::onLooperDampen);

        // Loopers
        setClientHandler(S2CLooperParticlePacket.class, ClientPacketHandlers::onLooperParticle);
        setClientHandler(LooperPlayStatePacket.class, ClientPacketHandlers::onLooperPlayState);
        setClientHandler(LooperConnectionsPacket.class, (packet) -> LooperOverlayInjector.handleConnectionsSync(
            packet.looperPos, packet.connections, packet.state, packet.groupSession, packet.backingName));
        setClientHandler(LooperUnplayablePacket.class, (packet) -> LooperOverlayInjector.handleLooperRemoved());
        setClientHandler(SyncModTagPacket.class, ClientPacketHandlers::onSyncModTag);

        // Color sets
        setClientHandler(S2CColorSetAddPacket.class, (packet) -> ColorSetPacketUtil.addColorSet(packet.encoded));
        setClientHandler(S2CColorSetConfirmationPacket.class, (packet) -> ColorSetPacketUtil.openColorImportScreen(packet.encoded));

        // Record files
        setClientHandler(S2CRecordFilePartPacket.class, (packet) ->
            RecordFilesClient.receiveExportPart(packet.fileName, packet.part, packet.parts, packet.data));
        setClientHandler(S2CRecordFilesListPacket.class, (packet) -> RecordFilesClient.listFiles());
        setClientHandler(S2CRecordImportRequestPacket.class, (packet) -> RecordFilesClient.uploadFile(packet.fileName, packet.maxBytes));
    }


    private static void onInstrumentOpen(final NotifyInstrumentOpenPacket packet) {
        final Player player = MINECRAFT.level.getPlayerByUUID(packet.playerUUID);
        // Sent to the whole level, but the client only has the players near it. It's told of the others as they come near
        if (player == null)
            return;

        if (packet.isOpen) {
            if (packet.pos.isPresent()) // is block instrument
                InstrumentOpenProvider.setOpen(player, packet.pos.get());
            else // is item instrument
                InstrumentOpenProvider.setOpen(player, packet.hand.get());

        } else {
            InstrumentOpenProvider.setClosed(player);
        }

        ModEvents.post(new InstrumentOpenStateChangedEvent(packet.isOpen, player, packet.pos, packet.hand));
    }

    private static void onInstrumentSettings(final S2CInstrumentSettingsPacket packet) {
        if ((MINECRAFT.level != null) && (MINECRAFT.level.getEntity(packet.playerId) instanceof Player player))
            RecordingCapabilityProvider.setInstrumentSettings(player, packet.settings);
    }

    private static void onNoteRelease(final S2CNoteReleasePacket packet) {
        if ((MINECRAFT.level == null) || (MINECRAFT.player == null))
            return;

        // Without server audio, the player's own notes play locally and were already released when they sent this
        if (packet.entityId.isPresent() && (packet.entityId.get() == MINECRAFT.player.getId()) && !ModClientConfigs.SERVER_AUDIO.get())
            return;

        NoteSoundInstances.release(packet.entityId.orElse(-1), packet.source, packet.sound, packet.pitch);
    }

    private static void onDampenNotes(final S2CDampenNotesPacket packet) {
        if (MINECRAFT.level == null)
            return;

        final Entity entity = MINECRAFT.level.getEntity(packet.initiatorId);
        if (entity == null)
            return;

        // Without server audio, the player's own notes play locally and were already dampened when they sent this.
        // Dampening again here would cut off any note they started since, like a single-note instrument's next note.
        if ((entity == MINECRAFT.player) && !ModClientConfigs.SERVER_AUDIO.get())
            return;

        final InitiatorID source = InitiatorID.fromEntity(entity);

        NoteSoundInstances.dampenAll(packet.initiatorId);
        NoteSoundInstances.dampenAll(source);
        HeldNoteSounds.dampenAll(source);
    }
    private static void onLooperDampen(final S2CLooperDampenPacket packet) {
        NoteSoundInstances.dampenAll(packet.initiatorID);
        HeldNoteSounds.dampenAll(packet.initiatorID);
    }

    private static void onLooperParticle(final S2CLooperParticlePacket packet) {
        if (packet.entityId == S2CLooperParticlePacket.NO_ENTITY)
            LooperParticlePacketUtil.spawnLooperParticle(packet.pos, packet.rgb, packet.size);
        else
            LooperParticlePacketUtil.spawnVehicleParticle(packet.entityId, packet.rgb, packet.size);
    }

    private static void onLooperPlayState(final LooperPlayStatePacket packet) {
        final Level level = MINECRAFT.player.level();

        // Parrots go brrrr
        for (final LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(packet.blockPos).inflate(3)))
            entity.setRecordPlayingNearby(packet.blockPos, packet.isPlaying);
        // Vanilla only keeps them dancing next to a jukebox
        NoteDancingParrots.onLooperPlayState(level, packet.blockPos, packet.isPlaying);
    }

    private static void onSyncModTag(final SyncModTagPacket packet) {
        final BlockEntity be = MINECRAFT.player.level().getBlockEntity(packet.pos);
        if (be != null)
            Services.PLATFORM.getPersistentData(be).put(SCInstrumentMod.MODID, packet.modTag);
    }
}
